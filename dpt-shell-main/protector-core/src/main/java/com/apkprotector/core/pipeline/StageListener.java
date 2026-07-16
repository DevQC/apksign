package com.apkprotector.core.pipeline;

@FunctionalInterface
public interface StageListener {
    void onStage(String stage, String message);
}
