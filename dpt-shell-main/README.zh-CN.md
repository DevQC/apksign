# dpt-shell

[![](https://img.shields.io/github/license/luoyesiqiu/dpt-shell)](https://github.com/luoyesiqiu/dpt-shell/blob/main/LICENSE) [![](https://img.shields.io/github/downloads/luoyesiqiu/dpt-shell/total?color=blue)](https://github.com/luoyesiqiu/dpt-shell/releases/latest) [![](https://img.shields.io/github/issues-raw/luoyesiqiu/dpt-shell?color=red)](https://github.com/luoyesiqiu/dpt-shell/issues) ![](https://img.shields.io/badge/Android-5.0%2B-brightgreen)

[English](./README.md) | 简体中文 

dpt-shell 是一种将 dex 文件中的函数代码抽空，然后在程序运行时将函数代码填回的那么一种壳。

## 用法

### 快速使用

转到 [Releases](https://github.com/luoyesiqiu/dpt-shell/releases/latest) 页面下载 `executable.zip`，解压，执行以下命令：

```shell
java -jar dpt.jar -f /path/to/android-package-file
```

### 手动编译

```shell
git clone --recursive https://github.com/luoyesiqiu/dpt-shell
cd dpt-shell
./gradlew assemble
cd executable
java -jar dpt.jar -f /path/to/android-package-file
```

### 命令行参数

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

## 原理解析

[How it works](doc/HowItWorks.zh-CN.md)

## 声明

本项目未经大量测试，仅用于学习交流，不要线上使用，否则自行承担后果。

## 使用或依赖以下项目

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

## APK Protector 包装工具

当前工作区新增了 `apk-protector`，这是一个面向“自有或已获授权 APK”的 Java 17 兼容 CLI/GUI 包装工具。它会校验 APK、读取基础信息、通过进程方式调用 DPT Shell、执行 Android SDK `zipalign`、使用 `apksigner` 签名、验证最终签名并生成 JSON 报告。

仅限合法使用：不要将本项目用于签名绕过、权限绕过、隐藏载荷、恶意软件、反病毒规避或未授权第三方 APK 篡改。

构建包装工具：

```shell
sh ./gradlew :protector-core:test :protector-cli:shadowJar :protector-gui:shadowJar
```

运行示例：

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

创建 keystore：

```shell
keytool -genkeypair -alias release -keyalg RSA -keysize 2048 -validity 10000 -keystore release.jks
```

输出文件：

- `<name>-protected-signed.apk`
- `<name>-protected-report.json`
- `<name>-protected.log`

更多文档：

- `README-APK-PROTECTOR.md`
- `docs/architecture.md`
- `docs/compatibility.md`
- `docs/troubleshooting.md`
- `docs/security-notes.md`

重要兼容性说明：DPT 主要处理 DEX。Flutter 业务逻辑通常位于 `libapp.so` 等 native AOT 产物中，本工具不声称能完整保护 Flutter 应用。
