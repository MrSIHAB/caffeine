import { normalizeSafeUrl } from "./urlSafety.js";

const PATREON_CACHE_TTL_MS = 10 * 60 * 1000;
const MAX_PAGES = 5;

export async function getPatreonContributors(env) {
  const now = Date.now();

  // Check D1 cache first
  if (env.DB) {
    try {
      const cached = await env.DB.prepare(
        "SELECT payload_json, updated_at FROM patreon_cache WHERE id = 1",
      ).first();
      if (cached && now - cached.updated_at < PATREON_CACHE_TTL_MS) {
        return {
          status: 200,
          cached: true,
          body: JSON.parse(cached.payload_json),
        };
      }
    } catch {
      // Proceed to live fetch
    }
  }

  const token = (env.PATREON_ACCESS_TOKEN || "").trim();
  const campaignId = (env.PATREON_CAMPAIGN_ID || "").trim();

  if (!token || !campaignId) {
    return {
      status: 200,
      cached: false,
      body: {
        configured: false,
        contributors: [],
        updatedAt: now,
      },
    };
  }

  const params = new URLSearchParams({
    include: "user",
    "fields[member]": "lifetime_support_cents,currently_entitled_amount_cents,patron_status",
    "fields[user]": "full_name,image_url,url,vanity",
    "page[count]": "100",
  });

  let nextUrl = `https://www.patreon.com/api/oauth2/v2/campaigns/${encodeURIComponent(campaignId)}/members?${params.toString()}`;
  const members = [];
  const usersById = new Map();
  let page = 0;

  try {
    while (nextUrl && page < MAX_PAGES) {
      page++;
      const res = await fetch(nextUrl, {
        headers: {
          Authorization: `Bearer ${token}`,
          Accept: "application/json",
        },
      });
      if (!res.ok) {
        throw new Error(`Patreon API error: ${res.status}`);
      }
      const json = await res.json();
      if (Array.isArray(json?.data)) {
        members.push(...json.data);
      }
      if (Array.isArray(json?.included)) {
        for (const item of json.included) {
          if (item?.type === "user" && item?.id) {
            usersById.set(item.id, item.attributes || {});
          }
        }
      }
      nextUrl = json?.links?.next || null;
    }
  } catch {
    // Return stale cache if available rather than breaking UI
    if (env.DB) {
      try {
        const stale = await env.DB.prepare(
          "SELECT payload_json FROM patreon_cache WHERE id = 1",
        ).first();
        if (stale) {
          return {
            status: 200,
            cached: true,
            body: JSON.parse(stale.payload_json),
          };
        }
      } catch {
        // Ignore
      }
    }
    return {
      status: 502,
      cached: false,
      body: { configured: true, contributors: [], error: "Unable to load Patreon supporters right now." },
    };
  }

  const ranked = members
    .map((m) => {
      const attrs = m?.attributes || {};
      const userId = m?.relationships?.user?.data?.id;
      const user = usersById.get(userId) || {};
      const lifetimeCents = Number(attrs.lifetime_support_cents || 0);
      const safeImg = normalizeSafeUrl(user.image_url, { allowEmpty: true });
      const rawProfileUrl = user.url || (user.vanity ? `https://www.patreon.com/${user.vanity}` : null);
      const safeProfile = normalizeSafeUrl(rawProfileUrl, { allowEmpty: true });

      return {
        id: String(m.id || userId || Math.random()),
        displayName: String(user.full_name || "Patreon Supporter").trim().slice(0, 40),
        imageUrl: safeImg.ok ? safeImg.url : null,
        redirectUrl: safeProfile.ok ? safeProfile.url : null,
        lifetimeCents: Number.isFinite(lifetimeCents) && lifetimeCents > 0 ? Math.round(lifetimeCents) : 0,
        patronStatus: attrs.patron_status || null,
      };
    })
    .filter((p) => p.lifetimeCents > 0 || p.patronStatus === "active_patron")
    .sort((a, b) => b.lifetimeCents - a.lifetimeCents)
    .slice(0, 10)
    .map((entry, idx) => ({
      id: entry.id,
      displayName: entry.displayName,
      imageUrl: entry.imageUrl,
      redirectUrl: entry.redirectUrl,
      lifetimeCents: entry.lifetimeCents,
      rank: idx + 1,
    }));

  const payload = {
    configured: true,
    contributors: ranked,
    updatedAt: now,
  };

  if (env.DB) {
    try {
      await env.DB.prepare(
        `INSERT INTO patreon_cache (id, payload_json, updated_at)
         VALUES (1, ?, ?)
         ON CONFLICT(id) DO UPDATE SET
           payload_json = excluded.payload_json,
           updated_at = excluded.updated_at`,
      )
        .bind(JSON.stringify(payload), now)
        .run();
    } catch {
      // Non-fatal
    }
  }

  return { status: 200, cached: false, body: payload };
}
