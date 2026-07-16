package com.apkprotector.core;

import com.apkprotector.core.apk.ApkInspector;
import com.apkprotector.core.dpt.DptShellService;
import com.apkprotector.core.io.ApkValidator;
import com.apkprotector.core.pipeline.ProtectionPipeline;
import com.apkprotector.core.process.ProcessRunner;
import com.apkprotector.core.report.ReportWriter;
import com.apkprotector.core.sdk.AndroidSdkLocator;
import com.apkprotector.core.tools.ApkSignerService;
import com.apkprotector.core.tools.ZipalignService;

public final class ProtectorServices {
    private ProtectorServices() {
    }

    public static ProtectionPipeline pipeline(DptShellService dptShellService) {
        ProcessRunner runner = new ProcessRunner();
        return new ProtectionPipeline(
                new ApkValidator(2L * 1024 * 1024 * 1024),
                new AndroidSdkLocator(),
                new ApkInspector(runner),
                dptShellService,
                new ZipalignService(runner),
                new ApkSignerService(runner),
                new ReportWriter()
        );
    }

    public static ApkInspector inspector() {
        return new ApkInspector(new ProcessRunner());
    }

    public static AndroidSdkLocator sdkLocator() {
        return new AndroidSdkLocator();
    }

    public static ReportWriter reportWriter() {
        return new ReportWriter();
    }
}
