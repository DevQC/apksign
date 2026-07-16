package com.apkprotector.cli;

import com.apkprotector.core.ExitCodes;
import com.apkprotector.core.ProtectorException;
import com.apkprotector.core.ProtectorServices;
import com.apkprotector.core.apk.ApkInspector;
import com.apkprotector.core.io.ApkValidator;
import com.apkprotector.core.model.ApkInfo;
import com.apkprotector.core.model.ProtectRequest;
import com.apkprotector.core.model.ProtectionReport;
import com.apkprotector.core.model.SigningOptions;
import com.apkprotector.core.pipeline.ProtectionPipeline;
import com.apkprotector.core.process.ProcessResult;
import com.apkprotector.core.process.ProcessRunner;
import com.apkprotector.core.report.ReportWriter;
import com.apkprotector.core.sdk.AndroidSdkLocator;
import com.apkprotector.core.sdk.AndroidSdkTools;
import com.apkprotector.core.tools.ApkSignerService;
import com.apkprotector.core.tools.ZipalignService;
import com.apkprotector.core.util.FileNamePolicy;
import com.apkprotector.core.util.Sha256;
import com.apkprotector.dpt.DptAdapter;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

import java.io.Console;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.Callable;

@Command(
        name = "apk-protector",
        mixinStandardHelpOptions = true,
        version = "apk-protector 1.0.0",
        subcommands = {
                ApkProtectorCli.Doctor.class,
                ApkProtectorCli.Inspect.class,
                ApkProtectorCli.Protect.class,
                ApkProtectorCli.Align.class,
                ApkProtectorCli.Sign.class,
                ApkProtectorCli.Verify.class
        }
)
public class ApkProtectorCli implements Callable<Integer> {
    public static void main(String[] args) {
        int exitCode = new CommandLine(new ApkProtectorCli()).execute(args);
        System.exit(exitCode);
    }

    @Override
    public Integer call() {
        new CommandLine(this).usage(System.out);
        return ExitCodes.ARGUMENT_ERROR;
    }

    static class CommonSdk {
        @Option(names = "--android-sdk", description = "Android SDK path.")
        Path androidSdk;
        @Option(names = "--build-tools", description = "Android Build Tools version.")
        String buildToolsVersion;

        AndroidSdkTools tools() throws ProtectorException {
            return new AndroidSdkLocator().locate(androidSdk, buildToolsVersion);
        }
    }

    @Command(name = "doctor", description = "Check Java, Android SDK, Build Tools, and DPT Shell.", mixinStandardHelpOptions = true)
    static class Doctor extends CommonSdk implements Callable<Integer> {
        @Option(names = "--dpt-jar", description = "DPT Shell executable jar.")
        Path dptJar;

        @Override
        public Integer call() {
            System.out.println("Java: " + System.getProperty("java.version") + " (" + System.getProperty("java.home") + ")");
            try {
                AndroidSdkTools tools = tools();
                System.out.println("Android SDK: " + tools.sdkRoot());
                System.out.println("Build Tools: " + tools.buildToolsVersion());
                System.out.println("aapt: " + tools.aapt());
                System.out.println("zipalign: " + tools.zipalign());
                System.out.println("apksigner: " + tools.apksigner());
            } catch (ProtectorException e) {
                System.err.println(e.getMessage());
                return e.exitCode();
            }
            if (dptJar != null) {
                System.out.println("DPT jar: " + dptJar.toAbsolutePath().normalize() + " exists=" + dptJar.toFile().isFile());
            }
            return ExitCodes.OK;
        }
    }

    @Command(name = "inspect", description = "Inspect APK metadata.", mixinStandardHelpOptions = true)
    static class Inspect extends CommonSdk implements Callable<Integer> {
        @Option(names = {"--input", "-i"}, required = true, description = "Input APK.")
        Path input;
        @Option(names = "--json", description = "Print JSON output.")
        boolean json;

