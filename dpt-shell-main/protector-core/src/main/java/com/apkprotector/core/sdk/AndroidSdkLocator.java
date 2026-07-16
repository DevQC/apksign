package com.apkprotector.core.sdk;

import com.apkprotector.core.ExitCodes;
import com.apkprotector.core.ProtectorException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

public class AndroidSdkLocator {
    public AndroidSdkTools locate(Path configuredSdk, String configuredBuildToolsVersion) throws ProtectorException {
        Path sdk = firstExisting(
                configuredSdk,
                envPath("ANDROID_HOME"),
                envPath("ANDROID_SDK_ROOT"),
                Path.of(System.getProperty("user.home"), "Library", "Android", "sdk"),
                Path.of(System.getProperty("user.home"), "Android", "Sdk")
        ).orElseThrow(() -> missing("Android SDK not found. Set --android-sdk, ANDROID_HOME, or ANDROID_SDK_ROOT."));

        Path buildToolsRoot = sdk.resolve("build-tools");
        if (!Files.isDirectory(buildToolsRoot)) {
            throw missing("Android SDK build-tools directory not found: " + buildToolsRoot);
        }

        Path versionDir = configuredBuildToolsVersion == null || configuredBuildToolsVersion.isBlank()
                ? newestBuildTools(buildToolsRoot)
                : buildToolsRoot.resolve(configuredBuildToolsVersion);
        if (!Files.isDirectory(versionDir)) {
            throw missing("Requested Android build-tools version not found: " + versionDir);
        }

        Path apksigner = executable(versionDir, "apksigner");
        Path zipalign = executable(versionDir, "zipalign");
        Path aapt = executable(versionDir, "aapt");
        requireExecutable(apksigner, "apksigner");
        requireExecutable(zipalign, "zipalign");
        requireExecutable(aapt, "aapt");
        return new AndroidSdkTools(sdk, versionDir.getFileName().toString(), aapt, apksigner, zipalign);
    }

    private Path newestBuildTools(Path buildToolsRoot) throws ProtectorException {
        try (Stream<Path> children = Files.list(buildToolsRoot)) {
            return children
                    .filter(Files::isDirectory)
                    .max(Comparator.comparing(path -> path.getFileName().toString(), AndroidSdkLocator::compareVersions))
                    .orElseThrow(() -> missing("No Android build-tools versions found in " + buildToolsRoot));
        } catch (IOException e) {
            throw missing("Cannot list Android build-tools: " + e.getMessage());
        }
    }

    private static int compareVersions(String left, String right) {
        String[] a = left.split("\\.");
        String[] b = right.split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int ai = i < a.length ? parseInt(a[i]) : 0;
            int bi = i < b.length ? parseInt(b[i]) : 0;
            int cmp = Integer.compare(ai, bi);
            if (cmp != 0) {
                return cmp;
            }
        }
        return left.compareTo(right);
    }

    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private Path executable(Path dir, String name) {
        boolean windows = System.getProperty("os.name").toLowerCase(Locale.US).contains("win");
        return dir.resolve(windows ? name + ".bat" : name);
    }

    private void requireExecutable(Path path, String name) throws ProtectorException {
        if (!Files.isRegularFile(path) || !Files.isExecutable(path)) {
            throw missing(name + " not found or not executable: " + path);
        }
    }

    private Optional<Path> firstExisting(Path... paths) {
        for (Path path : paths) {
            if (path != null && Files.isDirectory(path)) {
                return Optional.of(path.toAbsolutePath().normalize());
            }
        }
        return Optional.empty();
    }

    private Path envPath(String name) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? null : Path.of(value);
    }

    private ProtectorException missing(String message) {
        return new ProtectorException("environment", ExitCodes.ENVIRONMENT_MISSING, message);
    }
}
