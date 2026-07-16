package com.apkprotector.core.tools;

import com.apkprotector.core.ExitCodes;
import com.apkprotector.core.ProtectorException;
import com.apkprotector.core.process.ProcessResult;
import com.apkprotector.core.process.ProcessRunner;
import com.apkprotector.core.sdk.AndroidSdkTools;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

public class ZipalignService {
    private final ProcessRunner runner;

    public ZipalignService(ProcessRunner runner) {
        this.runner = runner;
    }

    public ProcessResult align(AndroidSdkTools tools, Path input, Path output) throws ProtectorException {
        try {
            ProcessResult result = runner.run(
                    List.of(tools.zipalign().toString(), "-f", "-p", "4", input.toString(), output.toString()),
                    null,
                    Duration.ofMinutes(2),
                    null
            );
            if (result.exitCode() != 0) {
                throw new ProtectorException("zipalign", ExitCodes.ZIPALIGN_FAILED, result.mergedOutput());
            }
            verify(tools, output);
            return result;
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProtectorException("zipalign", ExitCodes.ZIPALIGN_FAILED, e.getMessage(), e);
        }
    }

    public void verify(AndroidSdkTools tools, Path apk) throws ProtectorException {
        try {
            ProcessResult result = runner.run(
                    List.of(tools.zipalign().toString(), "-c", "-v", "4", apk.toString()),
                    null,
                    Duration.ofMinutes(1),
                    null
            );
            if (result.exitCode() != 0) {
                throw new ProtectorException("zipalign", ExitCodes.ZIPALIGN_FAILED, result.mergedOutput());
            }
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProtectorException("zipalign", ExitCodes.ZIPALIGN_FAILED, e.getMessage(), e);
        }
    }
}
