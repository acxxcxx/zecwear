# zecwear

A watch-only Wear OS companion for Zcash.

zecwear lets you keep an eye on a Zcash wallet from your wrist without
putting any spending power on your phone or watch. The phone app imports
a **unified full viewing key (UFVK)**, syncs in view-only mode, and sends
a small summary to the watch: a Tile, a watch-face Complication and a
notification when ZEC arrives.

> **Status: early prototype (v0.1, testnet only).** Nothing here is ready
> for real funds. The phone app imports a UFVK and syncs it on testnet,
> on screen and in the background, and sends a summary to a watch screen
> and a Tile with a hidden-by-default balance, the time of the last sync,
> a refresh button and a few colour themes. The phone sets how long a
> shown balance stays visible (default 10 seconds). A watch-face
> complication shows how fresh the data is as a ring, never an amount,
> and the watch notifies when a payment arrives, without the amount
> unless you turn it on. Two optional zecwear watch faces, a digital one
> and an analog one, show that ring by default.

## Try it

The first testnet pre-release is
[**v0.1.0-alpha.1**](https://github.com/acxxcxx/zecwear/releases/tag/v0.1.0-alpha.1).
The release page has the phone and watch APKs, install steps and
SHA-256 checksums. Both APKs are signed with the same key and built by
the [release workflow](.github/workflows/release.yml), which also adds
build provenance; to check a download:

```bash
sha256sum -c SHA256SUMS.txt
gh attestation verify zecwear-watch-0.1.0-alpha.1.apk --repo acxxcxx/zecwear
```

Testnet only (TAZ). Bug reports and feedback are welcome in the
[issues](https://github.com/acxxcxx/zecwear/issues).

## Screenshots

Wear OS emulator, testnet wallet:

<p>
  <img src="docs/images/watch-tile.png" width="180" alt="zecwear Tile in the Amber theme: ring mark and name, balance card showing four dots and TAZ with Tap to show balance, green dot with the last update time, Refresh button, and a freshness ring along the edge">
  <img src="docs/images/watch-complication.png" width="180" alt="Watch face with the zecwear complication: a nearly full freshness ring with TAZ in the middle, no amount">
  <img src="docs/images/watch-face-ring.png" width="180" alt="zecwear Ring watch face: digital time and date inside a full yellow freshness ring along the edge, TAZ at the top and an amber dot at twelve o'clock">
  <img src="docs/images/watch-face-ledger.png" width="180" alt="zecwear Ledger watch face: analog hands, yellow quarter ticks, the date at the top, an amber dot at twelve o'clock and a nearly full freshness ring with TAZ at the bottom">
  <img src="docs/images/watch-hidden.png" width="180" alt="Watch app in the Amber theme with the balance hidden: Tap to show balance, Updated 6 min ago, Synced at block 4715547, Refresh button">
  <img src="docs/images/watch-balance.png" width="180" alt="Watch app after a tap: Spendable 0.0132 TAZ, Updated 6 min ago, Synced at block 4715547">
  <img src="docs/images/watch-theme-shielded.png" width="180" alt="The watch app in the Shielded theme, dark blue with a teal button">
  <img src="docs/images/watch-theme-paper.png" width="180" alt="The watch app in the Paper theme, light cream with a dark button">
</p>

- The balance stays hidden until you tap it, on the Tile and in the app,
  and hides again after a time you choose on the phone.
- After a tap you see the spendable balance, how old the data is, and the
  block the phone has synced to. Refresh asks the phone to sync now.
- The ring on the Tile and the complication empties as the data ages.
  Data older than two hours is marked "Out of date".
- The complication never shows an amount, because a watch face cannot
  hide what it shows.
- Tap the theme name in the app to switch between colour themes.

On a square watch (emulator, before the phone has sent any data), the
app and the Tile keep their layout, and the watch faces keep their round
design with empty corners. Until the first sync the ring stays empty and
shows "--":

<p>
  <img src="docs/images/square-tile.png" width="180" alt="zecwear Tile on a square screen before the first sync: ring mark and name, Waiting for phone, Refresh button">
  <img src="docs/images/square-app.png" width="180" alt="Watch app on a square screen before the first sync: Waiting for phone, Refresh button, Theme: Amber">
  <img src="docs/images/square-face-ring.png" width="180" alt="zecwear Ring watch face on a square screen before the first sync: time and date inside an empty grey ring with -- at the top">
</p>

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
| `:watchface-ring`, `:watchface-ledger` | Optional watch faces in Watch Face Format: XML and images only, no code. Each is its own APK and shows the zecwear complication. |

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
6. First public testnet build ([v0.1.0-alpha.1](https://github.com/acxxcxx/zecwear/releases/tag/v0.1.0-alpha.1)) ✔
7. Privacy settings and hardening

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Security issues: see
[SECURITY.md](SECURITY.md). Questions: see [SUPPORT.md](SUPPORT.md).

## License

[GNU Affero General Public License v3.0](LICENSE). The Zcash Android SDK
this app builds on is also AGPL-3.0.

zecwear is an independent community project and is not affiliated with
or endorsed by the Electric Coin Company, the Zcash Foundation or Google.
"Zcash" is a trademark of the Zcash Foundation.
