package com.apkprotector.core.sdk;

import java.nio.file.Path;

public record AndroidSdkTools(Path sdkRoot, String buildToolsVersion, Path aapt, Path apksigner, Path zipalign) {
}
