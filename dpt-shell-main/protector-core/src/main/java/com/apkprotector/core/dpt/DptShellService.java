package com.apkprotector.core.dpt;

import com.apkprotector.core.ProtectorException;

import java.nio.file.Path;
import java.time.Duration;

public interface DptShellService {
    DptResult protect(Path dptJar, Path inputApk, Path outputDir, Duration timeout) throws ProtectorException;
}