        @Override
        public Integer call() {
            try {
                new ApkValidator(2L * 1024 * 1024 * 1024).validateInput(input);
                AndroidSdkTools tools = null;
                try {
                    tools = tools();
                } catch (ProtectorException e) {
                    System.err.println("SDK tools unavailable, using ZIP-only inspection: " + e.getMessage());
                }
                ApkInfo info = new ApkInspector(new ProcessRunner()).inspect(input, tools);
                if (json) {
                    ProtectionReport report = new ProtectionReport();
                    report.setInputApk(input.toString());
                    report.setInputSha256(Sha256.of(input));
                    report.setPackageName(info.getPackageName());
                    report.setVersionName(info.getVersionName());
                    report.setVersionCode(info.getVersionCode());
                    report.setDexCount(info.getDexCount());
                    report.setAbis(info.getAbis());
                    System.out.println(new ReportWriter().toJson(report));
                } else {
                    System.out.println("APK: " + input.toAbsolutePath().normalize());
                    System.out.println("Package: " + nullToDash(info.getPackageName()));
                    System.out.println("Version: " + nullToDash(info.getVersionName()) + " (" + nullToDash(info.getVersionCode()) + ")");
                    System.out.println("SDK: min=" + nullToDash(info.getMinSdkVersion()) + ", target=" + nullToDash(info.getTargetSdkVersion()));
                    System.out.println("Application: " + nullToDash(info.getApplicationClass()));
                    System.out.println("DEX count: " + info.getDexCount());
                    System.out.println("ABIs: " + info.getAbis());
                    System.out.println("Signed: " + info.isSigned());
                    System.out.println("Zipaligned: " + info.isZipaligned());
                    System.out.println("SHA-256: " + Sha256.of(input));
                }
                return ExitCodes.OK;
            } catch (ProtectorException e) {
                System.err.println(e.getMessage());
                return e.exitCode();
            } catch (Exception e) {
                System.err.println(e.getMessage());
                return ExitCodes.GENERAL_ERROR;
            }
        }
    }

    @Command(name = "protect", description = "Run full DPT, zipalign, sign, and verify pipeline.", mixinStandardHelpOptions = true)
    static class Protect extends CommonSdk implements Callable<Integer> {
        @Option(names = "--input", required = true)
        Path input;
        @Option(names = "--output", required = true)
        Path output;
        @Option(names = "--dpt-jar", required = true)
        Path dptJar;
        @Option(names = "--ks", required = true)
        Path keystore;
        @Option(names = "--ks-alias", required = true)
        String alias;
        @Option(names = "--ks-pass", interactive = true, arity = "0..1", description = "Keystore password. Prefer interactive prompt.")
        char[] ksPass;
        @Option(names = "--key-pass", interactive = true, arity = "0..1", description = "Key password. Defaults to keystore password.")
        char[] keyPass;
        @Option(names = "--ks-pass-env", description = "Environment variable that contains the keystore password.")
        String ksPassEnv;
        @Option(names = "--key-pass-env", description = "Environment variable that contains the key password.")
        String keyPassEnv;
        @Option(names = "--v1", arity = "0..1", fallbackValue = "true", defaultValue = "true")
        boolean v1;
        @Option(names = "--v2", arity = "0..1", fallbackValue = "true", defaultValue = "true")
        boolean v2;
        @Option(names = "--v3", arity = "0..1", fallbackValue = "true", defaultValue = "true")
        boolean v3;
        @Option(names = "--v4", arity = "0..1", fallbackValue = "true", defaultValue = "false")
        boolean v4;
        @Option(names = "--force")
        boolean force;
        @Option(names = "--dry-run")
        boolean dryRun;
        @Option(names = "--json")
        boolean json;
        @Option(names = "--quiet")
        boolean quiet;

        @Override
        public Integer call() {
            try {
                SigningOptions signing = signingOptions(keystore, alias, resolvePassword(ksPass, ksPassEnv, "Enter keystore password: "),
                        resolveKeyPassword(keyPass, keyPassEnv, ksPass, ksPassEnv), v1, v2, v3, v4);
                ProtectRequest request = new ProtectRequest();
                request.setInputApk(input);
                request.setOutputDirectory(output);
                request.setDptJar(dptJar);
                request.setAndroidSdk(androidSdk);
                request.setBuildToolsVersion(buildToolsVersion);
                request.setSigningOptions(signing);
                request.setForce(force);
                request.setDryRun(dryRun);
                request.setDptTimeout(Duration.ofMinutes(15));
                ProtectionPipeline pipeline = ProtectorServices.pipeline(new DptAdapter(new ProcessRunner()));
                ProtectionReport report = pipeline.protect(request, quiet ? null : (stage, message) -> System.out.println("[" + stage + "] " + message));
                if (json) {
                    System.out.println(new ReportWriter().toJson(report));
                } else {
                    System.out.println("Output APK: " + report.getOutputApk());
                    System.out.println("Report: " + output.resolve(FileNamePolicy.reportName(input)));
                }
                return ExitCodes.OK;
            } catch (ProtectorException e) {
                System.err.println(e.getMessage());
                return e.exitCode();
            } catch (Exception e) {
                System.err.println(e.getMessage());
                return ExitCodes.GENERAL_ERROR;
            }
        }
    }

