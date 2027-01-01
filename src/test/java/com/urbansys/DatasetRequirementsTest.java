package com.urbansys;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.urbansys.service.SimulationLogService;
import org.junit.jupiter.api.Test;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

class DatasetRequirementsTest {
    private final ObjectMapper mapper = new ObjectMapper();

    private JsonNode read(String name) throws Exception {
        try (InputStream input = getClass().getResourceAsStream("/datasets/" + name)) {
            assertNotNull(input, "Missing dataset " + name);
            return mapper.readTree(input);
        }
    }

    @Test void originalDatasetsMeetAcademicMinimums() throws Exception {
        JsonNode memory = read("memory.json");
        assertTrue(memory.get("holesMb").size() >= 15);
        assertTrue(memory.get("processes").size() >= 15);
        int largestHole = memory.get("holesMb").valueStream().mapToInt(JsonNode::asInt).max().orElse(0);
        assertTrue(memory.get("processes").valueStream().anyMatch(process -> process.get("memoryMb").asInt() > largestHole),
                "The default workload must include a process too large for every initial hole");

        JsonNode paging = read("paging.json");
        assertTrue(paging.get("references").size() >= 50);
        assertEquals(4, paging.get("pageSizeKb").asInt());

        JsonNode files = read("files.json");
        assertTrue(files.get("capacity").asInt() >= 32 && files.get("capacity").asInt() <= 64);
        assertTrue(files.get("operations").size() >= 10);

        JsonNode disk = read("disk.json");
        assertTrue(disk.get("size").asInt() >= 200 && disk.get("size").asInt() <= 1_000);
        assertTrue(disk.get("requests").size() >= 30);
        assertTrue(disk.get("urgentRequestIndex").asInt() >= 0);
    }

    @Test void structuredLogEventsRoundTripWithFailureFields() throws Exception {
        var event = new SimulationLogService.Event("2026-12-30T00:00:00Z", "ERROR", "Memory", "First Fit",
                "Rejected", "sim-1", "Allocate process", "Rejected", "No adequate free hole");
        String json = mapper.writeValueAsString(event);
        var decoded = mapper.readValue(json, SimulationLogService.Event.class);
        assertEquals(event, decoded);
        assertTrue(json.contains("\"failureReason\":\"No adequate free hole\""));
    }
}
