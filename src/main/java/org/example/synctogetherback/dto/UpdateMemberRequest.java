package org.example.synctogetherback.dto;

public class UpdateMemberRequest {
    public String nickname;
    public String departureText;
    public Double departureLat;
    public Double departureLng;
    public String preferredAreaText;
    public Double preferredAreaLat;
    public Double preferredAreaLng;

    // 비밀번호 변경 (선택)
    public String newPassword;
}
