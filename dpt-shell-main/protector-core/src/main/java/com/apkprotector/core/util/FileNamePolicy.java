package com.apkprotector.core.util;

import java.nio.file.Path;

public final class FileNamePolicy {
    private FileNamePolicy() {
    }

    public static String protectedApkName(Path input) {
        return replaceSuffix(input, "-protected-signed.apk");
    }

    public static String reportName(Path input) {
        return replaceSuffix(input, "-protected-report.json");
    }

    public static String logName(Path input) {
        return replaceSuffix(input, "-protected.log");
    }

    private static String replaceSuffix(Path input, String suffix) {
        String name = input.getFileName().toString();
        String stem = name.toLowerCase().endsWith(".apk") ? name.substring(0, name.length() - 4) : name;
        return stem + suffix;
    }
}
