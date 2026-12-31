import { detectPlatformAndHandle, isBlockedHost, normalizeSafeUrl } from "./urlSafety.js";

const FETCH_TIMEOUT_MS = 4500;
const AVATAR_CACHE_HIT_TTL_MS = 24 * 60 * 60 * 1000;
const AVATAR_CACHE_MISS_TTL_MS = 60 * 60 * 1000;

async function fetchWithTimeout(url, options = {}) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), FETCH_TIMEOUT_MS);
  try {
    return await fetch(url, {
      ...options,
      signal: controller.signal,
      redirect: "follow",
      headers: {
        "User-Agent": "CaffeineApp-AvatarResolver/1.1 (+https://github.com/MrSIHAB/caffeine)",
        Accept: options.headers?.Accept || "text/html,application/json;q=0.9,*/*;q=0.5",
        ...(options.headers || {}),
      },
    });
  } finally {
    clearTimeout(timer);
  }
}

function validateResolvedImage(candidate) {
  const checked = normalizeSafeUrl(candidate);
  if (!checked.ok || !checked.url) return null;
  if (isBlockedHost(checked.parsed.hostname)) return null;
  return checked.url;
}

async function resolveDirectPlatformApi(platform, handle) {
  if (!handle) return null;
  try {
    if (platform === "github") {
      const res = await fetchWithTimeout(`https://api.github.com/users/${encodeURIComponent(handle)}`, {
        headers: { Accept: "application/vnd.github+json" },
      });
      if (!res.ok) return null;
      const data = await res.json();
      return validateResolvedImage(data?.avatar_url);
    }
    if (platform === "gitlab") {
      const res = await fetchWithTimeout(
        `https://gitlab.com/api/v4/users?username=${encodeURIComponent(handle)}`,
        { headers: { Accept: "application/json" } },
      );
      if (!res.ok) return null;
      const list = await res.json();
      if (Array.isArray(list) && list[0]?.avatar_url) {
        return validateResolvedImage(list[0].avatar_url);
      }
      return null;
    }
    if (platform === "reddit") {
      const res = await fetchWithTimeout(
        `https://www.reddit.com/user/${encodeURIComponent(handle)}/about.json`,
        { headers: { Accept: "application/json" } },
      );
      if (!res.ok) return null;
      const data = await res.json();
      const rawIcon = data?.data?.icon_img || data?.data?.snoovatar_img;
      if (rawIcon) {
        return validateResolvedImage(String(rawIcon).replace(/&amp;/g, "&"));
      }
      return null;
    }
  } catch {
    return null;
  }
  return null;
}

