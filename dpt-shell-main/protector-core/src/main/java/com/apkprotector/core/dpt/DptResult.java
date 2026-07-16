package com.apkprotector.core.dpt;

import com.apkprotector.core.process.ProcessResult;

import java.nio.file.Path;

public record DptResult(ProcessResult processResult, Path protectedApk) {
}
