package org.example.synctogetherback.dto;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;

public class CreateGroupRequest {
    @NotBlank
    public String name;
    @Size(max = 500)
    public String reason;
    @NotNull
    public OffsetDateTime responseDeadline; // client local with offset

    // leader info
    @NotBlank public String nickname;
    @NotBlank public String password;
    public String departureText;
    public Double departureLat;
    public Double departureLng;
    public String preferredAreaText;
    public Double preferredAreaLat;
    public Double preferredAreaLng;
}
