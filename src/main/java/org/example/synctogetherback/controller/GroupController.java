package org.example.synctogetherback.controller;

import org.example.synctogetherback.dto.*;
import org.example.synctogetherback.model.GroupRoom;
import org.example.synctogetherback.model.Member;
import org.example.synctogetherback.repo.GroupRoomRepository;
import org.example.synctogetherback.repo.MemberRepository;
import org.example.synctogetherback.service.AvailabilityService;
import org.example.synctogetherback.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class GroupController {

    private final AuthService authService;
    private final GroupRoomRepository groupRepo;
    private final MemberRepository memberRepo;
    private final AvailabilityService availabilityService;

    public GroupController(
            AuthService authService,
            GroupRoomRepository groupRepo,
            MemberRepository memberRepo,
            AvailabilityService availabilityService
    ) {
        this.authService = authService;
        this.groupRepo = groupRepo;
        this.memberRepo = memberRepo;
        this.availabilityService = availabilityService;
    }

    @PostMapping("/groups")
    public CreateGroupResponse createGroup(@Valid @RequestBody CreateGroupRequest req) {
        return authService.createGroup(req);
    }

    @PostMapping("/groups/join")
    public AuthResponse join(@Valid @RequestBody JoinGroupRequest req) {
        return authService.joinGroup(req);
    }

    @GetMapping("/groups/lookup")
    public ResponseEntity<?> lookup(@RequestParam String name,
                                    @RequestParam String inviteCode) {
        return groupRepo.findByNameAndInviteCode(name, inviteCode)
                .<ResponseEntity<?>>map(g -> {
                    LookupGroupResponse res = new LookupGroupResponse();
                    res.groupId = g.getId();
                    res.name = g.getName();
                    return ResponseEntity.ok(res);
                })
                .orElseGet(() -> ResponseEntity.status(404).body("그룹을 찾을 수 없습니다."));
    }

    @PostMapping("/groups/{groupId}/members/{memberId}/availability")
    public ResponseEntity<?> submitAvailability(@PathVariable Long groupId,
                                                @PathVariable Long memberId,
                                                @RequestHeader(name = "Authorization", required = false) String authz,
                                                @Valid @RequestBody SubmitAvailabilityRequest req) {
        Optional<Member> member = authService.authenticate(groupId, memberId, authz);
        if (member.isEmpty()) return ResponseEntity.status(401).body("인증 실패");
        availabilityService.submit(member.get(), req.slots);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/groups/{groupId}/members/{memberId}/availability")
    public ResponseEntity<?> getAvailability(@PathVariable Long groupId,
                                             @PathVariable Long memberId,
                                             @RequestHeader(name = "Authorization", required = false) String authz) {
        var member = authService.authenticate(groupId, memberId, authz);
        if (member.isEmpty()) return ResponseEntity.status(401).body("인증 실패");
        var slots = availabilityService.getByMember(member.get());
        var out = slots.stream().map(org.example.synctogetherback.dto.AvailabilitySlotView::new).toList();
        return ResponseEntity.ok(out);
    }

    @GetMapping("/groups/{groupId}/overlap")
    public ResponseEntity<?> getOverlap(@PathVariable Long groupId) {
        GroupRoom group = groupRepo.findById(groupId).orElse(null);
        if (group == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(availabilityService.computeOverlap(group));
    }

    @PostMapping("/groups/{groupId}/complete")
    public ResponseEntity<?> complete(@PathVariable Long groupId) {
        GroupRoom group = groupRepo.findById(groupId).orElse(null);
        if (group == null) return ResponseEntity.notFound().build();
        group.setStatus(GroupRoom.Status.COMPLETED);
        groupRepo.save(group);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/groups/{groupId}/members")
    public ResponseEntity<?> members(@PathVariable Long groupId) {
        GroupRoom group = groupRepo.findById(groupId).orElse(null);
        if (group == null) return ResponseEntity.notFound().build();
        List<Member> ms = memberRepo.findByGroupRoom(group);
        return ResponseEntity.ok(ms.stream().map(m -> {
            // redacted view
            java.util.Map<String, Object> mm = new java.util.HashMap<>();
            mm.put("id", m.getId());
            mm.put("nickname", m.getNickname());
            mm.put("role", m.getRole());
            mm.put("departureText", m.getDepartureText());
            mm.put("preferredAreaText", m.getPreferredAreaText());

            mm.put("departureLat", m.getDepartureLat());
            mm.put("departureLng", m.getDepartureLng());
            mm.put("preferredAreaLat", m.getPreferredAreaLat());
            mm.put("preferredAreaLng", m.getPreferredAreaLng());
            return mm;
        }).toList());
    }

    @PostMapping("/groups/simple")
    public CreateGroupOnlyResponse createGroupOnly(@Valid @RequestBody CreateGroupOnlyRequest req) {
        return authService.createGroupOnly(req);
    }

    @PostMapping("/groups/{groupId}/members")
    public AuthResponse addMember(@PathVariable Long groupId,
                                  @Valid @RequestBody AddMemberRequest req) {
        return authService.addMember(groupId, req);
    }

    @PostMapping("/groups/{groupId}/members/{memberId}/login")
    public ResponseEntity<?> login(@PathVariable Long groupId,
                                   @PathVariable Long memberId,
                                   @Valid @RequestBody LoginRequest req) {
        try {
            AuthResponse res = authService.loginMember(groupId, memberId, req.password);
            return ResponseEntity.ok(res);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(401).body(e.getMessage());
        }
    }


    @PutMapping("/groups/{groupId}/members/{memberId}")
    public ResponseEntity<?> updateMember(@PathVariable Long groupId,
                                          @PathVariable Long memberId,
                                          @RequestHeader(name = "Authorization", required = false) String authz,
                                          @RequestBody UpdateMemberRequest req) {
        Optional<Member> authed = authService.authenticate(groupId, memberId, authz);
        if (authed.isEmpty()) return ResponseEntity.status(401).body("인증 실패");
        Member updated = authService.updateMember(authed.get(), req);
        // 민감정보 제거한 응답
        java.util.Map<String,Object> m = new java.util.HashMap<>();
        m.put("id", updated.getId());
        m.put("nickname", updated.getNickname());
        m.put("departureText", updated.getDepartureText());
        m.put("preferredAreaText", updated.getPreferredAreaText());
        m.put("role", updated.getRole());
        return ResponseEntity.ok(m);
    }

    @GetMapping("/groups/{groupId}/availability-heatmap")
    public AvailabilityHeatmapDto heatmap(@PathVariable Long groupId) {
        GroupRoom group = groupRepo.findById(groupId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "group not found"));
        return availabilityService.buildHeatmap(group, ZoneId.of("Asia/Seoul"));
    }

}
