# zecwear

A watch-only Zcash companion for Wear OS.

zecwear lets you keep an eye on a Zcash wallet from your wrist without
putting any spending power on your phone or watch. The phone app imports
a **unified full viewing key (UFVK)**, syncs in view-only mode, and sends
a small summary to the watch: a Tile, a watch-face Complication and a
notification when ZEC arrives.

> **Status: early prototype (v0.1, testnet only).** Nothing here is ready
> for real funds. The phone app imports a UFVK and syncs it on testnet,
> on screen and in the background, and sends a summary to a simple watch
> screen with a refresh button. Tile, Complication and notifications are
> not written yet.

## Why view-only

- No seed phrase and no spending key ever exist in this app.
- The UFVK stays on the phone, inside the Zcash SDK's wallet database in
  the app's private storage. zecwear keeps no other copy. It is never
  sent to the watch, written to logs, or included in backups. See the
  [threat model](docs/threat-model.md).
- The watch only receives a summary: balances in zatoshi, sync height,
  and up to five recent transactions (direction, amount, block height).
  No addresses, memos, transaction ids or keys.
- Balances on the watch are hidden by default.

Be aware that a full viewing key reveals both incoming **and outgoing**
transactions of the account. Treat it as sensitive.

## Modules

| Module | Purpose |
|---|---|
| `:shared` | Plain Kotlin data model and Data Layer protocol. No Zcash SDK. |
| `:app` | Phone app: UFVK import, view-only sync, background sync, sender. |
| `:wear` | Watch app: Tile, Complication, notifications, receiver. No Zcash SDK. |

Phone and watch apps share the application id `io.github.acxxcxx.zecwear`
so the Wearable Data Layer can pair them.

## Building

Requirements: JDK 17 and the Android SDK (platform 36).

```bash
./gradlew build              # compile, Android lint, unit tests
./gradlew ktlint detektAll   # style and static analysis
./gradlew ktlintFormat       # fix style issues
```

## Roadmap

1. Repository skeleton and shared model ✔
2. View-only sync on the phone (testnet), checked against the source wallet ✔
3. Background sync and key storage review ✔
4. Phone to watch protocol over the Wearable Data Layer ✔
5. Tile, Complication and incoming-payment notifications
6. Privacy settings, hardening and a first public testnet build

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Security issues: see
[SECURITY.md](SECURITY.md). Questions: see [SUPPORT.md](SUPPORT.md).

## License

[GNU Affero General Public License v3.0](LICENSE). The Zcash Android SDK
this app builds on is also AGPL-3.0.

zecwear is an independent community project and is not affiliated with
or endorsed by the Electric Coin Company, the Zcash Foundation or Google.
"Zcash" is a trademark of the Zcash Foundation.
