package org.example.synctogetherback.dto;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;

public class CreateGroupOnlyRequest {
    @NotBlank public String name;
    @Size(max=500) public String reason;
    @NotNull public OffsetDateTime responseDeadline;
}
