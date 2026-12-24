package com.project.delivery.core.logging;

import ch.qos.logback.classic.LoggerContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.context.ConfigurableApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StructuredFileLoggingTest {

    private static final Logger LOGGER = LoggerFactory.getLogger(StructuredFileLoggingTest.class);
    private static final List<String> LOGGING_SYSTEM_PROPERTIES = List.of("LOG_PATH", "LOG_FILE");

    private final JsonMapper jsonMapper = JsonMapper.builder().build();
    private final Map<String, String> previousSystemProperties = new HashMap<>();

    @TempDir
    Path logDirectory;

    private ConfigurableApplicationContext context;

    @BeforeEach
    void startLogging() {
        LOGGING_SYSTEM_PROPERTIES.forEach(
                name -> previousSystemProperties.put(name, System.getProperty(name))
        );
        LoggingSystem.get(getClass().getClassLoader()).cleanUp();

        context = new SpringApplicationBuilder(EmptyApplication.class)
                .web(WebApplicationType.NONE)
                .run(
                        "--LOG_PATH=" + logDirectory.toString().replace('\\', '/'),
                        "--APP_ENV=junit"
                );
    }

    @AfterEach
    void stopLogging() {
        CorrelationId.clear();

        if (context != null) {
            context.close();
        }

        ((LoggerContext) LoggerFactory.getILoggerFactory()).reset();
        previousSystemProperties.forEach(this::restoreSystemProperty);
    }

    @Test
    void applicationLog_writesEcsJsonWithCorrelationIdAndStackTrace() throws IOException {
        CorrelationId.set("request-123");
        LOGGER.error("Cannot assign orderId={}", 42, new IllegalStateException("assignment failed"));

        JsonNode entry = findByMessage(readApplicationLog(), "Cannot assign orderId=42");

        assertEquals("request-123", text(entry, "correlationId"));
        assertEquals("ERROR", text(entry, "log", "level"));
        assertEquals(StructuredFileLoggingTest.class.getName(), text(entry, "log", "logger"));
        assertEquals("DeliveryManagement", text(entry, "service", "name"));
        assertEquals("junit", text(entry, "service", "environment"));
        assertEquals(IllegalStateException.class.getName(), text(entry, "error", "type"));
        assertTrue(text(entry, "error", "stack_trace").contains("assignment failed"));
        assertTrue(text(entry, "error", "stack_trace").contains("StructuredFileLoggingTest"));
        assertTrue(entry.hasNonNull("@timestamp"));
    }

    @Test
    void applicationLog_omitsCorrelationIdWhenNoneIsSet() throws IOException {
        LOGGER.info("Message without correlation");

        JsonNode entry = findByMessage(readApplicationLog(), "Message without correlation");

        assertFalse(entry.has("correlationId"));
    }

    @Test
    void applicationLog_masksEmailAndDuplicateValueInMessageAndStackTrace() throws IOException {
        LOGGER.error(
                "Cannot send mail to customer@example.com",
                new IllegalStateException("Duplicate entry '59A-12345' for key 'uk_license_plate'")
        );

        String content = String.join("\n", readApplicationLog());

        assertFalse(content.contains("customer@example.com"));
        assertFalse(content.contains("59A-12345"));
        assertTrue(content.contains("c***@example.com"));
        assertTrue(content.contains("Duplicate entry '***' for key"));
    }

    @Test
    void errorLog_containsOnlyErrorEntries() throws IOException {
        LOGGER.warn("Only a warning");
        LOGGER.error("A real error");

        List<String> lines = Files.readAllLines(logDirectory.resolve("error.log"), StandardCharsets.UTF_8);

        assertEquals(StructuredFileLoggingTest.class.getName(), text(findByMessage(lines, "A real error"), "log", "logger"));
        assertTrue(lines.stream().noneMatch(line -> line.contains("Only a warning")));
    }

    private List<String> readApplicationLog() throws IOException {
        List<Path> files;

        try (Stream<Path> paths = Files.list(logDirectory)) {
            files = paths
                    .filter(path -> path.getFileName().toString().matches("application-\\d{4}-\\d{2}-\\d{2}\\.\\d+\\.log"))
                    .sorted()
                    .toList();
        }

        assertFalse(files.isEmpty());

        List<String> lines = new ArrayList<>();
        for (Path file : files) {
            lines.addAll(Files.readAllLines(file, StandardCharsets.UTF_8));
        }
        return lines;
    }

    private JsonNode findByMessage(List<String> lines, String message) {
        return lines.stream()
                .map(jsonMapper::readTree)
                .filter(entry -> message.equals(text(entry, "message")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Log entry not found: " + message));
    }

    private String text(JsonNode entry, String... path) {
        JsonNode node = entry;
        for (String name : path) {
            node = node.path(name);
        }
        return node.asString("");
    }

    private void restoreSystemProperty(String name, String value) {
        if (value == null) {
            System.clearProperty(name);
        } else {
            System.setProperty(name, value);
        }
    }

    static class EmptyApplication {
    }
}