async function resolveOpenGraphImage(profileUrl) {
  try {
    const res = await fetchWithTimeout(profileUrl, {
      headers: { Accept: "text/html,application/xhtml+xml" },
    });
    if (!res.ok) return null;

    // Ensure final redirected URL is still safe
    const finalCheck = normalizeSafeUrl(res.url || profileUrl);
    if (!finalCheck.ok) return null;

    const contentType = (res.headers.get("content-type") || "").toLowerCase();
    if (!contentType.includes("text/html")) return null;

    const reader = res.body?.getReader();
    if (!reader) return null;

    const decoder = new TextDecoder();
    let html = "";
    const MAX_BYTES = 80 * 1024;
    let total = 0;

    while (total < MAX_BYTES) {
      const { value, done } = await reader.read();
      if (done) break;
      total += value.byteLength;
      html += decoder.decode(value, { stream: true });
      if (html.toLowerCase().includes("</head>")) break;
    }
    await reader.cancel().catch(() => {});

    const patterns = [
      /<meta[^>]+(?:property|name)=["']og:image:secure_url["'][^>]+content=["']([^"']+)["']/i,
      /<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']og:image:secure_url["']/i,
      /<meta[^>]+(?:property|name)=["']og:image["'][^>]+content=["']([^"']+)["']/i,
      /<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']og:image["']/i,
      /<meta[^>]+(?:property|name)=["']twitter:image["'][^>]+content=["']([^"']+)["']/i,
      /<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["']twitter:image["']/i,
    ];

    for (const regex of patterns) {
      const match = html.match(regex);
      if (match?.[1]) {
        const rawCandidate = match[1].replace(/&amp;/g, "&").trim();
        let absolute = rawCandidate;
        try {
          absolute = new URL(rawCandidate, finalCheck.url).toString();
        } catch {
          continue;
        }
        const safe = validateResolvedImage(absolute);
        if (safe) return safe;
      }
    }
  } catch {
    return null;
  }
  return null;
}

async function resolveUnavatarFallback(provider, handle, env) {
  if (!provider || !handle) return null;
  try {
    const endpoint = `https://unavatar.io/${encodeURIComponent(provider)}/${encodeURIComponent(handle)}?json=true&fallback=false`;
    const headers = { Accept: "application/json" };
    if (env?.UNAVATAR_API_KEY) {
      headers["x-api-key"] = env.UNAVATAR_API_KEY;
    }
    const res = await fetchWithTimeout(endpoint, { headers });
    if (!res.ok) return null;
    const data = await res.json();
    if (data?.url) {
      return validateResolvedImage(data.url);
    }
  } catch {
    return null;
  }
  return null;
}

export async function resolveAvatar(rawUrl, env) {
  const checked = normalizeSafeUrl(rawUrl);
  if (!checked.ok) {
    return { status: 400, body: { error: checked.error } };
  }

  const normalizedUrl = checked.url;
  const now = Date.now();

  // Check D1 cache first
  if (env.DB) {
    try {
      const cached = await env.DB.prepare(
        "SELECT image_url, platform, source, updated_at FROM avatar_cache WHERE profile_url = ?",
      )
        .bind(normalizedUrl)
        .first();
      if (cached) {
        const ttl = cached.image_url ? AVATAR_CACHE_HIT_TTL_MS : AVATAR_CACHE_MISS_TTL_MS;
        if (now - cached.updated_at < ttl) {
          return {
            status: 200,
            body: {
              url: normalizedUrl,
              imageUrl: cached.image_url || null,
              platform: cached.platform || null,
              source: cached.source || "cache",
              cached: true,
            },
          };
        }
      }
    } catch {
      // Continue without cache if D1 read fails
    }
  }

  const { platform, handle, unavatarProvider } = detectPlatformAndHandle(normalizedUrl);
  let imageUrl = null;
  let source = "none";

  // 1. Direct official public APIs (GitHub, GitLab, Reddit)
  imageUrl = await resolveDirectPlatformApi(platform, handle);
  if (imageUrl) {
    source = "platform_api";
  }

  // 2. Safe OpenGraph / Twitter meta scraper (handles Threads, Fiverr, Upwork, Freelancer, Pinterest, Discord, YouTube, etc.)
  if (!imageUrl) {
    imageUrl = await resolveOpenGraphImage(normalizedUrl);
    if (imageUrl) {
      source = "opengraph";
    }
  }

  // 3. Unavatar fallback (crucial for Instagram, X/Twitter, TikTok, LinkedIn, Facebook)
  if (!imageUrl && unavatarProvider && handle) {
    imageUrl = await resolveUnavatarFallback(unavatarProvider, handle, env);
    if (imageUrl) {
      source = "unavatar";
    }
  }

  if (env.DB) {
    try {
      await env.DB.prepare(
        `INSERT INTO avatar_cache (profile_url, image_url, platform, source, updated_at)
         VALUES (?, ?, ?, ?, ?)
         ON CONFLICT(profile_url) DO UPDATE SET
           image_url = excluded.image_url,
           platform = excluded.platform,
           source = excluded.source,
           updated_at = excluded.updated_at`,
      )
        .bind(normalizedUrl, imageUrl, platform, source, now)
        .run();
    } catch {
      // Non-fatal cache write error
    }
  }

  return {
    status: 200,
    body: {
      url: normalizedUrl,
      imageUrl,
      platform,
      source,
      cached: false,
      message: imageUrl
        ? undefined
        : "Could not auto-fetch an avatar for this link. You can paste a direct HTTPS image URL manually.",
    },
  };
}
