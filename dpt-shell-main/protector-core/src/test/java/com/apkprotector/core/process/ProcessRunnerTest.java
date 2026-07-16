package com.apkprotector.core.process;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ProcessRunnerTest {
    @Test
    void handlesTimeout() throws Exception {
        ProcessResult result = new ProcessRunner().run(
                List.of("sh", "-c", "sleep 2"),
                null,
                Duration.ofMillis(100),
                null
        );
        assertTrue(result.timedOut());
    }
}
