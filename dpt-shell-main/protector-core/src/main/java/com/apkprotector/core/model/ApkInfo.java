package com.apkprotector.core.model;

import java.util.ArrayList;
import java.util.List;

public class ApkInfo {
    private String packageName;
    private String versionName;
    private String versionCode;
    private String minSdkVersion;
    private String targetSdkVersion;
    private String applicationClass;
    private int dexCount;
    private List<String> abis = new ArrayList<>();
    private boolean signed;
    private boolean zipaligned;
    private String signerSha256Digest;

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

    public String getMinSdkVersion() {
        return minSdkVersion;
    }

    public void setMinSdkVersion(String minSdkVersion) {
        this.minSdkVersion = minSdkVersion;
    }

    public String getTargetSdkVersion() {
        return targetSdkVersion;
    }

    public void setTargetSdkVersion(String targetSdkVersion) {
        this.targetSdkVersion = targetSdkVersion;
    }

    public String getApplicationClass() {
        return applicationClass;
    }

    public void setApplicationClass(String applicationClass) {
        this.applicationClass = applicationClass;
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

    public boolean isSigned() {
        return signed;
    }

    public void setSigned(boolean signed) {
        this.signed = signed;
    }

    public boolean isZipaligned() {
        return zipaligned;
    }

    public void setZipaligned(boolean zipaligned) {
        this.zipaligned = zipaligned;
    }

    public String getSignerSha256Digest() {
        return signerSha256Digest;
    }

    public void setSignerSha256Digest(String signerSha256Digest) {
        this.signerSha256Digest = signerSha256Digest;
    }
}
