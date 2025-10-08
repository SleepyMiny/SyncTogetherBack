package org.example.synctogetherback.dto;

import org.example.synctogetherback.model.AvailabilitySlot;

import java.time.Instant;

public class AvailabilitySlotView {
    public Instant startUtc;
    public Instant endUtc;
    public AvailabilitySlotView(AvailabilitySlot s) {
        this.startUtc = s.getStartUtc();
        this.endUtc   = s.getEndUtc();
    }
}
