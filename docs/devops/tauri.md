# Desktop and Android app with Tauri (FTW-89)

`frontend/apps/fleet` (login and vehicle list, FTW-46) is packaged with Tauri 2 for Windows and
Android (ADR-023). Spec: [`docs/specs/FTW-89.md`](../specs/FTW-89.md).

There are two variants. Both use the Keycloak public client `fleetpulse-app`.

| Variant | App name | Build variables | Desktop | Android |
| --- | --- | --- | --- | --- |
| QA | FleetPulse Fleet QA | `frontend/apps/fleet/.env.qa.local` | `pnpm desktop:qa` | `pnpm android:qa` |
| PROD | FleetPulse Fleet | `frontend/apps/fleet/.env.prod.local` | `pnpm desktop:prod` | `pnpm android:prod` |

Both variants share the application id `com.fleetpulse.fleet`: install one at a time.

## 1. Prerequisites (Windows)

1. Node 24 and pnpm (`corepack enable`), as for the web app.
2. Rust stable with the MSVC toolchain: install from https://rustup.rs, then
   `rustup default stable-msvc`.
3. Build Tools for Visual Studio 2022 with *Desktop development with C++* (MSVC and the
   Windows SDK). WebView2 is already part of Windows 10 and 11.
4. Android only:
   - Android Studio with the SDK Platform, *SDK Command-line Tools*, *NDK (Side by side)* and
     *Android SDK Platform-Tools*.
   - The JDK of Android Studio.
   - Environment variables (PowerShell, then open a new terminal):

     ```powershell
     [System.Environment]::SetEnvironmentVariable("JAVA_HOME", "C:\Program Files\Android\Android Studio\jbr", "User")
     [System.Environment]::SetEnvironmentVariable("ANDROID_HOME", "$env:LocalAppData\Android\Sdk", "User")
     [System.Environment]::SetEnvironmentVariable("NDK_HOME", "$env:LocalAppData\Android\Sdk\ndk\<version>", "User")
     ```

   - Rust targets:
     `rustup target add aarch64-linux-android armv7-linux-androideabi i686-linux-android x86_64-linux-android`

Full list: https://v2.tauri.app/start/prerequisites/

## 1.1 Rust lock file (`Cargo.lock`)

`frontend/apps/fleet/src-tauri/Cargo.lock` is **not** committed in FTW-89 (it is in
`src-tauri/.gitignore`) to keep the PR small. `cargo` makes it on the first build.
`Cargo.toml` pins `tauri = "=2.13.0"` and `tauri-build = "=2.8.0"`; the inner crates can get
newer compatible versions. The exact versions of the FTW-89 test are listed in
[`frontend/apps/fleet/README.md`](../../frontend/apps/fleet/README.md) (section 4). `Cargo.lock` will be
committed again with the pipeline of FTW-91.

## 2. Build variables

```powershell
cd frontend/apps/fleet
Copy-Item .env.qa.example .env.qa.local
Copy-Item .env.prod.example .env.prod.local
```

Replace `fleetpulse.example.com` with the real domain. The `*.local` files are ignored by Git.

## 3. Desktop

```powershell
pnpm install
pnpm --filter @fleetpulse/ui build
cd frontend/apps/fleet
pnpm desktop:dev      # window with hot reload against QA (http://localhost:1420)
pnpm desktop:qa       # installer of QA
pnpm desktop:prod     # installer of PROD
```

The installers are in `frontend/apps/fleet/src-tauri/target/release/bundle/msi/` and `.../nsis/`.
The first build compiles about 400 Rust crates and takes several minutes.

## 4. Android

The Android project `frontend/apps/fleet/src-tauri/gen/android/` is **not** committed (it is in
`src-tauri/.gitignore`). Each developer generates it once, for their own Android SDK:

```powershell
cd frontend/apps/fleet
pnpm tauri android init
```

```powershell
cd frontend/apps/fleet
pnpm android:qa           # APK of QA
pnpm android:prod         # APK of PROD
```

For this sprint the scripts make a **debug** APK: it installs on any phone or emulator
without a signing key (`adb install -r <file>.apk`, or copy it to the phone). It is in
`frontend/apps/fleet/src-tauri/gen/android/app/build/outputs/apk/universal/debug/`.
A signed release APK (section 5) comes with the pipeline of FTW-91.

## 5. Signing the APK

The keystore and its passwords never go into the repository.

```powershell
keytool -genkey -v -keystore $env:USERPROFILE\fleetpulse-upload.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
```

Create `frontend/apps/fleet/src-tauri/gen/android/keystore.properties` (ignored by Git) with
`password`, `keyAlias` and `storeFile`, and read it in `app/build.gradle.kts` as in
https://v2.tauri.app/distribute/sign/android/. The CI pipeline (FTW-91) will read the same
values from GitHub secrets.

## 6. Delivery

Attach the installers and the APKs to the GitHub release (or the Confluence page of the
sprint). Never commit them.

## 7. Server configuration (once per environment)

The app runs in a web view whose origin is `http://tauri.localhost` (Windows and Android) or
`tauri://localhost` (Linux and macOS). Both QA and PROD need:

1. `CORS_ALLOWED_ORIGINS` of core-api and the API gateway with these origins. They are already
   in `infra/compose.qa.yaml` and `infra/compose.prod.yaml`: pull the new compose file and run
   `docker compose -f infra/compose.<env>.yaml up -d core-api api-gateway`.
2. The client `fleetpulse-app` in Keycloak. `--import-realm` does not change a realm that
   already exists, so in the admin console of QA and PROD open
   **Clients → fleetpulse-app → Settings** and add:
   - **Valid redirect URIs:** `http://tauri.localhost/callback`, `tauri://localhost/callback`
   - **Valid post logout redirect URIs:** `http://tauri.localhost/*`, `tauri://localhost/*`
   - **Web origins:** `http://tauri.localhost`, `tauri://localhost`

   In QA also add `http://localhost:1420/*` to the post logout URIs, for `pnpm desktop:dev`.

## 8. Troubleshooting

- `Invalid parameter: redirect_uri` on the Keycloak page: step 7.2 is missing in that
  environment.
- The list shows an error and the dev tools show a CORS error: step 7.1 is missing.
- `linker link.exe not found`: install the C++ Build Tools (prerequisite 3), restart and run
  `rustup default stable-msvc`.
- `Cannot find module '@fleetpulse/ui'`: run `pnpm --filter @fleetpulse/ui build` first.
