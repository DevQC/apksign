package com.apkprotector.core.util;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

public final class SecretMasker {
    private SecretMasker() {
    }

    public static String mask(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        return "******";
    }

    public static List<String> maskCommand(Collection<String> command) {
        return command.stream()
                .map(arg -> arg.startsWith("pass:") ? "pass:******" : arg)
                .collect(Collectors.toList());
    }
}
