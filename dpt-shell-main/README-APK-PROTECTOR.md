# APK Protector

APK Protector is a Java 17-compatible CLI/GUI wrapper around DPT Shell for APKs you own or are explicitly authorized to protect.

It validates an input APK, inspects metadata, runs DPT Shell, zipaligns, signs with Android SDK `apksigner`, verifies the final signature, and writes a JSON report.

## Legal Use

Use this only on your own Android applications or APKs where you have explicit permission. It does not implement signature bypass, permission bypass, hidden payload injection, malware behavior, or anti-virus evasion.

## Build

```sh
sh ./gradlew :protector-core:test :protector-cli:shadowJar :protector-gui:shadowJar
```

Full DPT shell build requires complete native submodules:

```sh
sh ./gradlew assemble
```

## CLI

```sh
java -jar protector-cli/build/libs/protector-cli-all.jar doctor --android-sdk "$ANDROID_HOME"
java -jar protector-cli/build/libs/protector-cli-all.jar inspect --input app.apk --android-sdk "$ANDROID_HOME"
java -jar protector-cli/build/libs/protector-cli-all.jar protect \
  --input app-release.apk \
  --output ./output \
  --dpt-jar ./executable/dpt.jar \
  --android-sdk "$ANDROID_HOME" \
  --ks ./release.jks \
  --ks-alias release
```

Supported commands:

- `doctor`: checks Java, Android SDK Build Tools, `aapt`, `zipalign`, `apksigner`, and optional DPT JAR path.
- `inspect`: validates and prints APK metadata.
- `protect`: full DPT, zipalign, sign, verify pipeline.
- `align`: zipalign only.
- `sign`: apksigner only.
- `verify`: apksigner verification only.

Exit codes:

- `0`: success
- `1`: general error
- `2`: argument error
- `3`: invalid APK
- `4`: DPT failed
- `5`: zipalign failed
- `6`: signing failed
- `7`: verification failed
- `8`: environment missing

## GUI

```sh
java -jar protector-gui/build/libs/protector-gui-all.jar
```

The GUI provides file pickers, password fields, signing scheme toggles, environment check, start/cancel, progress, logs, and opening the output directory.

## Electron Desktop App

The `electron-app/` directory wraps `web-ui/` and calls `protector-cli-all.jar` from the Electron main process. Passwords are passed through child-process environment variables instead of command-line arguments. No Rust or Tauri toolchain is required.

```sh
sh ./gradlew :protector-cli:shadowJar
cd electron-app
npm install
npm run dev
```

Build a desktop bundle:

```sh
cd electron-app
npm run dist
```

## Keystore Example

```sh
keytool -genkeypair \
  -alias release \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000 \
  -keystore release.jks
```

Prefer entering passwords interactively. Do not commit keystores or password files.

## Report

The output directory receives:

- `<name>-protected-signed.apk`
- `<name>-protected-report.json`
- `<name>-protected.log` reserved for log output

The JSON report includes input/output SHA-256, package/version metadata, DEX/ABI counts, signer details, zipalign/signature verification status, timestamps, warnings, and errors.

## Compatibility Notes

See `docs/compatibility.md`. Android platform compatibility has not been claimed unless actually tested. Flutter is experimental because DPT primarily protects DEX, while Flutter app logic is usually native AOT code.
