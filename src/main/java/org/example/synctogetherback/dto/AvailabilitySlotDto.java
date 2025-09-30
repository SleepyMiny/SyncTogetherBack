package org.example.synctogetherback.dto;

import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;

public class AvailabilitySlotDto {
    @NotNull public OffsetDateTime start;
    @NotNull public OffsetDateTime end;
}
