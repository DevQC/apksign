package com.apkprotector.core.sdk;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AndroidSdkLocatorTest {
    @Test
    void selectsNewestBuildTools() throws Exception {
        Path sdk = Files.createTempDirectory("sdk");
        Path oldTools = Files.createDirectories(sdk.resolve("build-tools/30.0.3"));
        Path newTools = Files.createDirectories(sdk.resolve("build-tools/34.0.0"));
        createTool(oldTools, "aapt");
        createTool(oldTools, "apksigner");
        createTool(oldTools, "zipalign");
        createTool(newTools, "aapt");
        createTool(newTools, "apksigner");
        createTool(newTools, "zipalign");

        AndroidSdkTools tools = new AndroidSdkLocator().locate(sdk, null);
        assertEquals("34.0.0", tools.buildToolsVersion());
    }

    private void createTool(Path dir, String name) throws Exception {
        Path tool = dir.resolve(name);
        Files.writeString(tool, "#!/bin/sh\n");
        tool.toFile().setExecutable(true);
    }
}
