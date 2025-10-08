package org.example.synctogetherback.model;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "member",
        indexes = {
                @Index(name = "idx_member_group", columnList = "group_room_id")
        },
        uniqueConstraints = {
                // 🔽 같은 방 안에서 닉네임 중복 금지
                @UniqueConstraint(name = "uq_member_group_nickname", columnNames = {"group_room_id","nickname"})
        }
)
public class Member {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 🔽 FK 명시 + DB 레벨 ON DELETE CASCADE (방 삭제 → 멤버 자동 삭제)
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "group_room_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_member_group"))
    @OnDelete(action = OnDeleteAction.CASCADE)
    private GroupRoom groupRoom;

    @Column(nullable = false)
    private String nickname;

    @Column(nullable = false)
    private String passwordHash;

    private String departureText;
    private Double departureLat;
    private Double departureLng;

    private String preferredAreaText;
    private Double preferredAreaLat;
    private Double preferredAreaLng;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role = Role.MEMBER;

    public enum Role { LEADER, MEMBER }

    // 🔽 이 멤버 삭제 시 시간 슬롯도 함께 삭제
    @OneToMany(mappedBy = "member", cascade = CascadeType.REMOVE, orphanRemoval = true)
    private List<AvailabilitySlot> slots = new ArrayList<>();

    // getters/setters ...
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public GroupRoom getGroupRoom() { return groupRoom; }
    public void setGroupRoom(GroupRoom groupRoom) { this.groupRoom = groupRoom; }
    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getDepartureText() { return departureText; }
    public void setDepartureText(String departureText) { this.departureText = departureText; }
    public Double getDepartureLat() { return departureLat; }
    public void setDepartureLat(Double departureLat) { this.departureLat = departureLat; }
    public Double getDepartureLng() { return departureLng; }
    public void setDepartureLng(Double departureLng) { this.departureLng = departureLng; }
    public String getPreferredAreaText() { return preferredAreaText; }
    public void setPreferredAreaText(String preferredAreaText) { this.preferredAreaText = preferredAreaText; }
    public Double getPreferredAreaLat() { return preferredAreaLat; }
    public void setPreferredAreaLat(Double preferredAreaLat) { this.preferredAreaLat = preferredAreaLat; }
    public Double getPreferredAreaLng() { return preferredAreaLng; }
    public void setPreferredAreaLng(Double preferredAreaLng) { this.preferredAreaLng = preferredAreaLng; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public List<AvailabilitySlot> getSlots() { return slots; }
    public void setSlots(List<AvailabilitySlot> slots) { this.slots = slots; }
}
