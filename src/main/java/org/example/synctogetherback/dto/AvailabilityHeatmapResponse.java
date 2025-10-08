package org.example.synctogetherback.dto;

import java.util.HashMap;
import java.util.Map;

public class AvailabilityHeatmapResponse {
    public int totalParticipants;
    // "yyyy-MM-dd" -> { hour(0-23) -> count }
    public Map<String, Map<Integer, Integer>> counts = new HashMap<>();
}
