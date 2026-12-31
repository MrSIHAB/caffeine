const VERIFIER_KEYS_URL = "https://www.gstatic.com/admob/reward/verifier-keys.json";
const KEY_CACHE_TTL_MS = 6 * 60 * 60 * 1000;

let memoryKeyCache = { keys: [], fetchedAt: 0 };

function base64UrlToUint8Array(base64Url) {
  let base64 = String(base64Url || "").replace(/-/g, "+").replace(/_/g, "/");
  while (base64.length % 4) {
    base64 += "=";
  }
  const binary = atob(base64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

/**
 * Converts an ASN.1 DER-encoded ECDSA P-256 signature (used by Google AdMob SSV)
 * into a 64-byte raw IEEE P1363 signature required by Web Crypto subtle.verify.
 */
function derToP1363(der) {
  // Already raw 64-byte signature
  if (der.length === 64 && der[0] !== 0x30) {
    return der;
  }
  if (der.length < 8 || der[0] !== 0x30) {
    throw new Error("Invalid DER signature header");
  }
  let offset = 2;
  if (der[1] & 0x80) {
    const lenBytes = der[1] & 0x7f;
    offset = 2 + lenBytes;
  }

  if (der[offset] !== 0x02) throw new Error("Invalid DER integer tag for r");
  const rLen = der[offset + 1];
  const rBytes = der.slice(offset + 2, offset + 2 + rLen);
  offset += 2 + rLen;

  if (der[offset] !== 0x02) throw new Error("Invalid DER integer tag for s");
  const sLen = der[offset + 1];
  const sBytes = der.slice(offset + 2, offset + 2 + sLen);

  const out = new Uint8Array(64);
  const trim = (b) => {
    let i = 0;
    while (i < b.length - 1 && b[i] === 0) i++;
    return b.slice(i);
  };
  const r = trim(rBytes);
  const s = trim(sBytes);
  if (r.length > 32 || s.length > 32) {
    throw new Error("DER integer exceeds 32 bytes for P-256");
  }
  out.set(r, 32 - r.length);
  out.set(s, 64 - s.length);
  return out;
}

async function importEcdsaPublicKey(pem) {
  const cleaned = pem
    .replace(/-----BEGIN PUBLIC KEY-----/g, "")
    .replace(/-----END PUBLIC KEY-----/g, "")
    .replace(/\s+/g, "");
  const der = Uint8Array.from(atob(cleaned), (c) => c.charCodeAt(0));
  return crypto.subtle.importKey(
    "spki",
    der.buffer,
    { name: "ECDSA", namedCurve: "P-256" },
    false,
    ["verify"],
  );
}

async function fetchGoogleVerifierKeys(forceRefresh = false) {
  const now = Date.now();
  if (!forceRefresh && memoryKeyCache.keys.length > 0 && now - memoryKeyCache.fetchedAt < KEY_CACHE_TTL_MS) {
    return memoryKeyCache.keys;
  }

  const cache = caches.default;
  const cacheReq = new Request(VERIFIER_KEYS_URL, { method: "GET" });
  if (!forceRefresh) {
    const cachedRes = await cache.match(cacheReq);
    if (cachedRes) {
      const json = await cachedRes.json();
      if (Array.isArray(json?.keys)) {
        memoryKeyCache = { keys: json.keys, fetchedAt: now };
        return json.keys;
      }
    }
  }

  const res = await fetch(VERIFIER_KEYS_URL);
  if (!res.ok) {
    throw new Error(`Failed to fetch Google verifier keys (${res.status})`);
  }
  const text = await res.text();
  const parsed = JSON.parse(text);
  const keys = Array.isArray(parsed?.keys) ? parsed.keys : [];
  memoryKeyCache = { keys, fetchedAt: now };

  await cache.put(
    cacheReq,
    new Response(text, {
      headers: {
        "Content-Type": "application/json",
        "Cache-Control": "public, max-age=21600",
      },
    }),
  );
  return keys;
}

function adUnitMatches(receivedUnit, configuredUnit) {
  if (!configuredUnit) return true;
  if (!receivedUnit) return false;
  const rec = String(receivedUnit).trim();
  const cfg = String(configuredUnit).trim();
  if (rec === cfg) return true;
  const cfgSuffix = cfg.includes("/") ? cfg.split("/").pop() : cfg;
  const recSuffix = rec.includes("/") ? rec.split("/").pop() : rec;
  return Boolean(cfgSuffix && recSuffix && cfgSuffix === recSuffix);
}

export async function handleAdMobSsv(request, env) {
  const url = new URL(request.url);
  const rawQuery = url.search.startsWith("?") ? url.search.slice(1) : url.search;
  const params = url.searchParams;

  const signature = params.get("signature");
  const keyId = params.get("key_id");
  const customData = params.get("custom_data");
  const transactionId = params.get("transaction_id");
  const adUnit = params.get("ad_unit");

  if (!signature || !keyId) {
    return { status: 400, body: { ok: false, error: "Missing signature or key_id." } };
  }

  // AdMob signs everything in the raw query string up to `&signature=`
  const sigMarkerIdx = rawQuery.indexOf("&signature=");
  if (sigMarkerIdx === -1) {
    return { status: 400, body: { ok: false, error: "Invalid SSV query format." } };
  }
  const messageToVerify = rawQuery.slice(0, sigMarkerIdx);

  if (!adUnitMatches(adUnit, env.ADMOB_REWARDED_AD_UNIT_ID)) {
    return { status: 403, body: { ok: false, error: "Ad unit mismatch." } };
  }

  let keys = await fetchGoogleVerifierKeys(false);
  let keyEntry = keys.find((k) => String(k.keyId ?? k.key_id) === String(keyId));
  if (!keyEntry) {
    // Handle key rotation with one forced refresh
    keys = await fetchGoogleVerifierKeys(true);
    keyEntry = keys.find((k) => String(k.keyId ?? k.key_id) === String(keyId));
  }
  if (!keyEntry?.pem) {
    return { status: 400, body: { ok: false, error: "Unknown verifier key_id." } };
  }

  let valid = false;
  try {
    const publicKey = await importEcdsaPublicKey(keyEntry.pem);
    const sigDer = base64UrlToUint8Array(signature);
    const sigP1363 = derToP1363(sigDer);
    const msgBytes = new TextEncoder().encode(messageToVerify);
    valid = await crypto.subtle.verify(
      { name: "ECDSA", hash: { name: "SHA-256" } },
      publicKey,
      sigP1363,
      msgBytes,
    );
  } catch {
    valid = false;
  }

  if (!valid) {
    return { status: 403, body: { ok: false, error: "Invalid ECDSA signature." } };
  }

  // Acknowledge anonymous / test callbacks without storing anything in D1.
  if (!customData || customData.trim() === "" || customData === "anonymous") {
    return { status: 200, body: { ok: true, recorded: false, reason: "anonymous" } };
  }

  const intentId = customData.trim();
  const txId = (transactionId || "").trim();
  if (!txId) {
    return { status: 400, body: { ok: false, error: "Missing transaction_id." } };
  }

  const now = Date.now();

  // Replay guard: return 200 if transaction was already processed (AdMob retries on non-2xx).
  const existingTx = await env.DB.prepare(
    "SELECT transaction_id FROM verified_transactions WHERE transaction_id = ?",
  )
    .bind(txId)
    .first();
  if (existingTx) {
    return { status: 200, body: { ok: true, duplicate: true } };
  }

  // Look up valid, unconsumed intent
  const intent = await env.DB.prepare(
    `SELECT intent_id, redirect_url, display_name, image_url, platform, expires_at, consumed_at
     FROM ad_intents WHERE intent_id = ?`,
  )
    .bind(intentId)
    .first();

  if (!intent) {
    return { status: 200, body: { ok: true, recorded: false, reason: "intent_not_found" } };
  }
  if (intent.consumed_at || intent.expires_at < now) {
    return { status: 200, body: { ok: true, recorded: false, reason: "intent_expired_or_used" } };
  }

  // Atomically mark transaction + intent consumed + upsert contributor keyed by redirect_url
  await env.DB.batch([
    env.DB.prepare(
      "INSERT INTO verified_transactions (transaction_id, intent_id, ad_unit, verified_at) VALUES (?, ?, ?, ?)",
    ).bind(txId, intentId, adUnit || null, now),
    env.DB.prepare(
      "UPDATE ad_intents SET consumed_at = ? WHERE intent_id = ? AND consumed_at IS NULL",
    ).bind(now, intentId),
    env.DB.prepare(
      `INSERT INTO contributors (redirect_url, display_name, image_url, platform, ad_count, created_at, updated_at)
       VALUES (?, ?, ?, ?, 1, ?, ?)
       ON CONFLICT(redirect_url) DO UPDATE SET
         display_name = excluded.display_name,
         image_url = COALESCE(excluded.image_url, contributors.image_url),
         platform = COALESCE(excluded.platform, contributors.platform),
         ad_count = contributors.ad_count + 1,
         updated_at = excluded.updated_at`,
    ).bind(
      intent.redirect_url,
      intent.display_name,
      intent.image_url || null,
      intent.platform || null,
      now,
      now,
    ),
  ]);

  return { status: 200, body: { ok: true, recorded: true } };
}
