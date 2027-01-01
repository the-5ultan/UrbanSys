package com.urbansys.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.*;

/** Appends local structured events and exposes searchable records for the logs screen. */
public final class SimulationLogService {
    public record Event(String timestamp, String level, String module, String algorithm, String description, String simulationId,
                        String operation, String result, String failureReason) {}
    private static final Logger LOGGER = LoggerFactory.getLogger(SimulationLogService.class);
    private final ObjectMapper mapper = new ObjectMapper();
    private final Path file = Path.of(System.getProperty("user.home"), ".urbansys", "urbansys.log");

    public void record(String level, String module, String algorithm, String description, String simulationId) {
        record(level, module, algorithm, "Run simulation", description, "", simulationId);
    }
    public void record(String level, String module, String algorithm, String operation, String result, String failureReason, String simulationId) {
        Event event = new Event(Instant.now().toString(), level, module, algorithm, result, simulationId, operation, result, failureReason);
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, mapper.writeValueAsString(event) + System.lineSeparator(), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (Exception e) { LOGGER.error("Unable to persist simulation log", e); }
        if ("ERROR".equalsIgnoreCase(level)) LOGGER.error("{} {} {}", module, algorithm, result);
        else if ("WARN".equalsIgnoreCase(level)) LOGGER.warn("{} {} {}", module, algorithm, result);
        else LOGGER.info("{} {} {}", module, algorithm, result);
    }
    public List<Event> read() {
        if (!Files.exists(file)) return List.of();
        try { return Files.readAllLines(file).stream().filter(s -> !s.isBlank()).map(s -> { try { return mapper.readValue(s, Event.class); } catch (Exception ignored) { return null; } }).filter(Objects::nonNull).toList(); }
        catch (Exception e) { LOGGER.error("Unable to read simulation log", e); return List.of(); }
    }
    public void clear() { try { Files.createDirectories(file.getParent()); Files.writeString(file, "", StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING); } catch (Exception e) { LOGGER.error("Unable to clear simulation log", e); } }
    public Path path() { return file; }
}
