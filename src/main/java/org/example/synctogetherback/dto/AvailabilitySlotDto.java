package org.example.synctogetherback.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;

public class AvailabilitySlotDto {
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm[[:ss]]XXX")
    public OffsetDateTime start;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm[[:ss]]XXX")
    public OffsetDateTime end;
}
