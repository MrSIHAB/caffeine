import { handleAdMobSsv } from "./admobSsv.js";
import { resolveAvatar } from "./avatarResolver.js";
import { getPatreonContributors } from "./patreon.js";
import { detectPlatformAndHandle, normalizeSafeUrl, sanitizeDisplayName } from "./urlSafety.js";

const INTENT_TTL_MS = 15 * 60 * 1000;
const MAX_LEADERBOARD_ITEMS = 100;
const DEFAULT_PAGE_LIMIT = 20;

function corsHeaders(request, env) {
  const origin = request.headers.get("Origin") || "*";
  const allowedRaw = (env.ALLOWED_ORIGINS || "*").trim();
  let allowOrigin = "*";
  if (allowedRaw !== "*") {
    const allowedList = allowedRaw.split(",").map((s) => s.trim());
    allowOrigin = allowedList.includes(origin) ? origin : allowedList[0] || "*";
  }
  return {
    "Access-Control-Allow-Origin": allowOrigin,
    "Access-Control-Allow-Methods": "GET, POST, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type",
    "X-Content-Type-Options": "nosniff",
  };
}

function jsonResponse(body, status, request, env, cacheControl = "no-store") {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      "Cache-Control": cacheControl,
      ...corsHeaders(request, env),
    },
  });
}