    @Command(name = "align", description = "Run zipalign only.", mixinStandardHelpOptions = true)
    static class Align extends CommonSdk implements Callable<Integer> {
        @Option(names = "--input", required = true)
        Path input;
        @Option(names = "--output", required = true)
        Path output;

        @Override
        public Integer call() {
            try {
                new ZipalignService(new ProcessRunner()).align(tools(), input, output);
                System.out.println("Aligned: " + output);
                return ExitCodes.OK;
            } catch (ProtectorException e) {
                System.err.println(e.getMessage());
                return e.exitCode();
            }
        }
    }

    @Command(name = "sign", description = "Run apksigner only.", mixinStandardHelpOptions = true)
    static class Sign extends CommonSdk implements Callable<Integer> {
        @Option(names = "--input", required = true)
        Path input;
        @Option(names = "--output", required = true)
        Path output;
        @Option(names = "--ks", required = true)
        Path keystore;
        @Option(names = "--ks-alias", required = true)
        String alias;
        @Option(names = "--ks-pass", interactive = true, arity = "0..1")
        char[] ksPass;
        @Option(names = "--key-pass", interactive = true, arity = "0..1")
        char[] keyPass;
        @Option(names = "--ks-pass-env")
        String ksPassEnv;
        @Option(names = "--key-pass-env")
        String keyPassEnv;

        @Override
        public Integer call() {
            try {
                new ApkSignerService(new ProcessRunner()).sign(tools(), input, output,
                        signingOptions(keystore, alias, resolvePassword(ksPass, ksPassEnv, "Enter keystore password: "),
                                resolveKeyPassword(keyPass, keyPassEnv, ksPass, ksPassEnv), true, true, true, false));
                System.out.println("Signed: " + output);
                return ExitCodes.OK;
            } catch (ProtectorException e) {
                System.err.println(e.getMessage());
                return e.exitCode();
            }
        }
    }

    @Command(name = "verify", description = "Verify APK signature.", mixinStandardHelpOptions = true)
    static class Verify extends CommonSdk implements Callable<Integer> {
        @Option(names = "--input", required = true)
        Path input;

        @Override
        public Integer call() {
            try {
                ProcessResult result = new ApkSignerService(new ProcessRunner()).verify(tools(), input);
                System.out.println(result.stdout());
                return ExitCodes.OK;
            } catch (ProtectorException e) {
                System.err.println(e.getMessage());
                return e.exitCode();
            }
        }
    }

    static SigningOptions signingOptions(Path keystore, String alias, char[] ksPass, char[] keyPass, boolean v1, boolean v2, boolean v3, boolean v4) {
        SigningOptions signing = new SigningOptions();
        signing.setKeystore(keystore);
        signing.setAlias(alias);
        signing.setKeystorePassword(ksPass);
        signing.setKeyPassword(keyPass == null ? signing.getKeystorePassword() : keyPass);
        signing.setV1(v1);
        signing.setV2(v2);
        signing.setV3(v3);
        signing.setV4(v4);
        return signing;
    }

    private static char[] resolveKeyPassword(char[] explicitPassword, String envName, char[] ksPass, String ksPassEnv) {
        if (explicitPassword != null) {
            return explicitPassword;
        }
        if (envName != null && !envName.isBlank()) {
            return resolvePassword(null, envName, "Enter key password: ");
        }
        if (ksPass != null) {
            return ksPass;
        }
        if (ksPassEnv != null && !ksPassEnv.isBlank()) {
            return resolvePassword(null, ksPassEnv, "Enter keystore password: ");
        }
        return null;
    }

    private static char[] resolvePassword(char[] explicitPassword, String envName, String prompt) {
        if (explicitPassword != null) {
            return explicitPassword;
        }
        if (envName != null && !envName.isBlank()) {
            String value = System.getenv(envName);
            if (value == null) {
                throw new CommandLine.ParameterException(new CommandLine(new ApkProtectorCli()), "Environment variable is not set: " + envName);
            }
            return value.toCharArray();
        }
        return promptPassword(prompt);
    }

    private static char[] promptPassword(String prompt) {
        Console console = System.console();
        if (console == null) {
            throw new CommandLine.ParameterException(new CommandLine(new ApkProtectorCli()), "Password is required when no console is available.");
        }
        return console.readPassword(prompt);
    }

    private static String nullToDash(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
