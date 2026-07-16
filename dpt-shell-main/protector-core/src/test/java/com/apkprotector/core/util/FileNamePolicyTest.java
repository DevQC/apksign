package com.apkprotector.core.util;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FileNamePolicyTest {
    @Test
    void createsExpectedNames() {
        Path input = Path.of("app release.apk");
        assertEquals("app release-protected-signed.apk", FileNamePolicy.protectedApkName(input));
        assertEquals("app release-protected-report.json", FileNamePolicy.reportName(input));
        assertEquals("app release-protected.log", FileNamePolicy.logName(input));
    }
}
