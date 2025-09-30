package org.example.synctogetherback.model;

import jakarta.persistence.*;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "member")
public class Member {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private GroupRoom groupRoom;

    @Column(nullable = false)
    private String nickname;

    @Column(nullable = false)
    private String passwordHash;

    @Column
    private String departureText;

    @Column
    private Double departureLat;

    @Column
    private Double departureLng;

    @Column
    private String preferredAreaText;

    @Column
    private Double preferredAreaLat;

    @Column
    private Double preferredAreaLng;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role = Role.MEMBER;

    public enum Role { LEADER, MEMBER }

    // getters/setters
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
}
