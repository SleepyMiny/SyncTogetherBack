package org.example.synctogetherback.dto;

import java.util.HashMap;
import java.util.Map;

public class AvailabilityHeatmapDto {
    public int totalParticipants;
    public Map<String, Map<Integer, Integer>> heatmap = new HashMap<>();
}
