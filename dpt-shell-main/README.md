# dpt-shell

[![](https://img.shields.io/github/license/luoyesiqiu/dpt-shell)](https://github.com/luoyesiqiu/dpt-shell/blob/main/LICENSE) [![](https://img.shields.io/github/downloads/luoyesiqiu/dpt-shell/total?color=blue)](https://github.com/luoyesiqiu/dpt-shell/releases/latest) [![](https://img.shields.io/github/issues-raw/luoyesiqiu/dpt-shell?color=red)](https://github.com/luoyesiqiu/dpt-shell/issues) ![](https://img.shields.io/badge/Android-5.0%2B-brightgreen)

English | [简体中文](./README.zh-CN.md) 

dpt-shell is an Android Dex protection shell that hollows out Dex method implementations and reconstructs them at runtime.

## Usage

### Quick uses

Go to [Releases](https://github.com/luoyesiqiu/dpt-shell/releases/latest) download `executable.zip` and unzip it, run the follow command lines in terminal: 

```shell
java -jar dpt.jar -f /path/to/android-package-file
```

### Manual builds

```shell
git clone --recursive https://github.com/luoyesiqiu/dpt-shell
cd dpt-shell
./gradlew assemble
cd executable
java -jar dpt.jar -f /path/to/android-package-file
```

### Command line options

```text
usage: java -jar dpt.jar [option] -f <package_file>
 -c,--protect-config <arg>   Protect config file.
                             
    --debug                  Make package debuggable.
    --disable-acf            Disable app component factory(just use for
                             debug).
    --dump-code              Dump the code item of DEX and save it to
                             .json files.
 -e,--exclude-abi <arg>      Exclude specific ABIs (comma separated, e.g.
                             x86,x86_64).
                             Supported ABIs:
                             - arm       (armeabi-v7a)
                             - arm64     (arm64-v8a)
                             - x86
                             - x86_64
 -f,--package-file <arg>     Need to protect android package(*.apk, *.aab)
                             file.
 -K,--keep-classes           Keeping some classes in the package can
                             improve the app's startup speed to a certain
                             extent, but it is not supported by some
                             application packages.
    --noisy-log              Open noisy log.
 -o,--output <arg>           Output directory for protected package.
 -r,--rules-file <arg>       Rules file for class names that will not be
                             protected.
 -S,--smaller                Trade some of the app's performance for a
                             smaller app size.
 -v,--version                Show program's version number.
 -vs,--verify-sign           Enable runtime app signature verification.
                             The certificate SHA-256 is computed
                             automatically from the signing keystore.
 -x,--no-sign                Do not sign package.
```

## Notice

This project has not too many tests, be careful use in prod environment. Otherwise, all consequences are at your own risk.

## Dependency or use follows project code

- [dx](https://android.googlesource.com/platform/dalvik/+/refs/heads/master/dx/)
- [Dobby](https://github.com/jmpews/Dobby)
- ~~[libzip-android](https://github.com/julienr/libzip-android)~~
- [ManifestEditor](https://github.com/WindySha/ManifestEditor)
- ~~[Xpatch](https://github.com/WindySha/Xpatch)~~
- [bhook](https://github.com/bytedance/bhook)
- [zipalign-java](https://github.com/Iyxan23/zipalign-java)
- [minizip-ng](https://github.com/zlib-ng/minizip-ng)
- [JSON-java](https://github.com/stleary/JSON-java)
- [zip4j](https://github.com/srikanth-lingala/zip4j)
- [commons-cli](https://github.com/apache/commons-cli)
- [dexmaker](https://android.googlesource.com/platform/external/dexmaker)
- [Obfuscate](https://github.com/adamyaxley/Obfuscate)

## APK Protector Wrapper

This workspace also contains `apk-protector`, a Java 17-compatible CLI/GUI wrapper for APKs you own or are explicitly authorized to protect. It validates an APK, inspects metadata, calls DPT Shell through a process adapter, runs Android SDK `zipalign`, signs with `apksigner`, verifies the final signature, and writes a JSON report.

Legal use only: do not use this project for signature bypass, permission bypass, hidden payload injection, malware, anti-virus evasion, or unauthorized third-party APK modification.

Build the wrapper:

```shell
sh ./gradlew :protector-core:test :protector-cli:shadowJar :protector-gui:shadowJar
```

Run:

```shell
java -jar protector-cli/build/libs/protector-cli-all.jar doctor --android-sdk "$ANDROID_HOME"
java -jar protector-cli/build/libs/protector-cli-all.jar inspect --input app.apk --android-sdk "$ANDROID_HOME"
java -jar protector-cli/build/libs/protector-cli-all.jar protect \
  --input app-release.apk \
  --output ./output \
  --dpt-jar ./executable/dpt.jar \
  --android-sdk "$ANDROID_HOME" \
  --ks ./release.jks \
  --ks-alias release
java -jar protector-gui/build/libs/protector-gui-all.jar
```

Electron desktop app:

```shell
sh ./gradlew :protector-cli:shadowJar
cd electron-app
npm install
npm run dev
```

Create a keystore:

```shell
keytool -genkeypair -alias release -keyalg RSA -keysize 2048 -validity 10000 -keystore release.jks
```

Outputs:

- `<name>-protected-signed.apk`
- `<name>-protected-report.json`
- `<name>-protected.log`

Docs:

- `README-APK-PROTECTOR.md`
- `docs/architecture.md`
- `docs/compatibility.md`
- `docs/troubleshooting.md`
- `docs/security-notes.md`

Important compatibility note: DPT primarily protects DEX. Flutter application logic is commonly compiled into native AOT artifacts such as `libapp.so`; this tool does not claim complete Flutter protection.
