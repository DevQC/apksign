package com.apkprotector.core;

public class ProtectorException extends Exception {
    private final int exitCode;
    private final String stage;

    public ProtectorException(String stage, int exitCode, String message) {
        super(message);
        this.stage = stage;
        this.exitCode = exitCode;
    }

    public ProtectorException(String stage, int exitCode, String message, Throwable cause) {
        super(message, cause);
        this.stage = stage;
        this.exitCode = exitCode;
    }

    public int exitCode() {
        return exitCode;
    }

    public String stage() {
        return stage;
    }
}
