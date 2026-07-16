# Troubleshooting

## `gradlew: permission denied`

Run with `sh ./gradlew ...` or restore executable permission with `chmod +x gradlew`.

## Missing Android SDK Tools

Run:

```sh
java -jar protector-cli/build/libs/protector-cli-all.jar doctor --android-sdk /path/to/sdk
```

The tool requires `aapt`, `zipalign`, and `apksigner` from Android SDK Build Tools.

## DPT Shell Missing Native Submodules

If `assemble` fails with missing `mbedtls`, `minizip-ng`, or `Dobby`, initialize the original repository submodules:

```sh
git submodule update --init --recursive
```

The current workspace is not a git checkout, so this command cannot be verified here.

## Passwords

Prefer interactive CLI prompts. If passwords are stored in config files, treat those files as secrets and do not commit them.
