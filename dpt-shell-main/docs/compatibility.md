# Compatibility

Validated in this workspace:

- Java runtime: OpenJDK 20.0.2 compiling new modules with `--release 17`.
- Gradle wrapper: 8.14.
- Android Gradle Plugin: 8.10.0.
- Android SDK installed locally: platforms 28-35, build-tools 28.0.3 through 35.0.0.
- New `apk-protector` modules: compiled, unit-tested, and fat JARs built.

Not fully validated:

- Full DPT native shell build, because required submodules are missing under `shell/src/main/cpp/external`.
- Android 8/10/12/13/14/15 runtime behavior.
- Android 16, because SDK 36 was not installed locally.
- Flutter APK protection. DPT primarily processes DEX; Flutter business logic is commonly in native AOT artifacts such as `libapp.so`, which this tool does not claim to protect.

Local build adaptations made for this workspace:

- `compileSdkVersion`/`targetSdkVersion` set to 35 because Android 36 was not installed.
- `ndkVersion` set to 26.3.11579264 because NDK 27 installation failed with a corrupt ZIP.
- CMake minimum lowered to 3.22.1 because only 3.18.1 and 3.22.1 were installed. The CMake file did not appear to use 3.31-specific syntax.
