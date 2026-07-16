package com.apkprotector.dpt;

import com.apkprotector.core.ExitCodes;
import com.apkprotector.core.ProtectorException;
import com.apkprotector.core.dpt.DptResult;
import com.apkprotector.core.dpt.DptShellService;
import com.apkprotector.core.process.ProcessResult;
import com.apkprotector.core.process.ProcessRunner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public class DptAdapter implements DptShellService {
    private final ProcessRunner runner;

    public DptAdapter(ProcessRunner runner) {
        this.runner = runner;
    }

    @Override
    public DptResult protect(Path dptJar, Path inputApk, Path outputDir, Duration timeout) throws ProtectorException {
        if (dptJar == null || !Files.isRegularFile(dptJar)) {
            throw new ProtectorException("dpt", ExitCodes.ARGUMENT_ERROR, "DPT jar not found: " + dptJar);
        }
        validateDptRuntimeFiles(dptJar);
        try {
            Files.createDirectories(outputDir);
            List<String> command = List.of(
                    javaCommand(),
                    "-jar",
                    dptJar.toString(),
                    "-f",
                    inputApk.toString(),
                    "-o",
                    outputDir.toString(),
                    "-x"
            );
            ProcessResult result = runner.run(command, outputDir, timeout, null);
            if (result.exitCode() != 0 || result.timedOut()) {
                throw new ProtectorException("dpt", ExitCodes.DPT_FAILED, result.mergedOutput());
            }
            Path protectedApk = locateOutput(outputDir, inputApk, result);
            return new DptResult(result, protectedApk);
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProtectorException("dpt", ExitCodes.DPT_FAILED, e.getMessage(), e);
        }
    }

    private void validateDptRuntimeFiles(Path dptJar) throws ProtectorException {
        Path executableDir = dptJar.toAbsolutePath().normalize().getParent();
        Path shellFiles = executableDir.resolve("shell-files");
        Path shellDex = shellFiles.resolve("dex").resolve("classes.dex");
        Path libs = shellFiles.resolve("libs");
        if (!Files.isDirectory(shellFiles) || !Files.isRegularFile(shellDex) || !Files.isDirectory(libs)) {
            throw new ProtectorException(
                    "dpt",
                    ExitCodes.DPT_FAILED,
                    "DPT runtime files are incomplete. Expected "
                            + shellFiles
                            + " with dex/classes.dex and libs/*.so. Build original DPT shell first: sh ./gradlew assemble. "
                            + "If assemble fails, initialize DPT native submodules such as mbedtls, minizip-ng, and Dobby."
            );
        }
    }

    private Path locateOutput(Path outputDir, Path inputApk, ProcessResult result) throws ProtectorException {
        String inputName = inputApk.getFileName().toString();
        try (Stream<Path> files = Files.list(outputDir)) {
            return files
                    .filter(path -> path.getFileName().toString().endsWith(".apk"))
                    .filter(path -> !path.getFileName().toString().equals(inputName))
                    .max(Comparator.comparingLong(this::lastModified))
                    .orElseThrow(() -> new ProtectorException("dpt", ExitCodes.DPT_FAILED,
                            "DPT completed but no APK output was found in " + outputDir
                                    + System.lineSeparator()
                                    + result.mergedOutput()));
        } catch (IOException e) {
            throw new ProtectorException("dpt", ExitCodes.DPT_FAILED, "Cannot locate DPT output: " + e.getMessage(), e);
        }
    }

    private long lastModified(Path path) {
        try {
            return Files.getLastModifiedTime(path).toMillis();
        } catch (IOException e) {
            return 0L;
        }
    }

    private String javaCommand() {
        Path javaHome = Path.of(System.getProperty("java.home"));
        Path java = javaHome.resolve("bin").resolve(System.getProperty("os.name").toLowerCase().contains("win") ? "java.exe" : "java");
        return Files.isExecutable(java) ? java.toString() : "java";
    }
}
