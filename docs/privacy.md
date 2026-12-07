# Rugbell Privacy Policy

Last updated: December 7, 2026

Rugbell is an Android app that watches the Solana tokens you hold and raises an alarm when the market data shows signs of a rug pull. It has no accounts, no sign-up, no ads and no analytics or tracking libraries.

## What stays on your phone

- Your public wallet address, after you connect a wallet through Mobile Wallet Adapter or Seeker Connect.
- Your watchlist, recent token readings, alarm history and settings.
- The sign-in message your wallet signs. The signature is not sent anywhere.

Uninstalling the app deletes all of this. Rugbell never asks for your private key or recovery phrase and cannot move your funds.

## What leaves your phone, and to whom

- **A public Solana RPC endpoint** (`api.mainnet-beta.solana.com`). It receives your public wallet address so the app can read your token balances and check for a Seeker Genesis Token. This is public onchain data.
- **The Rugbell proxy** (`rugbell-proxy.rugbell.workers.dev`, hosted on Cloudflare Workers). It receives the token and pool addresses you watch and uses them to fetch market data from the CoinGecko API. If the direct Solana read fails, the app sends your public wallet address to the proxy instead, which reads the same public balances. The proxy does not store requests or keep logs of its own.
- **CoinGecko** receives token and pool addresses from the proxy. It does not receive your IP address or your wallet address from Rugbell.

Cloudflare, as the host of the proxy, may process your IP address as described in its own privacy policy.

## Notifications

Alarms are created on your phone by a background check that runs about every 15 minutes. There is no push server, and no notification token is collected.

## Children

Rugbell is not directed at children under 13.

## Changes and contact

If this policy changes, the new version will be posted here with a new date. Questions: open an issue at https://github.com/NohTaeHo1/rugbell/issues.
