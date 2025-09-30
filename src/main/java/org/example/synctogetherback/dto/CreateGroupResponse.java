package org.example.synctogetherback.dto;

public class CreateGroupResponse {
    public Long groupId;
    public String inviteCode;
    public Long leaderMemberId;
    public String token; // bearer token for leader
}
