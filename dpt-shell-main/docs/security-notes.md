# Security Notes

This tool is intended only for APKs you own or are explicitly authorized to process.

Implemented safeguards:

- Only processes the exact APK path provided by the user.
- Does not scan directories automatically.
- Does not upload APKs.
- Rejects APK ZIP entries with unsafe traversal-style paths.
- Uses `ProcessBuilder` argument arrays rather than shell string concatenation.
- Prevents the final output path from overwriting the input APK unless a different output is chosen.
- Supplies signing passwords to `apksigner` through environment variables.
- Does not modify keystores.
- Does not implement signature bypass, permission bypass, hidden payload injection, or anti-virus evasion.

Limitations:

- DPT Shell itself rewrites APK structure and injects its shell runtime. Review DPT behavior before production use.
- Runtime compatibility must be tested on real devices or emulators before release.
