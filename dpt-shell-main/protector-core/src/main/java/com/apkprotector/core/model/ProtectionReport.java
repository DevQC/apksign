package com.apkprotector.core.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class ProtectionReport {
    private boolean success;
    private boolean cancelled;
    private String failureStage;
    private String inputApk;
    private String outputApk;
    private String inputSha256;
    private String outputSha256;
    private long inputSize;
    private long outputSize;
    private String packageName;
    private String versionName;
    private String versionCode;
    private int dexCount;
    private List<String> abis = new ArrayList<>();
    private Map<String, Object> originalSigner;
    private Map<String, Object> newSigner;
    private boolean zipalignVerified;
    private boolean signatureVerified;
    private Instant startedAt;
    private Instant finishedAt;
    private long durationMs;
    private Integer dptExitCode;
    private List<String> warnings = new ArrayList<>();
    private List<String> errors = new ArrayList<>();

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public String getFailureStage() {
        return failureStage;
    }

    public void setFailureStage(String failureStage) {
        this.failureStage = failureStage;
    }

    public String getInputApk() {
        return inputApk;
    }

    public void setInputApk(String inputApk) {
        this.inputApk = inputApk;
    }

    public String getOutputApk() {
        return outputApk;
    }

    public void setOutputApk(String outputApk) {
        this.outputApk = outputApk;
    }

    public String getInputSha256() {
        return inputSha256;
    }

    public void setInputSha256(String inputSha256) {
        this.inputSha256 = inputSha256;
    }

    public String getOutputSha256() {
        return outputSha256;
    }

    public void setOutputSha256(String outputSha256) {
        this.outputSha256 = outputSha256;
    }

    public long getInputSize() {
        return inputSize;
    }

    public void setInputSize(long inputSize) {
        this.inputSize = inputSize;
    }

    public long getOutputSize() {
        return outputSize;
    }

    public void setOutputSize(long outputSize) {
        this.outputSize = outputSize;
    }

    public String getPackageName() {
        return packageName;
    }

    public void setPackageName(String packageName) {
        this.packageName = packageName;
    }

    public String getVersionName() {
        return versionName;
    }

    public void setVersionName(String versionName) {
        this.versionName = versionName;
    }

    public String getVersionCode() {
        return versionCode;
    }

    public void setVersionCode(String versionCode) {
        this.versionCode = versionCode;
    }

    public int getDexCount() {
        return dexCount;
    }

    public void setDexCount(int dexCount) {
        this.dexCount = dexCount;
    }

    public List<String> getAbis() {
        return abis;
    }

    public void setAbis(List<String> abis) {
        this.abis = abis;
    }

    public Map<String, Object> getOriginalSigner() {
        return originalSigner;
    }

    public void setOriginalSigner(Map<String, Object> originalSigner) {
        this.originalSigner = originalSigner;
    }

    public Map<String, Object> getNewSigner() {
        return newSigner;
    }

    public void setNewSigner(Map<String, Object> newSigner) {
        this.newSigner = newSigner;
    }

    public boolean isZipalignVerified() {
        return zipalignVerified;
    }

    public void setZipalignVerified(boolean zipalignVerified) {
        this.zipalignVerified = zipalignVerified;
    }

    public boolean isSignatureVerified() {
        return signatureVerified;
    }

    public void setSignatureVerified(boolean signatureVerified) {
        this.signatureVerified = signatureVerified;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public void setStartedAt(Instant startedAt) {
        this.startedAt = startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(Instant finishedAt) {
        this.finishedAt = finishedAt;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(long durationMs) {
        this.durationMs = durationMs;
    }

    public Integer getDptExitCode() {
        return dptExitCode;
    }

    public void setDptExitCode(Integer dptExitCode) {
        this.dptExitCode = dptExitCode;
    }

    public List<String> getWarnings() {
        return warnings;
    }

    public List<String> getErrors() {
        return errors;
    }
}
