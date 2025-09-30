package org.example.synctogetherback.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "group_room")
public class GroupRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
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

    @PrePersist
    public void prePersist() {
        if (inviteCode == null) {
            inviteCode = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
    }

    // getters/setters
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
}
