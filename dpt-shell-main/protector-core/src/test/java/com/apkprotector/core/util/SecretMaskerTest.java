package com.apkprotector.core.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SecretMaskerTest {
    @Test
    void masksPassArguments() {
        assertEquals(List.of("apksigner", "pass:******"), SecretMasker.maskCommand(List.of("apksigner", "pass:secret")));
    }
}
