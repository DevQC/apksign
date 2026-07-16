# APK Protector Electron App

This desktop app loads `../web-ui` and calls the existing Java fat JAR:

```text
protector-cli/build/libs/protector-cli-all.jar
```

Passwords are not passed on the command line. The Electron main process sets:

- `APK_PROTECTOR_KS_PASS`
- `APK_PROTECTOR_KEY_PASS`

and invokes:

```sh
java -jar protector-cli-all.jar protect ... --ks-pass-env APK_PROTECTOR_KS_PASS --key-pass-env APK_PROTECTOR_KEY_PASS
```

## Prerequisites

- Java 17 or newer
- Node.js and npm
- Android SDK Build Tools with `aapt`, `zipalign`, and `apksigner`

## Run

From the repository root:

```sh
sh ./gradlew :protector-cli:shadowJar
cd electron-app
npm install
npm run dev
```

## Package

```sh
cd electron-app
npm run dist
```
