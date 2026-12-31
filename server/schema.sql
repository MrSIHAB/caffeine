-- Caffeine Contributors Backend (Cloudflare D1 / SQLite)

CREATE TABLE IF NOT EXISTS contributors (
  redirect_url TEXT PRIMARY KEY,
  display_name TEXT NOT NULL,
  image_url TEXT,
  platform TEXT,
  ad_count INTEGER NOT NULL DEFAULT 0,
  created_at INTEGER NOT NULL,
  updated_at INTEGER NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_contributors_rank
  ON contributors (ad_count DESC, updated_at ASC);

CREATE TABLE IF NOT EXISTS ad_intents (
  intent_id TEXT PRIMARY KEY,
  redirect_url TEXT NOT NULL,
  display_name TEXT NOT NULL,
  image_url TEXT,
  platform TEXT,
  client_ip_hash TEXT,
  created_at INTEGER NOT NULL,
  expires_at INTEGER NOT NULL,
  consumed_at INTEGER
);

CREATE INDEX IF NOT EXISTS idx_ad_intents_expiry
  ON ad_intents (expires_at);

CREATE TABLE IF NOT EXISTS verified_transactions (
  transaction_id TEXT PRIMARY KEY,
  intent_id TEXT,
  ad_unit TEXT,
  verified_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS rate_limits (
  bucket_key TEXT PRIMARY KEY,
  count INTEGER NOT NULL,
  window_start INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS patreon_cache (
  id INTEGER PRIMARY KEY CHECK (id = 1),
  payload_json TEXT NOT NULL,
  updated_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS avatar_cache (
  profile_url TEXT PRIMARY KEY,
  image_url TEXT,
  platform TEXT,
  source TEXT,
  updated_at INTEGER NOT NULL
);
