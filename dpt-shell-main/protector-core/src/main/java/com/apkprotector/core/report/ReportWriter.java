package com.apkprotector.core.report;

import com.apkprotector.core.model.ProtectionReport;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class ReportWriter {
    private final ObjectMapper mapper;

    public ReportWriter() {
        mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .enable(SerializationFeature.INDENT_OUTPUT)
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public void write(Path path, ProtectionReport report) throws IOException {
        Files.createDirectories(path.getParent());
        mapper.writeValue(path.toFile(), report);
    }

    public String toJson(ProtectionReport report) throws IOException {
        return mapper.writeValueAsString(report);
    }
}
