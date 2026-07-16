package com.apkprotector.core.io;

import com.apkprotector.core.ExitCodes;
import com.apkprotector.core.ProtectorException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class ApkValidator {
    private final long maxBytes;

    public ApkValidator(long maxBytes) {
        this.maxBytes = maxBytes;
    }

    public void validateInput(Path input) throws ProtectorException {
        if (input == null) {
            throw invalid("Input APK is required.");
        }
        Path normalized = input.toAbsolutePath().normalize();
        if (!Files.exists(normalized)) {
            throw invalid("Input APK does not exist: " + normalized);
        }
        if (!Files.isRegularFile(normalized)) {
            throw invalid("Input APK is not a regular file: " + normalized);
        }
        if (!normalized.getFileName().toString().toLowerCase(Locale.US).endsWith(".apk")) {
            throw invalid("Input file must use .apk extension: " + normalized);
        }
        try {
            long size = Files.size(normalized);
            if (maxBytes > 0 && size > maxBytes) {
                throw invalid("Input APK exceeds configured max size: " + size + " bytes");
            }
        } catch (IOException e) {
            throw invalid("Cannot read input APK size: " + e.getMessage());
        }
        inspectZip(normalized);
    }

    public void validateOutput(Path input, Path outputDirectory, String outputName, boolean force) throws ProtectorException {
        if (outputDirectory == null) {
            throw invalid("Output directory is required.");
        }
        try {
            Files.createDirectories(outputDirectory);
        } catch (IOException e) {
            throw invalid("Cannot create output directory: " + outputDirectory);
        }
        if (!Files.isDirectory(outputDirectory) || !Files.isWritable(outputDirectory)) {
            throw invalid("Output directory is not writable: " + outputDirectory);
        }
        Path output = outputDirectory.resolve(outputName).toAbsolutePath().normalize();
        if (input.toAbsolutePath().normalize().equals(output)) {
            throw invalid("Output APK must not overwrite the input APK.");
        }
        if (Files.exists(output) && !force) {
            throw invalid("Output APK already exists. Use --force to overwrite: " + output);
        }
    }

    private void inspectZip(Path input) throws ProtectorException {
        boolean hasManifest = false;
        boolean hasDex = false;
        try (ZipFile zip = new ZipFile(input.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                if (name.startsWith("/") || name.contains("..") || name.contains("\\..\\")) {
                    throw invalid("APK contains unsafe ZIP entry path: " + name);
                }
                if ("AndroidManifest.xml".equals(name)) {
                    hasManifest = true;
                }
                if (name.matches("classes(\\d*)\\.dex")) {
                    hasDex = true;
                }
            }
        } catch (IOException e) {
            throw invalid("Input APK cannot be read as ZIP: " + e.getMessage());
        }
        if (!hasManifest) {
            throw invalid("Input APK does not contain AndroidManifest.xml.");
        }
        if (!hasDex) {
            throw invalid("Input APK does not contain classes.dex.");
        }
    }

    private ProtectorException invalid(String message) {
        return new ProtectorException("input-validation", ExitCodes.INVALID_APK, message);
    }
}
