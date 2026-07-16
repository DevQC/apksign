package com.apkprotector.core.apk;

import com.apkprotector.core.model.ApkInfo;
import com.apkprotector.core.process.ProcessResult;
import com.apkprotector.core.process.ProcessRunner;
import com.apkprotector.core.sdk.AndroidSdkTools;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class ApkInspector {
    private static final Pattern BADGING_ATTR = Pattern.compile("([a-zA-Z0-9_-]+)='([^']*)'");

    private final ProcessRunner processRunner;

    public ApkInspector(ProcessRunner processRunner) {
        this.processRunner = processRunner;
    }

    public ApkInfo inspect(Path apk, AndroidSdkTools tools) throws IOException, InterruptedException {
        ApkInfo info = inspectZip(apk);
        if (tools != null) {
            inspectWithAapt(apk, tools, info);
            inspectWithApksigner(apk, tools, info);
            inspectZipalign(apk, tools, info);
        }
        return info;
    }

    private ApkInfo inspectZip(Path apk) throws IOException {
        ApkInfo info = new ApkInfo();
        int dexCount = 0;
        Set<String> abis = new LinkedHashSet<>();
        boolean signed = false;
        try (ZipFile zip = new ZipFile(apk.toFile())) {
            List<? extends ZipEntry> entries = zip.stream()
                    .sorted(Comparator.comparing(ZipEntry::getName))
                    .toList();
            for (ZipEntry entry : entries) {
                String name = entry.getName();
                if (name.matches("classes(\\d*)\\.dex")) {
                    dexCount++;
                }
                if (name.startsWith("lib/")) {
                    String[] parts = name.split("/");
                    if (parts.length >= 3) {
                        abis.add(parts[1]);
                    }
                }
                if (name.startsWith("META-INF/") && (name.endsWith(".RSA") || name.endsWith(".DSA") || name.endsWith(".EC"))) {
                    signed = true;
                }
            }
        }
        info.setDexCount(dexCount);
        info.setAbis(new ArrayList<>(abis));
        info.setSigned(signed);
        return info;
    }

    private void inspectWithAapt(Path apk, AndroidSdkTools tools, ApkInfo info) throws IOException, InterruptedException {
        ProcessResult result = processRunner.run(
                List.of(tools.aapt().toString(), "dump", "badging", apk.toString()),
                null,
                Duration.ofSeconds(30),
                null
        );
        if (result.exitCode() != 0) {
            return;
        }
        for (String line : result.stdout().split("\\R")) {
            if (line.startsWith("package:")) {
                setAttr(line, "name").ifPresent(info::setPackageName);
                setAttr(line, "versionName").ifPresent(info::setVersionName);
                setAttr(line, "versionCode").ifPresent(info::setVersionCode);
            } else if (line.startsWith("sdkVersion:")) {
                betweenQuotes(line).ifPresent(info::setMinSdkVersion);
            } else if (line.startsWith("targetSdkVersion:")) {
                betweenQuotes(line).ifPresent(info::setTargetSdkVersion);
            } else if (line.startsWith("application:")) {
                setAttr(line, "label").ifPresent(ignored -> {
                });
            } else if (line.startsWith("application-class:")) {
                betweenQuotes(line).ifPresent(info::setApplicationClass);
            }
        }
    }

    private void inspectWithApksigner(Path apk, AndroidSdkTools tools, ApkInfo info) throws IOException, InterruptedException {
        ProcessResult result = processRunner.run(
                List.of(tools.apksigner().toString(), "verify", "--verbose", "--print-certs", apk.toString()),
                null,
                Duration.ofSeconds(45),
                null
        );
        String output = result.mergedOutput();
        if (output.contains("Verified using")) {
            info.setSigned(result.exitCode() == 0);
        }
        Matcher matcher = Pattern.compile("Signer #\\d+ certificate SHA-256 digest: ([A-Fa-f0-9:]+)").matcher(output);
        if (matcher.find()) {
            info.setSignerSha256Digest(matcher.group(1));
        }
    }

    private void inspectZipalign(Path apk, AndroidSdkTools tools, ApkInfo info) throws IOException, InterruptedException {
        ProcessResult result = processRunner.run(
                List.of(tools.zipalign().toString(), "-c", "-v", "4", apk.toString()),
                null,
                Duration.ofSeconds(30),
                null
        );
        info.setZipaligned(result.exitCode() == 0);
    }

    private Optional<String> setAttr(String line, String attr) {
        Matcher matcher = BADGING_ATTR.matcher(line);
        while (matcher.find()) {
            if (attr.equals(matcher.group(1))) {
                return Optional.of(matcher.group(2));
            }
        }
        return Optional.empty();
    }

    private Optional<String> betweenQuotes(String line) {
        int start = line.indexOf('\'');
        int end = line.lastIndexOf('\'');
        if (start >= 0 && end > start) {
            return Optional.of(line.substring(start + 1, end));
        }
        return Optional.empty();
    }
}
