# Security Policy

zecwear is an early prototype that runs on testnet. It never holds a seed
or spending key, but it does store a **full viewing key**, which reveals
the transaction history of a wallet. Leaks of that key, or of the data it
unlocks, are treated as security issues.

## Reporting a vulnerability

Please **do not** open a public issue.

Report privately through GitHub:
**Security → Report a vulnerability** on this repository
(GitHub private vulnerability reporting).

Include what you found, how to reproduce it, the affected version or
commit, and the device / Android / Wear OS version if relevant.

You can expect an acknowledgement within 7 days. We will keep you
updated while a fix is prepared and credit you in the release notes
unless you prefer otherwise.

## In scope

- The viewing key leaving the phone (to the watch, logs, backups,
  crash reports, other apps or the network other than lightwalletd).
- The stored viewing key being readable from outside the app's private
  storage (backups, exported files, other apps).
- The watch payload exposing addresses, memos, transaction ids or keys.
- Data shown on the watch while privacy mode is on.
- Exported components or intents that leak wallet data.

## Out of scope

- Bugs in the upstream Zcash Android SDK or lightwalletd servers (report
  those upstream; we are happy to help coordinate).
- Attacks that need an unlocked, rooted or already compromised device.
- Testnet funds.

## Supported versions

Only the latest commit on `main` is supported during the prototype phase.
