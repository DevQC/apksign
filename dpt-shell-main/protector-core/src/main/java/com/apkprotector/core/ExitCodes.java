package com.apkprotector.core;

public final class ExitCodes {
    public static final int OK = 0;
    public static final int GENERAL_ERROR = 1;
    public static final int ARGUMENT_ERROR = 2;
    public static final int INVALID_APK = 3;
    public static final int DPT_FAILED = 4;
    public static final int ZIPALIGN_FAILED = 5;
    public static final int SIGN_FAILED = 6;
    public static final int VERIFY_FAILED = 7;
    public static final int ENVIRONMENT_MISSING = 8;

    private ExitCodes() {
    }
}
