package org.example.synctogetherback.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.*;

@Entity
@Table(
        name = "group_room",
        indexes = {
                @Index(name = "idx_group_name_invite", columnList = "name, inviteCode"),
                @Index(name = "idx_group_deadline",   columnList = "responseDeadlineUtc")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_group_invite", columnNames = {"inviteCode"})
        }
)
public class GroupRoom {

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 500)
    private String reason;

    @Column(nullable = false)
    private Instant responseDeadlineUtc;

    @Column(nullable = false, unique = true, updatable = false)
    private String inviteCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.OPEN;

    public enum Status { OPEN, COMPLETED, CLOSED }

    // 🔽 방 삭제 시 JPA 레벨에서 멤버들도 함께 제거(안전망).
    // (주의) JPQL bulk delete에는 JPA cascade가 안 먹으므로, 아래 Member/Slot에 DB CASCADE도 함께 둡니다.
    @OneToMany(mappedBy = "groupRoom", cascade = CascadeType.REMOVE, orphanRemoval = true)
    private List<Member> members = new ArrayList<>();

    @PrePersist
    public void prePersist() {
        if (inviteCode == null) {
            inviteCode = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
    }

    // getters/setters ...
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public Instant getResponseDeadlineUtc() { return responseDeadlineUtc; }
    public void setResponseDeadlineUtc(Instant responseDeadlineUtc) { this.responseDeadlineUtc = responseDeadlineUtc; }
    public String getInviteCode() { return inviteCode; }
    public void setInviteCode(String inviteCode) { this.inviteCode = inviteCode; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public List<Member> getMembers() { return members; }
    public void setMembers(List<Member> members) { this.members = members; }
}
