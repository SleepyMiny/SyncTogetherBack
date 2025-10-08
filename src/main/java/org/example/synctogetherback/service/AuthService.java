package org.example.synctogetherback.service;

import org.example.synctogetherback.dto.*;
import org.example.synctogetherback.model.*;
import org.example.synctogetherback.repo.*;
import org.example.synctogetherback.util.TokenUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {
    private final GroupRoomRepository groupRepo;
    private final MemberRepository memberRepo;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Value("${app.token.secret}")
    private String secret;

    @Value("${app.token.issuer}")
    private String issuer;

    public AuthService(GroupRoomRepository groupRepo, MemberRepository memberRepo) {
        this.groupRepo = groupRepo;
        this.memberRepo = memberRepo;
    }

    public CreateGroupResponse createGroup(CreateGroupRequest req) {
        validateDeadlineIsFromTomorrow(req.responseDeadline);
        GroupRoom g = new GroupRoom();
        g.setName(req.name);
        g.setReason(req.reason);
        g.setResponseDeadlineUtc(req.responseDeadline.toInstant());
        g = groupRepo.save(g);

        Member leader = new Member();
        leader.setGroupRoom(g);
        leader.setNickname(req.nickname);
        leader.setPasswordHash(encoder.encode(req.password));
        leader.setDepartureText(req.departureText);
        leader.setDepartureLat(req.departureLat);
        leader.setDepartureLng(req.departureLng);
        leader.setPreferredAreaText(req.preferredAreaText);
        leader.setPreferredAreaLat(req.preferredAreaLat);
        leader.setPreferredAreaLng(req.preferredAreaLng);
        leader.setRole(Member.Role.LEADER);
        leader = memberRepo.save(leader);

        String token = issueToken(g.getId(), leader.getId());

        CreateGroupResponse res = new CreateGroupResponse();
        res.groupId = g.getId();
        res.inviteCode = g.getInviteCode();
        res.leaderMemberId = leader.getId();
        res.token = token;
        return res;
    }

    public AuthResponse joinGroup(JoinGroupRequest req) {
        GroupRoom g = groupRepo.findByNameAndInviteCode(req.groupName, req.inviteCode)
                .orElseThrow(() -> new IllegalArgumentException("그룹명 혹은 초대코드가 올바르지 않습니다."));

        Member m = new Member();
        m.setGroupRoom(g);
        m.setNickname(req.nickname);
        m.setPasswordHash(encoder.encode(req.password));
        m.setDepartureText(req.departureText);
        m.setDepartureLat(req.departureLat);
        m.setDepartureLng(req.departureLng);
        m.setPreferredAreaText(req.preferredAreaText);
        m.setPreferredAreaLat(req.preferredAreaLat);
        m.setPreferredAreaLng(req.preferredAreaLng);
        m.setRole(Member.Role.MEMBER);
        m = memberRepo.save(m);

        AuthResponse res = new AuthResponse();
        res.groupId = g.getId();
        res.memberId = m.getId();
        res.token = issueToken(g.getId(), m.getId());
        return res;
    }

    public Optional<Member> authenticate(Long groupId, Long memberId, String token) {
        if (token == null || !token.startsWith("Bearer ")) return Optional.empty();
        token = token.substring("Bearer ".length());
        String data = issuer + ":" + groupId + ":" + memberId;
        String[] parts = token.split("\\."); // <-- 여기 수정
        if (parts.length != 2) return Optional.empty();
        if (!parts[0].equals(data)) return Optional.empty();
        if (!TokenUtil.verify(parts[0], parts[1], secret)) return Optional.empty();
        return memberRepo.findById(memberId).filter(m -> m.getGroupRoom().getId().equals(groupId));
    }

    private String issueToken(Long groupId, Long memberId) {
        String data = issuer + ":" + groupId + ":" + memberId;
        String sig = TokenUtil.sign(data, secret);
        return data + "." + sig;
    } // <-- 빠졌던 닫는 중괄호 추가

    public CreateGroupOnlyResponse createGroupOnly(CreateGroupOnlyRequest req) {
        validateDeadlineIsFromTomorrow(req.responseDeadline);
        GroupRoom g = new GroupRoom();
        g.setName(req.name);
        g.setReason(req.reason);
        g.setResponseDeadlineUtc(req.responseDeadline.toInstant());
        g = groupRepo.save(g);
        CreateGroupOnlyResponse res = new CreateGroupOnlyResponse();
        res.groupId = g.getId();
        res.inviteCode = g.getInviteCode();
        return res;
    }

    public AuthResponse addMember(Long groupId, AddMemberRequest req) {
        GroupRoom g = groupRepo.findById(groupId)
                .orElseThrow(() -> new IllegalArgumentException("그룹을 찾을 수 없습니다."));
        if (!g.getInviteCode().equals(req.inviteCode)) {
            throw new IllegalArgumentException("초대코드가 올바르지 않습니다.");
        }
        Member m = new Member();
        m.setGroupRoom(g);
        m.setNickname(req.nickname);
        m.setPasswordHash(encoder.encode(req.password));
        m.setDepartureText(req.departureText);
        m.setDepartureLat(req.departureLat);
        m.setDepartureLng(req.departureLng);
        m.setPreferredAreaText(req.preferredAreaText);
        m.setPreferredAreaLat(req.preferredAreaLat);
        m.setPreferredAreaLng(req.preferredAreaLng);
        if (req.role != null && req.role.equalsIgnoreCase("LEADER")) {
            m.setRole(Member.Role.LEADER);
        } else {
            m.setRole(Member.Role.MEMBER);
        }
        m = memberRepo.save(m);

        AuthResponse res = new AuthResponse();
        res.groupId = g.getId();
        res.memberId = m.getId();
        res.token = issueToken(g.getId(), m.getId());
        return res;
    }

    private void validateDeadlineIsFromTomorrow(java.time.OffsetDateTime deadline) {
        java.time.ZoneId KST = java.time.ZoneId.of("Asia/Seoul");
        java.time.LocalDate kstDeadlineDate = deadline.atZoneSameInstant(KST).toLocalDate();
        java.time.LocalDate minDate = java.time.LocalDate.now(KST).plusDays(1);
        if (kstDeadlineDate.isBefore(minDate)) {
            throw new IllegalArgumentException("응답기한은 '내일'부터 설정할 수 있습니다.");
        }
    }

    public AuthResponse loginMember(Long groupId, Long memberId, String password) {
        Member m = memberRepo.findById(memberId)
                .filter(mm -> mm.getGroupRoom().getId().equals(groupId))
                .orElseThrow(() -> new IllegalArgumentException("멤버를 찾을 수 없습니다."));
        if (!encoder.matches(password, m.getPasswordHash())) {
            throw new IllegalArgumentException("비밀번호가 올바르지 않습니다.");
        }
        AuthResponse res = new AuthResponse();
        res.groupId = groupId;
        res.memberId = memberId;
        res.token = issueToken(groupId, memberId);
        return res;
    }

    public Member updateMember(Member target, UpdateMemberRequest req) {
        if (req.nickname != null && !req.nickname.isBlank()) target.setNickname(req.nickname);
        if (req.departureText != null) target.setDepartureText(req.departureText);
        if (req.departureLat != null)  target.setDepartureLat(req.departureLat);
        if (req.departureLng != null)  target.setDepartureLng(req.departureLng);
        if (req.preferredAreaText != null) target.setPreferredAreaText(req.preferredAreaText);
        if (req.preferredAreaLat != null)  target.setPreferredAreaLat(req.preferredAreaLat);
        if (req.preferredAreaLng != null)  target.setPreferredAreaLng(req.preferredAreaLng);

        if (req.newPassword != null && !req.newPassword.isBlank()) {
            target.setPasswordHash(encoder.encode(req.newPassword));
        }
        return memberRepo.save(target);
    }

}
