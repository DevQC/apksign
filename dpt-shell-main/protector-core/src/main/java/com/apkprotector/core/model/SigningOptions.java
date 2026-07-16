package com.apkprotector.core.model;

import java.nio.file.Path;

public class SigningOptions {
    private Path keystore;
    private String alias;
    private char[] keystorePassword;
    private char[] keyPassword;
    private boolean v1 = true;
    private boolean v2 = true;
    private boolean v3 = true;
    private boolean v4;
    private Path lineage;
    private Integer minSdkVersion;

    public Path getKeystore() {
        return keystore;
    }

    public void setKeystore(Path keystore) {
        this.keystore = keystore;
    }

    public String getAlias() {
        return alias;
    }

    public void setAlias(String alias) {
        this.alias = alias;
    }

    public char[] getKeystorePassword() {
        return keystorePassword;
    }

    public void setKeystorePassword(char[] keystorePassword) {
        this.keystorePassword = keystorePassword;
    }

    public char[] getKeyPassword() {
        return keyPassword;
    }

    public void setKeyPassword(char[] keyPassword) {
        this.keyPassword = keyPassword;
    }

    public boolean isV1() {
        return v1;
    }

    public void setV1(boolean v1) {
        this.v1 = v1;
    }

    public boolean isV2() {
        return v2;
    }

    public void setV2(boolean v2) {
        this.v2 = v2;
    }

    public boolean isV3() {
        return v3;
    }

    public void setV3(boolean v3) {
        this.v3 = v3;
    }

    public boolean isV4() {
        return v4;
    }

    public void setV4(boolean v4) {
        this.v4 = v4;
    }

    public Path getLineage() {
        return lineage;
    }

    public void setLineage(Path lineage) {
        this.lineage = lineage;
    }

    public Integer getMinSdkVersion() {
        return minSdkVersion;
    }

    public void setMinSdkVersion(Integer minSdkVersion) {
        this.minSdkVersion = minSdkVersion;
    }
}
