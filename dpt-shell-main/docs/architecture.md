# Architecture

`apk-protector` wraps DPT Shell instead of rewriting it.

Pipeline:

1. Validate the user-provided APK path and ZIP structure.
2. Inspect metadata with ZIP parsing, `aapt`, `zipalign`, and `apksigner` where available.
3. Call DPT Shell through `ProcessBuilder` with `-x` so signing is handled externally.
4. Run Android SDK `zipalign -f -p 4` and `zipalign -c -v 4`.
5. Run `apksigner sign` with passwords supplied through environment variables, not command-line plaintext.
6. Run `apksigner verify --verbose --print-certs`.
7. Atomically move the final APK and write a JSON report.

Modules:

- `protector-core`: validation, SDK discovery, subprocess execution, signing, verification, reports, and pipeline orchestration.
- `dpt-adapter`: DPT Shell process adapter.
- `protector-cli`: Picocli command line entry point.
- `protector-gui`: JavaFX desktop UI.
- `dpt` and `shell`: original DPT Shell modules.
