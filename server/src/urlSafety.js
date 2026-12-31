// Curated sensitive/unsafe domain blocklist (adult, gambling, phishing/malware, hate/gore).
const BLOCKED_DOMAINS = [
  "pornhub.com",
  "xvideos.com",
  "xnxx.com",
  "xhamster.com",
  "redtube.com",
  "youporn.com",
  "onlyfans.com",
  "chaturbate.com",
  "stripchat.com",
  "bongacams.com",
  "cam4.com",
  "livejasmin.com",
  "fansly.com",
  "rule34.xxx",
  "nhentai.net",
  "hanime.tv",
  "hentaihaven.xxx",
  "spankbang.com",
  "eporner.com",
  "brazzers.com",
  "bet365.com",
  "stake.com",
  "1xbet.com",
  "draftkings.com",
  "fanduel.com",
  "pokerstars.com",
  "roobet.com",
  "bovada.lv",
  "liveleak.com",
  "bestgore.com",
  "theync.com",
  "4chan.org",
  "8kun.top",
  "grabify.link",
  "iplogger.org",
  "bit.do",
  "blasze.tk",
  "shorturl.at",
];

const TRACKING_QUERY_PARAMS = new Set([
  "fbclid",
  "gclid",
  "dclid",
  "msclkid",
  "igshid",
  "igsh",
  "si",
  "ref",
  "ref_src",
  "ref_url",
  "feature",
  "source",
  "s",
  "t",
]);

const PRIVATE_HOST_REGEX =
  /^(localhost|127\.\d+\.\d+\.\d+|10\.\d+\.\d+\.\d+|192\.168\.\d+\.\d+|169\.254\.\d+\.\d+|172\.(1[6-9]|2\d|3[0-1])\.\d+\.\d+|0\.0\.0\.0|\[::1\]|\[fc.*\]|\[fd.*\]|\[fe80:.*\])$/i;

const IPV4_REGEX = /^\d{1,3}(\.\d{1,3}){3}$/;

export function isBlockedHost(hostname) {
  const host = hostname.toLowerCase().replace(/\.$/, "");
  if (!host || !host.includes(".")) return true;
  if (PRIVATE_HOST_REGEX.test(host) || IPV4_REGEX.test(host)) return true;
  if (host.endsWith(".local") || host.endsWith(".internal") || host.endsWith(".onion")) {
    return true;
  }
  return BLOCKED_DOMAINS.some((blocked) => host === blocked || host.endsWith("." + blocked));
}

/**
 * Validates and normalizes an HTTPS URL so identical links map to the same D1 primary key.
 * Returns { ok: true, url: string, parsed: URL } or { ok: false, error: string }.
 */
export function normalizeSafeUrl(raw, { allowEmpty = false } = {}) {
  if (raw == null || String(raw).trim() === "") {
    if (allowEmpty) return { ok: true, url: null, parsed: null };
    return { ok: false, error: "URL is required." };
  }

  let candidate = String(raw).trim();
  if (candidate.length > 512) {
    return { ok: false, error: "URL is too long (max 512 characters)." };
  }
  if (!/^https?:\/\//i.test(candidate)) {
    candidate = "https://" + candidate;
  }

  let parsed;
  try {
    parsed = new URL(candidate);
  } catch {
    return { ok: false, error: "Invalid URL format." };
  }

  if (parsed.protocol !== "https:") {
    return { ok: false, error: "Only secure HTTPS links are allowed." };
  }
  if (parsed.username || parsed.password) {
    return { ok: false, error: "Links containing credentials are not allowed." };
  }
  if (parsed.port && parsed.port !== "443") {
    return { ok: false, error: "Custom ports are not allowed." };
  }
  if (isBlockedHost(parsed.hostname)) {
    return { ok: false, error: "This website domain is blocked for safety." };
  }

  // Canonicalize host & tracking parameters
  parsed.hostname = parsed.hostname.toLowerCase();
  parsed.hash = "";
  for (const key of [...parsed.searchParams.keys()]) {
    if (key.toLowerCase().startsWith("utm_") || TRACKING_QUERY_PARAMS.has(key.toLowerCase())) {
      parsed.searchParams.delete(key);
    }
  }
  parsed.searchParams.sort();

  // Strip trailing slash on non-root paths
  if (parsed.pathname.length > 1 && parsed.pathname.endsWith("/")) {
    parsed.pathname = parsed.pathname.replace(/\/+$/, "");
  }

  // Normalize common www. prefix for social identity consistency
  if (parsed.hostname.startsWith("www.")) {
    parsed.hostname = parsed.hostname.slice(4);
  }

  return { ok: true, url: parsed.toString(), parsed };
}

/**
 * Detects any of the 16 supported social platforms and extracts a handle/slug when available.
 */
