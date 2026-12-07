# Solana dApp Store listing kit

Everything the [dApp Store Publisher Portal](https://publish.solanamobile.com) asks for when a new app is added, checked against the Solana Mobile docs ([submit a new app](https://docs.solanamobile.com/dapp-store/submit-new-app), [listing page guidelines](https://docs.solanamobile.com/dapp-store/listing-page-guidelines), [build and sign an APK](https://docs.solanamobile.com/dapp-store/build-and-sign-an-apk)) on December 7, 2026.

## Listing text

| Field | Value | Limit |
|---|---|---|
| App name | Rugbell | 25 characters (7 used) |
| Package name | `com.rugbell` | must match `applicationId` exactly |
| Short description | Rug alarms for the Solana tokens you hold | 50 characters (41 used) |
| Website | https://github.com/NohTaeHo1/rugbell | public HTTPS, about the app |
| Privacy policy | https://github.com/NohTaeHo1/rugbell/blob/main/docs/privacy.md | public HTTPS |
| Terms of service | https://github.com/NohTaeHo1/rugbell/blob/main/docs/terms.md | public HTTPS |

`docs/index.html`, `privacy.html` and `terms.html` are the same pages as a small static site, ready for GitHub Pages (main branch, `/docs`) if a project site is preferred over the GitHub links.
| Support | https://github.com/NohTaeHo1/rugbell/issues | |

**Long description**

Long-tail Solana tokens can lose most of their liquidity in minutes, and holders usually find out hours later from a chart. Rugbell watches the tokens you hold and wakes you up first.

Connect with Seeker Connect (Mobile Wallet Adapter) and sign one message to show the wallet is yours. Rugbell imports the tokens you hold, or you can share a post, contract address or DEX link to it from X or Telegram. An empty wallet can start from today's trending Solana tokens plus SKR.

About every 15 minutes, even with the app closed, Rugbell compares fresh CoinGecko onchain data with the last reading and raises an alarm when liquidity leaves the main pool beyond what the price move explains, sellers outweigh buyers in the last hour, one sell takes a large share of the pool, the price drops sharply within the hour, or the top 10 wallets' share moves sharply.

Alarms arrive as notifications with their own vibration pattern and open a plain-language risk card. A home screen widget shows the riskiest tokens and why. Seeker Genesis Token holders get a badge, verified onchain. Every threshold is shown in the app. Rugbell is read-only: it never asks for your recovery phrase and cannot move funds.

Data provided by CoinGecko. Not financial advice.

**What's new (first release)**

First release: wallet import with Seeker Connect, background checks about every 15 minutes, alarm notifications, a home screen widget and the Seeker Genesis Token badge.

## Graphics

| Asset | File | Requirement |
|---|---|---|
| App icon | [`icon-512.png`](icon-512.png) | 512 × 512, solid background (no transparency) |
| Banner | [`banner-1200x600.png`](banner-1200x600.png) | 1200 × 600 |
| Screenshots | [`screenshots/`](screenshots/) (4 files) | 4 to 8, same size, 9:16 portrait, ≤ 3 MB each: these are 1080 × 1920 PNGs |

The screenshots are the app's real emulator captures from CI, centered on the app's background color to fit 9:16.

## APK

| Requirement | Status |
|---|---|
| arm64-v8a | Yes. The v0.3.0 APK includes `lib/arm64-v8a` (from androidx graphics), and everything else is Kotlin. |
| Higher `versionCode` for every update | Yes. `versionCode` follows the release tag (v1.2.3 → 10203). |
| Release key, not debug ("Debug builds are rejected") | **Ready, not yet issued.** `release.yml` signs with a dedicated key when the repository secrets `RUGBELL_KEYSTORE_B64`, `RUGBELL_KEYSTORE_PASSWORD`, `RUGBELL_KEY_ALIAS` and `RUGBELL_KEY_PASSWORD` exist. Until then the hackathon APK is debug-signed so anyone can install it. The key must stay the same for every later update. |

## Left for the publisher

The publisher must do these personally, so they are not in this repo:

1. Create the release keystore (`keytool -genkey -v -keystore rugbell-release.keystore -alias rugbell -keyalg RSA -keysize 2048 -validity 10000`), keep it offline and add the four secrets above.
2. Sign up at the Publisher Portal and pass KYC, then connect a new Solana wallet holding a small amount of SOL. Saving the dApp mints the App NFT, and each release mints a Release NFT.
3. Upload the signed APK from a GitHub release (`release.yml`), with the text and graphics above.
