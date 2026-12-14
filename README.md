# Rugbell

**Rug alarms for the Solana tokens you hold.** Rugbell watches the long-tail tokens in your wallet in the background and sends a high-priority alarm when one starts to go wrong: liquidity pulled from its main pool, sellers piling in, one wallet dumping a large bag, a sharp drop within the hour, or the top holders suddenly moving.

A native Android app for Solana Mobile (Seeker), built for the Long Tail hackathon (Seeker Mobile Apps track). Market data: CoinGecko API. Wallet: Seeker Connect / Mobile Wallet Adapter.

> **Download:** [rugbell-v0.3.3.apk](https://github.com/NohTaeHo1/rugbell/releases/download/v0.3.3/rugbell-v0.3.3.apk) (Android 8.0+; SHA-256 on the [v0.3.3 release page](https://github.com/NohTaeHo1/rugbell/releases/tag/v0.3.3); if an earlier Rugbell build is installed, uninstall it first, since each build is debug-signed with its own key). It talks to the live proxy at `https://rugbell-proxy.rugbell.workers.dev`. Demo video (2:51): https://youtu.be/kG_9Im8f-R0
>
> Status: hackathon submission build v0.3.3 (14 Dec 2026). It is debug-signed: publishing on the Solana dApp Store still needs a release key and publisher KYC (see [docs/dapp-store](docs/dapp-store/README.md)).

| Alarms first | Notifications | Home screen widget | What changed |
|---|---|---|---|
| <img src="docs/screenshots/1-alarms.png" width="200" alt="Home screen: recent alarms and risk cards"> | <img src="docs/screenshots/2-notifications.png" width="200" alt="Alarm notifications grouped"> | <img src="docs/screenshots/3-widget.png" width="200" alt="Home screen widget with the riskiest tokens"> | <img src="docs/screenshots/4-detail.png" width="200" alt="Token detail opened from a notification: changes since the previous check, then the full reading"> |

Screenshots from the CI demo run (Android emulator, MWA Fake Wallet, live CoinGecko data on Dec 14, 2026, commit 75756b4, CI run 49184680850).

**Try the APK in 4 steps**
1. Install the APK above and allow notifications.
2. Tap the Seeker Connect button and approve in any Mobile Wallet Adapter wallet (Seeker, or the MWA Fake Wallet on an emulator: `fakewallet-v1-debug.apk` from the [Mobile Wallet Adapter releases](https://github.com/solana-mobile/mobile-wallet-adapter/releases)), then tap **Sign in & import tokens** and sign.
3. If the wallet holds no tokens, tap **Try it with today's trending Solana tokens + SKR**.
4. Switch to **Sensitive** and tap **Check now**. Alarms fire only when live data crosses a threshold.

## The problem

Long-tail tokens on Solana can lose most of their liquidity in minutes. Holders usually find out hours later, from a chart. Price alerts don't help much: by the time the price alert fires, the pool is already empty. The earlier signals are in the onchain data (liquidity leaving the pool, more sellers than buyers, holder concentration) and they need watching when you are not looking. A browser tab can't do that. A phone running background checks can (Android may delay them in battery saver or deep sleep; see Limits).

## What it does

- **Connect and prove it's your wallet.** Connect with Seeker Connect (Mobile Wallet Adapter), then sign one plain sign-in message (not a transaction). Rugbell checks the Ed25519 signature against the wallet's address itself (it does not just trust the wallet's reply), then reads your token balances and adds them to the watchlist. It never asks to move funds.
- **Add tokens from anywhere.** Share a post, a contract address or a DEX pool link to Rugbell from X, Telegram or a browser (Android share sheet), or paste a mint. Pool links are resolved to the pool's token.
- **Plain-language risk cards.** Price, 1h change, main-pool liquidity, sells vs buys in the last hour, holders and top 10 share, mint and freeze authority, pool age.
- **Background alarms.** Every 15 minutes (Android's minimum for periodic work), even with the app closed, Rugbell compares the new reading with the last one and sends a notification when a rule fires.
- **See what changed.** Tap a token or an alarm: the detail shows price, pool liquidity (with the part the price move doesn't explain) and top 10 share against the previous check, then the full current reading, with links to the pool on GeckoTerminal and the token on Solscan.
- **Two sensitivity levels**, with every threshold shown on screen.

### Alarm rules

| Alarm | Fires when (Normal) | Sensitive |
|---|---|---|
| Liquidity pulled | 25% of the main pool's USD liquidity left between two checks **beyond what the price move explains** (same pool; see below) | 5% |
| Sell pressure | in the last hour, by trades ("sellers outnumber buyers"): sells 2x buys and sellers 1.5x buyers, at least 30 trades, unless the dollar totals (over at least 30 minutes of trades) show net buying; **or** by dollars ("selling outweighs buying"): USD sold 3x USD bought, at least $5K sold | 1.3x / 10 trades, or 1.5x / $500 |
| Large sell | one sell in the last hour worth at least 5% of the main pool's liquidity (and at least $1K) | 2% / $200 |
| Sharp drop | main pool price down 20% in an hour | 5% |
| Holder shift | top 10 wallets' share of supply moves 10 points, either way: up means supply is concentrating, down means large holders are exiting | 2 points |

Why the price adjustment: in a constant-product pool, a price fall alone lowers the pool's USD liquidity (by about the square root of the price ratio) without anyone removing anything. Rugbell computes `1 - (L1 / L0) / sqrt(P1 / P0)` and alarms only on that excess, so a normal dump is reported as a drop, and a real pull as a pull.

Card warnings (not alarms): mint authority present, freeze authority present, main pool under $10K, main pool younger than 7 days, top 10 wallets above 80%.

Alarms come only from real changes in the data. Nothing is simulated, in the app or in the demo.

## How CoinGecko API is used

All market and token data comes from the CoinGecko API onchain (GeckoTerminal) endpoints for the `solana` network, called through the app's own proxy:

| Proxy route | CoinGecko endpoint | Used for |
|---|---|---|
| `/v1/tokens` | `/onchain/networks/solana/tokens/multi/{addresses}?include=top_pools` | price, FDV, 24h volume, and each token's top pools in one call for up to 30 tokens; the deepest pool where the token is the base token becomes its main pool (liquidity, 1h/24h change, 1h buys/sells/buyers/sellers, pool age) |
| `/v1/info` | `/onchain/networks/solana/tokens/{address}/info` | holders, top 10 share, mint authority, freeze authority (refreshed at most hourly per token) |
| `/v1/pools` | `/onchain/networks/solana/pools/multi/{addresses}` | resolving a shared DEX pool link to its base token |
| `/v1/trades` | `/onchain/networks/solana/pools/{address}/trades` | the main pool's trades in the last hour: USD sold vs bought and the largest single sell (value-based sell pressure, large sell alarm) |
| `/v1/trending` | `/onchain/networks/solana/trending_pools` | "Try it" starter list for a wallet with nothing to watch yet: base tokens of today's trending Solana pools, plus SKR |

Data is attributed as "Data provided by CoinGecko" on every screen and notification that shows it.

## How Solana Mobile is used

- **Seeker Connect / Mobile Wallet Adapter** (`com.solanamobile:seeker-connect`): connect, authorization caching and restore, and `signMessages` for the sign-in message that proves wallet ownership before its holdings are imported. The app verifies the returned signature with Ed25519 (RFC 8032) against the address's public key, and imports nothing if it does not match. Tested end to end against the Mobile Wallet Adapter **Fake Wallet** on an emulator in CI.
- **Onchain data:** the connected wallet's SPL token balances (Token and Token-2022 programs, `getTokenAccountsByOwner` on mainnet) define the watchlist. The phone reads them straight from Solana's public JSON-RPC (no key involved); the proxy's `/v1/holdings` route is the fallback.
- **Seeker Genesis Token badge:** after sign-in, the app checks the wallet's Token-2022 mints onchain (`getMultipleAccounts`, TokenGroupMember extension pointing at the SGT group `GT22s89nU4iWFkNXj1Bw6uYhJJWDRPpShHt4Bk8f99Te`), again from the phone with the proxy's `/v1/seeker` as fallback, and shows a "Seeker Genesis Token holder" badge.
- **SKR:** the starter list always includes SKR (`SKRbvo6Gf7GondiT3BbTfuRDPqLWei4j2Qy2NPGZhW3`), so Seeker owners can watch the ecosystem token from the first minute.
- **Phone-only features:** background checks with WorkManager, high-priority notifications with their own vibration pattern, a home screen widget (Glance) with your riskiest tokens and why each one is flagged, and the Android share sheet as an input.
- Scaffolded with the Solana Mobile CLI from the official Kotlin template:
  `npx solana-mobile@latest create rugbell --template gh:solana-mobile/templates/mobile/kotlin-compose-minimal` (the "Scaffold" commit, the first code commit in this repo's history, is the unmodified CLI output).

## Architecture

```
Android app (Kotlin, Jetpack Compose)            Proxy (Cloudflare Worker, proxy/worker.mjs)
  Seeker Connect (MWA) ── wallet: connect, sign     holds COINGECKO_API_KEY (never in the APK)
  WorkManager (15 min) ─┐                           7 read-only routes, input validation, short cache
  Share sheet / paste ──┼── HTTPS ──────────────►   ├─► CoinGecko API (onchain, solana)
  Notifications ◄───────┘                           └─► Solana RPC (fallback for wallet reads)
  Wallet balances, SGT ── HTTPS (no key) ──► Solana mainnet JSON-RPC
```

- `app/src/main/java/com/rugbell/data/Rules.kt`: alarm rules and card warnings (unit tested in `app/src/test`).
- `data/Ed25519.kt`: verification of the sign-in signature, in plain Kotlin so it works on every supported Android version (unit tested with the RFC 8032 vectors and against the JDK's Ed25519 signer).
- `data/SolanaRpc.kt`: wallet balances and the Seeker Genesis Token check, read from the phone (response parsing unit tested).
- `data/Checker.kt`: one pass over the watchlist (fetch, compare with the last reading, record alarms, avoid repeats for 2 hours).
- `work/Watch.kt`: background worker and notifications.
- `proxy/worker.mjs`: the proxy; `proxy/server.mjs` runs the same code on Node for development and CI.
- `.github/workflows/android.yml`: unit tests, release APK, then a scripted run on an emulator with the Fake Wallet against the live API, recorded to video.

## Run it yourself

Requirements: JDK 17+ (21 recommended), Android SDK (compileSdk 37), Node 22 for the local proxy.

```bash
# 1. proxy (keeps your CoinGecko key out of the app)
cp .env.example .env            # put your key in .env
set -a; . ./.env; set +a
node proxy/server.mjs           # listens on :8787

# 2. app, pointing at the proxy (10.0.2.2 is the host as seen from the Android emulator)
./gradlew assembleDebug -PproxyUrl=http://10.0.2.2:8787
adb install app/build/outputs/apk/debug/app-debug.apk
```

Deploy the proxy as a Cloudflare Worker (`proxy/worker.mjs`, secret `COINGECKO_API_KEY`) and build the release APK with `-PproxyUrl=https://<your-worker>.workers.dev`.

For the wallet flow on an emulator, install the Fake Wallet from the [Mobile Wallet Adapter releases](https://github.com/solana-mobile/mobile-wallet-adapter/releases) (`fakewallet-v1-debug.apk`).

## Solana dApp Store readiness

The listing kit is in [`docs/dapp-store/`](docs/dapp-store/). It was checked against the Solana Mobile publishing docs on Dec 7, 2026.
- **Text:** app name, a short description (41 of 50 characters), the long description and the first release notes.
- **Graphics:** a 512 × 512 icon, a 1200 × 600 banner and four 1080 × 1920 screenshots.
- **Pages:** the privacy policy and terms of service are public HTTPS pages: [privacy](docs/privacy.md), [terms](docs/terms.md). A small static site with the same pages is ready for GitHub Pages in `docs/`.
- **APK:** it includes arm64-v8a, and `versionCode` follows the release tag. `release.yml` signs with a dedicated release key once the key's repository secrets exist. The dApp Store rejects debug builds, but the hackathon APK stays debug-signed until then so anyone can install it.
- **Publisher steps:** creating the key, passing Publisher Portal KYC and minting the App NFT are left to the publisher (listed in the kit).

## Limits

- Android runs periodic background work at most every 15 minutes, and may delay it in battery saver or Doze. A liquidity pull that completes inside one interval is reported on the next check.
- "Main pool" is the deepest pool where the token is the base token among its top pools; liquidity elsewhere is not tracked.
- The price adjustment for liquidity assumes a constant-product pool and ignores SOL's own move between two checks. For concentrated-liquidity pools (CLMM, DLMM) it is an approximation.
- Holder data and authorities come from CoinGecko's token info and can lag; top 10 wallets can include exchange and pool wallets.
- The trades endpoint returns a pool's most recent trades (up to 300 within 24 hours, per CoinGecko's docs), so for a very busy pool the "last hour" dollar totals may cover only the most recent part of the hour.
- Wallet balances come from Solana's public mainnet RPC, which is rate-limited and meant for light use. It also refuses requests from Cloudflare Workers (HTTP 403, checked Dec 7, 2026), so the phone calls it directly. A production build would use a dedicated RPC provider, set on the proxy as `SOLANA_RPC_URL`.
- The app does not trade. It tells you when to look.

## Attribution

Data provided by [CoinGecko](https://www.coingecko.com/en/api). Wallet integration by Solana Mobile Seeker Connect / Mobile Wallet Adapter.
