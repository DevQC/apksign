package com.apkprotector.core.tools;

import com.apkprotector.core.ExitCodes;
import com.apkprotector.core.ProtectorException;
import com.apkprotector.core.model.SigningOptions;
import com.apkprotector.core.process.ProcessResult;
import com.apkprotector.core.process.ProcessRunner;
import com.apkprotector.core.sdk.AndroidSdkTools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ApkSignerService {
    private final ProcessRunner runner;

    public ApkSignerService(ProcessRunner runner) {
        this.runner = runner;
    }

    public ProcessResult sign(AndroidSdkTools tools, Path input, Path output, SigningOptions options) throws ProtectorException {
        validate(options);
        List<String> command = new ArrayList<>();
        command.add(tools.apksigner().toString());
        command.add("sign");
        command.add("--ks");
        command.add(options.getKeystore().toString());
        command.add("--ks-key-alias");
        command.add(options.getAlias());
        command.add("--ks-pass");
        command.add("env:APK_PROTECTOR_KS_PASS");
        command.add("--key-pass");
        command.add("env:APK_PROTECTOR_KEY_PASS");
        command.add("--out");
        command.add(output.toString());
        command.add("--v1-signing-enabled");
        command.add(Boolean.toString(options.isV1()));
        command.add("--v2-signing-enabled");
        command.add(Boolean.toString(options.isV2()));
        command.add("--v3-signing-enabled");
        command.add(Boolean.toString(options.isV3()));
        command.add("--v4-signing-enabled");
        command.add(Boolean.toString(options.isV4()));
        if (options.getLineage() != null) {
            command.add("--lineage");
            command.add(options.getLineage().toString());
        }
        if (options.getMinSdkVersion() != null) {
            command.add("--min-sdk-version");
            command.add(Integer.toString(options.getMinSdkVersion()));
        }
        command.add(input.toString());

        Map<String, String> env = new HashMap<>();
        env.put("APK_PROTECTOR_KS_PASS", new String(options.getKeystorePassword()));
        env.put("APK_PROTECTOR_KEY_PASS", new String(options.getKeyPassword() == null ? options.getKeystorePassword() : options.getKeyPassword()));

        try {
            ProcessResult result = runner.run(command, null, Duration.ofMinutes(3), env);
            if (result.exitCode() != 0) {
                throw new ProtectorException("sign", ExitCodes.SIGN_FAILED, result.mergedOutput());
            }
            return result;
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProtectorException("sign", ExitCodes.SIGN_FAILED, e.getMessage(), e);
        }
    }

    public ProcessResult verify(AndroidSdkTools tools, Path apk) throws ProtectorException {
        try {
            ProcessResult result = runner.run(
                    List.of(tools.apksigner().toString(), "verify", "--verbose", "--print-certs", apk.toString()),
                    null,
                    Duration.ofMinutes(2),
                    null
            );
            if (result.exitCode() != 0) {
                throw new ProtectorException("verify", ExitCodes.VERIFY_FAILED, result.mergedOutput());
            }
            return result;
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProtectorException("verify", ExitCodes.VERIFY_FAILED, e.getMessage(), e);
        }
    }

    private void validate(SigningOptions options) throws ProtectorException {
        if (options == null) {
            throw new ProtectorException("sign", ExitCodes.ARGUMENT_ERROR, "Signing options are required.");
        }
        if (options.getKeystore() == null || !Files.isRegularFile(options.getKeystore())) {
            throw new ProtectorException("sign", ExitCodes.ARGUMENT_ERROR, "Keystore file not found.");
        }
        if (options.getAlias() == null || options.getAlias().isBlank()) {
            throw new ProtectorException("sign", ExitCodes.ARGUMENT_ERROR, "Keystore alias is required.");
        }
        if (options.getKeystorePassword() == null || options.getKeystorePassword().length == 0) {
            throw new ProtectorException("sign", ExitCodes.ARGUMENT_ERROR, "Keystore password is required.");
        }
    }
}
