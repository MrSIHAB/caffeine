# Caffeine Backend & Landing Page (Cloudflare Workers + D1)

This folder contains the Cloudflare Worker API, D1 database schema, and a copied snapshot of the landing page (`./public`, mirrored from `/docs` — keep `/docs` intact until you finish deploying and testing on Cloudflare).

## 1. Create the D1 Database & Deploy

```bash
cd server
npm install
npx wrangler d1 create caffeine-contributors
```

Copy the returned `database_id` into `wrangler.toml`, then initialize the schema and deploy:

```bash
npm run db:init:remote
npm run deploy
```

## 2. Configure Secrets (Never Commit These)

```bash
npx wrangler secret put PATREON_ACCESS_TOKEN
npx wrangler secret put PATREON_CAMPAIGN_ID
npx wrangler secret put IP_HASH_SALT
# Optional (raises Unavatar rate limits for Instagram/X/TikTok/LinkedIn/Facebook avatars)
npx wrangler secret put UNAVATAR_API_KEY
```

- **Patreon scopes required**: `campaigns` and `campaigns.members` on your Creator Access Token.
- Until these secrets are set, `/api/patreon-contributors` returns `{ configured: false, contributors: [] }` cleanly.

## 3. Set the AdMob Server-Side Verification (SSV) Callback URL

1. Open **Google AdMob → Apps → Caffeine → Ad units → your Rewarded unit → Advanced settings**.
2. Enable **Server-side verification (SSV)** and set the Callback URL to:
   ```text
   https://<your-worker-domain>/api/admob-ssv
   ```
3. The Worker verifies Google's ECDSA P-256 signature against `https://www.gstatic.com/admob/reward/verifier-keys.json`, validates the ad unit ID, blocks replay duplicates via `transaction_id`, consumes the short-lived `intent_id` from `custom_data`, and atomically increments `ad_count` keyed by normalized `redirect_url`.

## 4. Connect the Android App

Set `CONTRIBUTORS_API_BASE_URL` in your AI Studio Secrets panel (or `.env`) to your deployed Worker domain (no trailing slash), for example:

```text
CONTRIBUTORS_API_BASE_URL=https://caffeine.yourdomain.com
```