export function detectPlatformAndHandle(urlString) {
  let parsed;
  try {
    parsed = new URL(urlString);
  } catch {
    return { platform: null, handle: null, unavatarProvider: null };
  }

  const host = parsed.hostname.toLowerCase().replace(/^www\./, "").replace(/^m\./, "");
  const segments = parsed.pathname.split("/").filter(Boolean);
  const first = segments[0] || "";
  const second = segments[1] || "";

  const clean = (val) => (val ? val.replace(/^@/, "").trim() : null);

  if (host === "github.com") {
    const reserved = new Set(["orgs", "sponsors", "explore", "topics", "settings", "features"]);
    const handle = reserved.has(first.toLowerCase()) ? null : clean(first);
    return { platform: "github", handle, unavatarProvider: "github" };
  }
  if (host === "gitlab.com") {
    return { platform: "gitlab", handle: clean(first), unavatarProvider: "gitlab" };
  }
  if (host === "twitter.com" || host === "x.com") {
    const reserved = new Set(["i", "home", "explore", "search", "intent", "hashtag"]);
    const handle = reserved.has(first.toLowerCase()) ? null : clean(first);
    return { platform: "twitter", handle, unavatarProvider: "x" };
  }
  if (host === "instagram.com") {
    const reserved = new Set(["p", "reel", "reels", "stories", "explore", "accounts"]);
    const handle = reserved.has(first.toLowerCase()) ? null : clean(first);
    return { platform: "instagram", handle, unavatarProvider: "instagram" };
  }
  if (host === "facebook.com" || host === "fb.com") {
    const profileId = parsed.searchParams.get("id");
    if (profileId) {
      return { platform: "facebook", handle: clean(profileId), unavatarProvider: "facebook" };
    }
    const reserved = new Set(["pages", "groups", "watch", "marketplace", "events", "share"]);
    const handle = reserved.has(first.toLowerCase()) ? null : clean(first);
    return { platform: "facebook", handle, unavatarProvider: "facebook" };
  }
  if (host === "threads.net" || host === "threads.com") {
    return { platform: "threads", handle: clean(first), unavatarProvider: null };
  }
  if (host === "linkedin.com") {
    if ((first === "in" || first === "company") && second) {
      return { platform: "linkedin", handle: clean(second), unavatarProvider: "linkedin" };
    }
    return { platform: "linkedin", handle: null, unavatarProvider: null };
  }
  if (host === "youtube.com") {
    if (first.startsWith("@")) {
      return { platform: "youtube", handle: clean(first), unavatarProvider: "youtube" };
    }
    if ((first === "c" || first === "user" || first === "channel") && second) {
      return { platform: "youtube", handle: clean(second), unavatarProvider: "youtube" };
    }
    return { platform: "youtube", handle: clean(first), unavatarProvider: "youtube" };
  }
  if (host === "reddit.com") {
    if ((first === "u" || first === "user" || first === "r") && second) {
      return { platform: "reddit", handle: clean(second), unavatarProvider: "reddit" };
    }
    return { platform: "reddit", handle: null, unavatarProvider: null };
  }
  if (host === "tiktok.com") {
    return { platform: "tiktok", handle: clean(first), unavatarProvider: "tiktok" };
  }
  if (host === "pinterest.com") {
    return { platform: "pinterest", handle: clean(first), unavatarProvider: null };
  }
  if (host === "discord.com" || host === "discord.gg" || host === "discordapp.com") {
    if (first === "users" && second) {
      return { platform: "discord", handle: clean(second), unavatarProvider: null };
    }
    return { platform: "discord", handle: clean(second || first), unavatarProvider: null };
  }
  if (host === "fiverr.com") {
    return { platform: "fiverr", handle: clean(first), unavatarProvider: null };
  }
  if (host === "upwork.com") {
    if ((first === "freelancers" || first === "fl") && second) {
      return { platform: "upwork", handle: clean(second), unavatarProvider: null };
    }
    return { platform: "upwork", handle: null, unavatarProvider: null };
  }
  if (host === "freelancer.com") {
    if (first === "u" && second) {
      return { platform: "freelancer", handle: clean(second), unavatarProvider: null };
    }
    return { platform: "freelancer", handle: clean(first), unavatarProvider: null };
  }
  if (host === "wechat.com" || host === "weixin.qq.com") {
    return { platform: "wechat", handle: clean(first), unavatarProvider: null };
  }

  return { platform: null, handle: null, unavatarProvider: null };
}

export function sanitizeDisplayName(raw) {
  const cleaned = String(raw || "")
    .replace(/[\u0000-\u001F\u007F]/g, "")
    .trim();
  if (cleaned.length < 1) {
    return { ok: false, error: "Display name is required." };
  }
  if (cleaned.length > 40) {
    return { ok: false, error: "Display name must be 40 characters or fewer." };
  }
  return { ok: true, name: cleaned };
}