async function hashClientIp(request, env) {
  const ip = request.headers.get("CF-Connecting-IP") || "unknown";
  const salt = env.IP_HASH_SALT || "caffeine-default-salt";
  const data = new TextEncoder().encode(`${ip}:${salt}`);
  const digest = await crypto.subtle.digest("SHA-256", data);
  return [...new Uint8Array(digest)]
    .slice(0, 12)
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

async function enforceRateLimit(db, bucketKey, maxRequests, windowMs) {
  const now = Date.now();
  const row = await db
    .prepare("SELECT count, window_start FROM rate_limits WHERE bucket_key = ?")
    .bind(bucketKey)
    .first();

  if (!row || now - row.window_start >= windowMs) {
    await db
      .prepare(
        `INSERT INTO rate_limits (bucket_key, count, window_start)
         VALUES (?, 1, ?)
         ON CONFLICT(bucket_key) DO UPDATE SET count = 1, window_start = excluded.window_start`,
      )
      .bind(bucketKey, now)
      .run();
    return true;
  }

  if (row.count >= maxRequests) {
    return false;
  }

  await db
    .prepare("UPDATE rate_limits SET count = count + 1 WHERE bucket_key = ?")
    .bind(bucketKey)
    .run();
  return true;
}

async function handleGetContributors(request, env) {
  const url = new URL(request.url);
  const rawOffset = Number.parseInt(url.searchParams.get("offset") || "0", 10);
  const rawLimit = Number.parseInt(url.searchParams.get("limit") || String(DEFAULT_PAGE_LIMIT), 10);

  const offset = Number.isFinite(rawOffset) ? Math.max(0, Math.min(rawOffset, MAX_LEADERBOARD_ITEMS)) : 0;
  const remainingCap = Math.max(0, MAX_LEADERBOARD_ITEMS - offset);
  const limit = Number.isFinite(rawLimit)
    ? Math.max(1, Math.min(rawLimit, DEFAULT_PAGE_LIMIT, remainingCap || 1))
    : DEFAULT_PAGE_LIMIT;

  const meRaw = url.searchParams.get("me");
  let meRecord = null;
  let hasMeParam = false;

  if (meRaw && meRaw.trim() !== "") {
    hasMeParam = true;
    const meCheck = normalizeSafeUrl(meRaw);
    if (meCheck.ok && meCheck.url) {
      const row = await env.DB.prepare(
        "SELECT redirect_url, display_name, image_url, platform, ad_count, updated_at FROM contributors WHERE redirect_url = ?",
      )
        .bind(meCheck.url)
        .first();
      if (row) {
        meRecord = {
          redirectUrl: row.redirect_url,
          displayName: row.display_name,
          imageUrl: row.image_url || null,
          platform: row.platform || null,
          adCount: Number(row.ad_count || 0),
          updatedAt: row.updated_at,
        };
      }
    }
  }

  let listPayload;
  const listCacheKey = new Request(
    `${url.origin}/api/contributors?offset=${offset}&limit=${limit}`,
    { method: "GET" },
  );
  const edgeCache = caches.default;

  if (offset >= MAX_LEADERBOARD_ITEMS) {
    listPayload = { contributors: [], total: MAX_LEADERBOARD_ITEMS, hasMore: false, offset, limit: 0 };
  } else {
    const cachedList = await edgeCache.match(listCacheKey);
    if (cachedList) {
      listPayload = await cachedList.json();
    } else {
      const [{ results }, countRow] = await Promise.all([
        env.DB.prepare(
          `SELECT redirect_url, display_name, image_url, platform, ad_count, updated_at
           FROM contributors
           WHERE ad_count > 0
           ORDER BY ad_count DESC, updated_at ASC
           LIMIT ? OFFSET ?`,
        )
          .bind(limit, offset)
          .all(),
        env.DB.prepare("SELECT COUNT(*) AS total FROM contributors WHERE ad_count > 0").first(),
      ]);

      const total = Math.min(Number(countRow?.total || 0), MAX_LEADERBOARD_ITEMS);
      const contributors = (results || []).map((row, idx) => ({
        rank: offset + idx + 1,
        redirectUrl: row.redirect_url,
        displayName: row.display_name,
        imageUrl: row.image_url || null,
        platform: row.platform || null,
        adCount: Number(row.ad_count || 0),
        updatedAt: row.updated_at,
      }));

      listPayload = {
        contributors,
        total,
        offset,
        limit,
        hasMore: offset + contributors.length < total && offset + contributors.length < MAX_LEADERBOARD_ITEMS,
      };

      await edgeCache.put(
        listCacheKey,
        new Response(JSON.stringify(listPayload), {
          headers: {
            "Content-Type": "application/json",
            "Cache-Control": "public, max-age=60",
          },
        }),
      );
    }
  }

  // Personal `me` record is ALWAYS fresh (no-store). Pure list requests can be edge-cached briefly.
  const cacheControl = hasMeParam ? "no-store" : "public, max-age=60";
  return jsonResponse(
    {
      ...listPayload,
      me: meRecord,
    },
    200,
    request,
    env,
    cacheControl,
  );
}

async function handleCreateAdIntent(request, env) {
  let body;
  try {
    body = await request.json();
  } catch {
    return jsonResponse({ error: "Invalid JSON body." }, 400, request, env);
  }

  const nameCheck = sanitizeDisplayName(body?.displayName);
  if (!nameCheck.ok) {
    return jsonResponse({ error: nameCheck.error }, 400, request, env);
  }

  const redirectCheck = normalizeSafeUrl(body?.redirectUrl);
  if (!redirectCheck.ok || !redirectCheck.url) {
    return jsonResponse({ error: redirectCheck.error || "Invalid redirect URL." }, 400, request, env);
  }

  const imageCheck = normalizeSafeUrl(body?.imageUrl, { allowEmpty: true });
  if (!imageCheck.ok) {
    return jsonResponse({ error: imageCheck.error }, 400, request, env);
  }

  const ipHash = await hashClientIp(request, env);
  const allowedIp = await enforceRateLimit(env.DB, `intent_ip:${ipHash}`, 20, 60 * 60 * 1000);
  if (!allowedIp) {
    return jsonResponse(
      { error: "Too many ad requests right now. Please wait a bit and try again." },
      429,
      request,
      env,
    );
  }

  const { platform } = detectPlatformAndHandle(redirectCheck.url);
  const intentId = crypto.randomUUID();
  const now = Date.now();
  const expiresAt = now + INTENT_TTL_MS;

  await env.DB.prepare(
    `INSERT INTO ad_intents (intent_id, redirect_url, display_name, image_url, platform, client_ip_hash, created_at, expires_at, consumed_at)
     VALUES (?, ?, ?, ?, ?, ?, ?, ?, NULL)`,
  )
    .bind(
      intentId,
      redirectCheck.url,
      nameCheck.name,
      imageCheck.url || null,
      platform || null,
      ipHash,
      now,
      expiresAt,
    )
    .run();

  // Lightweight opportunistic cleanup of expired intents
  env.DB.prepare("DELETE FROM ad_intents WHERE expires_at < ?")
    .bind(now - 60 * 60 * 1000)
    .run()
    .catch(() => {});

  return jsonResponse(
    {
      intentId,
      normalizedRedirectUrl: redirectCheck.url,
      expiresAt,
    },
    201,
    request,
    env,
  );
}

export default {
  async fetch(request, env, ctx) {
    const url = new URL(request.url);
    const { pathname } = url;

    if (request.method === "OPTIONS" && pathname.startsWith("/api/")) {
      return new Response(null, { status: 204, headers: corsHeaders(request, env) });
    }

    if (pathname === "/api/health" && request.method === "GET") {
      return jsonResponse({ ok: true, service: "caffeine-api" }, 200, request, env);
    }

    if (pathname === "/api/contributors" && request.method === "GET") {
      try {
        return await handleGetContributors(request, env);
      } catch {
        return jsonResponse({ error: "Failed to load contributors." }, 500, request, env);
      }
    }

    if (pathname === "/api/patreon-contributors" && request.method === "GET") {
      try {
        const result = await getPatreonContributors(env);
        return jsonResponse(
          result.body,
          result.status,
          request,
          env,
          result.status === 200 ? "public, max-age=300" : "no-store",
        );
      } catch {
        return jsonResponse({ error: "Failed to load Patreon contributors." }, 500, request, env);
      }
    }

    if (pathname === "/api/ad-intent" && request.method === "POST") {
      try {
        return await handleCreateAdIntent(request, env);
      } catch {
        return jsonResponse({ error: "Failed to register ad verification session." }, 500, request, env);
      }
    }

    if (pathname === "/api/admob-ssv" && request.method === "GET") {
      try {
        const result = await handleAdMobSsv(request, env);
        return jsonResponse(result.body, result.status, request, env, "no-store");
      } catch {
        return jsonResponse({ ok: false, error: "SSV processing error." }, 500, request, env, "no-store");
      }
    }

    if (pathname === "/api/resolve-avatar" && request.method === "GET") {
      const targetUrl = url.searchParams.get("url") || "";
      try {
        const ipHash = await hashClientIp(request, env);
        const allowed = await enforceRateLimit(env.DB, `avatar_ip:${ipHash}`, 30, 10 * 60 * 1000);
        if (!allowed) {
          return jsonResponse({ error: "Too many avatar lookups. Try again shortly." }, 429, request, env);
        }
        const result = await resolveAvatar(targetUrl, env);
        return jsonResponse(
          result.body,
          result.status,
          request,
          env,
          result.status === 200 ? "public, max-age=3600" : "no-store",
        );
      } catch {
        return jsonResponse({ error: "Unable to resolve avatar." }, 500, request, env);
      }
    }

    if (pathname.startsWith("/api/")) {
      return jsonResponse({ error: "Not found." }, 404, request, env);
    }

    // Serve migrated landing page static assets (formerly /docs)
    if (env.ASSETS) {
      return env.ASSETS.fetch(request);
    }
    return new Response("Not found", { status: 404 });
  },
};
