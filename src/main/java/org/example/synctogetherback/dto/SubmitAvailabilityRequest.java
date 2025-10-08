package org.example.synctogetherback.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public class SubmitAvailabilityRequest {
    @NotNull @Size(min = 1)
    public List<AvailabilitySlotDto> slots;


}
