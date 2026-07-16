package com.apkprotector.core.process;

import java.time.Duration;
import java.util.List;

public record ProcessResult(List<String> command, int exitCode, String stdout, String stderr, Duration duration, boolean timedOut) {
    public String mergedOutput() {
        if (stderr == null || stderr.isBlank()) {
            return stdout == null ? "" : stdout;
        }
        if (stdout == null || stdout.isBlank()) {
            return stderr;
        }
        return stdout + System.lineSeparator() + stderr;
    }
}
