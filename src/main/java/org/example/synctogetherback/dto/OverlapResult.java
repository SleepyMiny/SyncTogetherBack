package org.example.synctogetherback.dto;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class OverlapResult {
    public static class Interval {
        public Instant startUtc;
        public Instant endUtc;
    }
    public List<Interval> commonSlots = new ArrayList<>();
    public String suggestedPlace;
}
