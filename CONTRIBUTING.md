# Contributing to zecwear

zecwear is an open community project. Bug reports, testing on real
watches, translations, documentation fixes and code are all welcome. No
membership or prior approval is needed.

Because the app handles a viewing key, changes that touch key storage,
sync or the phone to watch protocol get a closer review (see §5).

## 1. Code of Conduct

Everyone taking part follows the [Code of Conduct](CODE_OF_CONDUCT.md).

## 2. Security

Do **not** open a public issue for a vulnerability. Follow
[SECURITY.md](SECURITY.md).

## 3. Getting started

Documentation and template changes can be made straight from a fork in
the browser. For code changes you need JDK 17 and the Android SDK
(platform 36).

```bash
git clone https://github.com/acxxcxx/zecwear.git
cd zecwear
./gradlew build
```

Use the Wear OS and phone emulators from Android Studio, paired with each
other, unless your change needs a physical device.

## 4. Workflow

1. Read the [README](README.md) to see where the project stands.
2. For larger features, open an issue first so scope can be agreed early.
   Bug fixes and docs need no discussion first.
3. Fork, then create a focused branch from `main`, for example
   `feature/complication-privacy` or `fix/tile-refresh`.
4. Add or update tests when you change code.
5. Sign off every commit (`git commit -s`, see §6) and open a pull request
   against `main`.
6. CI runs build, Android lint, ktlint, detekt and unit tests.
7. A maintainer reviews in proportion to the risk of the change.

### Commit messages

Use [Conventional Commits](https://www.conventionalcommits.org/) in
English:

- `feat:` new user-facing behaviour
- `fix:` bug fix
- `docs:` documentation only
- `refactor:` code change without behaviour change
- `test:` tests only
- `build:` Gradle, dependencies, packaging
- `ci:` GitHub Actions
- `security:` hardening or vulnerability fix

```text
feat(wear): add balance complication
fix(app): stop sync worker when the key is removed
```

### Project rules

1. **No spending capability.** Never add code that stores, derives or
   asks for a seed phrase or spending key.
2. **The viewing key stays on the phone.** It must not reach the watch,
   logs, analytics, crash reports, backups or any server.
3. **Integers for money.** Amounts are `Long` zatoshi
   (1 ZEC = 100,000,000 zatoshi). No `Float` or `Double` in models or the
   protocol; decimals exist only when formatting for display.
4. **Minimal watch payload.** The Data Layer summary carries no address,
   memo, transaction id or key. A unit test enforces this.
5. **Private by default.** Balances on the watch are hidden until the
   user chooses otherwise.
6. **Versioned protocol.** Changes to the Data Layer format bump the
   schema version and keep the old version readable or rejected cleanly.
7. **Testnet first.** New sync behaviour is proven on testnet before it
   is enabled for mainnet.

## 5. Verification and review

| Change | Run locally | Review |
|---|---|---|
| Docs, templates, translations | Check links render | Light |
| UI only (`:wear` screens, layout) | `./gradlew build ktlint detektAll` | Normal |
| `:shared` model or protocol | Above, plus new unit tests | Careful |
| Key storage, sync, backup rules, permissions | Above, plus a manual testnet run described in the PR | Strict, two passes |
| Dependencies, Gradle, CI | `./gradlew build ktlint detektAll` | Careful |

`./gradlew ktlintFormat` fixes most style findings for you.

## 6. Developer Certificate of Origin

By signing off a commit you agree to the
[Developer Certificate of Origin 1.1](https://developercertificate.org/):
you wrote the change, or have the right to submit it under the project
license (AGPL-3.0). Add the sign-off with:

```bash
git commit -s -m "fix(app): ..."
```

Use a name you are comfortable making public. A GitHub noreply address
is fine.

## 7. License

Contributions are licensed under the
[GNU AGPL v3.0](LICENSE), the same as the project.
