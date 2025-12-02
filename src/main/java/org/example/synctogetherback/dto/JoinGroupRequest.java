package org.example.synctogetherback.dto;

import jakarta.validation.constraints.*;

public class JoinGroupRequest {
    @NotBlank public String groupName;
    @NotBlank public String inviteCode;
    @NotBlank public String nickname;
    @NotBlank public String password;
    public String departureText;
    public Double departureLat;
    public Double departureLng;
    public String preferredAreaText;
    public Double preferredAreaLat;
    public Double preferredAreaLng;
    public String role; // "LEADER" / "MEMBER"
}
