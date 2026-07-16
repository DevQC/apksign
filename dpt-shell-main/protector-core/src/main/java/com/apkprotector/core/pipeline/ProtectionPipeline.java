package com.apkprotector.core.pipeline;

import com.apkprotector.core.ExitCodes;
import com.apkprotector.core.ProtectorException;
import com.apkprotector.core.apk.ApkInspector;
import com.apkprotector.core.dpt.DptResult;
import com.apkprotector.core.dpt.DptShellService;
import com.apkprotector.core.io.ApkValidator;
import com.apkprotector.core.model.ApkInfo;
import com.apkprotector.core.model.ProtectRequest;
import com.apkprotector.core.model.ProtectionReport;
import com.apkprotector.core.process.ProcessResult;
import com.apkprotector.core.report.ReportWriter;
import com.apkprotector.core.sdk.AndroidSdkLocator;
import com.apkprotector.core.sdk.AndroidSdkTools;
import com.apkprotector.core.tools.ApkSignerService;
import com.apkprotector.core.tools.ZipalignService;
import com.apkprotector.core.util.FileNamePolicy;
import com.apkprotector.core.util.Sha256;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.Map;

public class ProtectionPipeline {
    private final ApkValidator validator;
    private final AndroidSdkLocator sdkLocator;
    private final ApkInspector inspector;
    private final DptShellService dptAdapter;
    private final ZipalignService zipalignService;
    private final ApkSignerService signerService;
    private final ReportWriter reportWriter;

    public ProtectionPipeline(
            ApkValidator validator,
            AndroidSdkLocator sdkLocator,
            ApkInspector inspector,
            DptShellService dptAdapter,
            ZipalignService zipalignService,
            ApkSignerService signerService,
            ReportWriter reportWriter
    ) {
        this.validator = validator;
        this.sdkLocator = sdkLocator;
        this.inspector = inspector;
        this.dptAdapter = dptAdapter;
        this.zipalignService = zipalignService;
        this.signerService = signerService;
        this.reportWriter = reportWriter;
    }

    public ProtectionReport protect(ProtectRequest request, StageListener listener) throws ProtectorException {
        Instant started = Instant.now();
        ProtectionReport report = new ProtectionReport();
        report.setStartedAt(started);
        Path input = request.getInputApk().toAbsolutePath().normalize();
        Path outputDir = request.getOutputDirectory().toAbsolutePath().normalize();
        Path reportPath = outputDir.resolve(FileNamePolicy.reportName(input));

        try {
            stage(listener, "input-validation", "Validating input APK");
            validator.validateInput(input);
            validator.validateOutput(input, outputDir, FileNamePolicy.protectedApkName(input), request.isForce());
            report.setInputApk(input.toString());
            report.setInputSize(Files.size(input));
            report.setInputSha256(Sha256.of(input));

            stage(listener, "environment", "Locating Android SDK tools");
            AndroidSdkTools tools = sdkLocator.locate(request.getAndroidSdk(), request.getBuildToolsVersion());

            stage(listener, "inspect", "Reading APK metadata");
            ApkInfo inputInfo = inspector.inspect(input, tools);
            fillInfo(report, inputInfo);
            report.setOriginalSigner(Map.of(
                    "signed", inputInfo.isSigned(),
                    "sha256", inputInfo.getSignerSha256Digest() == null ? "" : inputInfo.getSignerSha256Digest()
            ));

            if (request.isDryRun()) {
                report.getWarnings().add("dry-run: no files were modified");
                report.setSuccess(true);
                finish(report, started);
                reportWriter.write(reportPath, report);
                return report;
            }

            Path workDir = Files.createTempDirectory("apk-protector-");
            Path dptDir = workDir.resolve("dpt-output");
            Path aligned = workDir.resolve("protected-aligned.apk");
            Path signed = workDir.resolve("protected-signed.apk");
            try {
                stage(listener, "dpt", "Running DPT Shell in external-signing mode");
                DptResult dpt = dptAdapter.protect(request.getDptJar(), input, dptDir, safeTimeout(request.getDptTimeout()));
                report.setDptExitCode(dpt.processResult().exitCode());

                stage(listener, "zipalign", "Aligning protected APK");
                zipalignService.align(tools, dpt.protectedApk(), aligned);
                report.setZipalignVerified(true);

                stage(listener, "sign", "Signing APK with apksigner");
                signerService.sign(tools, aligned, signed, request.getSigningOptions());

                stage(listener, "verify", "Verifying final signature");
                ProcessResult verifyResult = signerService.verify(tools, signed);
                report.setSignatureVerified(true);

                Path finalApk = outputDir.resolve(FileNamePolicy.protectedApkName(input));
                stage(listener, "finalize", "Moving final APK and writing report");
                Files.move(signed, finalApk, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                report.setOutputApk(finalApk.toString());
                report.setOutputSize(Files.size(finalApk));
                report.setOutputSha256(Sha256.of(finalApk));
                report.setNewSigner(Map.of("verifiedOutput", verifyResult.stdout()));
                report.setSuccess(true);
                finish(report, started);
                reportWriter.write(reportPath, report);
            } finally {
                if (report.isSuccess() && !request.isKeepDiagnosticsOnSuccess()) {
                    deleteQuietly(workDir);
                } else if (!report.isSuccess()) {
                    report.getWarnings().add("diagnostics retained at " + workDir);
                }
            }
            return report;
        } catch (ProtectorException e) {
            report.setFailureStage(e.stage());
            report.getErrors().add(e.getMessage());
            finish(report, started);
            try {
                Files.createDirectories(outputDir);
                reportWriter.write(reportPath, report);
            } catch (IOException ignored) {
            }
            throw e;
        } catch (IOException | InterruptedException e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            report.setFailureStage("pipeline");
            report.getErrors().add(e.getMessage());
            finish(report, started);
            try {
                Files.createDirectories(outputDir);
                reportWriter.write(reportPath, report);
            } catch (IOException ignored) {
            }
            throw new ProtectorException("pipeline", ExitCodes.GENERAL_ERROR, e.getMessage(), e);
        }
    }

    private void fillInfo(ProtectionReport report, ApkInfo info) {
        report.setPackageName(info.getPackageName());
        report.setVersionName(info.getVersionName());
        report.setVersionCode(info.getVersionCode());
        report.setDexCount(info.getDexCount());
        report.setAbis(info.getAbis());
    }

    private Duration safeTimeout(Duration timeout) {
        return timeout == null ? Duration.ofMinutes(15) : timeout;
    }

    private void finish(ProtectionReport report, Instant started) {
        Instant finished = Instant.now();
        report.setFinishedAt(finished);
        report.setDurationMs(Duration.between(started, finished).toMillis());
    }

    private void stage(StageListener listener, String stage, String message) {
        if (listener != null) {
            listener.onStage(stage, message);
        }
    }

    private void deleteQuietly(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try {
            Files.walk(dir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ignored) {
                        }
                    });
        } catch (IOException ignored) {
        }
    }
}
