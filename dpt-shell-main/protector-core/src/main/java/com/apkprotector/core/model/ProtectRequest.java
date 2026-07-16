package com.apkprotector.core.model;

import java.nio.file.Path;
import java.time.Duration;

public class ProtectRequest {
    private Path inputApk;
    private Path outputDirectory;
    private Path dptJar;
    private Path androidSdk;
    private String buildToolsVersion;
    private SigningOptions signingOptions;
    private Duration dptTimeout = Duration.ofMinutes(15);
    private boolean force;
    private boolean dryRun;
    private boolean keepDiagnosticsOnSuccess;

    public Path getInputApk() {
        return inputApk;
    }

    public void setInputApk(Path inputApk) {
        this.inputApk = inputApk;
    }

    public Path getOutputDirectory() {
        return outputDirectory;
    }

    public void setOutputDirectory(Path outputDirectory) {
        this.outputDirectory = outputDirectory;
    }

    public Path getDptJar() {
        return dptJar;
    }

    public void setDptJar(Path dptJar) {
        this.dptJar = dptJar;
    }

    public Path getAndroidSdk() {
        return androidSdk;
    }

    public void setAndroidSdk(Path androidSdk) {
        this.androidSdk = androidSdk;
    }

    public String getBuildToolsVersion() {
        return buildToolsVersion;
    }

    public void setBuildToolsVersion(String buildToolsVersion) {
        this.buildToolsVersion = buildToolsVersion;
    }

    public SigningOptions getSigningOptions() {
        return signingOptions;
    }

    public void setSigningOptions(SigningOptions signingOptions) {
        this.signingOptions = signingOptions;
    }

    public Duration getDptTimeout() {
        return dptTimeout;
    }

    public void setDptTimeout(Duration dptTimeout) {
        this.dptTimeout = dptTimeout;
    }

    public boolean isForce() {
        return force;
    }

    public void setForce(boolean force) {
        this.force = force;
    }

    public boolean isDryRun() {
        return dryRun;
    }

    public void setDryRun(boolean dryRun) {
        this.dryRun = dryRun;
    }

    public boolean isKeepDiagnosticsOnSuccess() {
        return keepDiagnosticsOnSuccess;
    }

    public void setKeepDiagnosticsOnSuccess(boolean keepDiagnosticsOnSuccess) {
        this.keepDiagnosticsOnSuccess = keepDiagnosticsOnSuccess;
    }
}
