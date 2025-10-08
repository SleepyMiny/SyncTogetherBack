package org.example.synctogetherback.service;

import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.example.synctogetherback.dto.AvailabilityHeatmapDto;
import org.example.synctogetherback.dto.AvailabilityHeatmapResponse;
import org.example.synctogetherback.dto.AvailabilitySlotDto;
import org.example.synctogetherback.dto.OverlapResult;
import org.example.synctogetherback.model.AvailabilitySlot;
import org.example.synctogetherback.model.Member;
import org.example.synctogetherback.model.GroupRoom;
import org.example.synctogetherback.repo.AvailabilitySlotRepository;
import org.example.synctogetherback.repo.MemberRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AvailabilityService {
    private final AvailabilitySlotRepository slotRepo;
    private final MemberRepository memberRepo;

    public AvailabilityService(AvailabilitySlotRepository slotRepo, MemberRepository memberRepo) {
        this.slotRepo = slotRepo;
        this.memberRepo = memberRepo;
    }

    public List<AvailabilitySlot> getByMember(Member member) {
        return slotRepo.findByMemberOrderByStartUtcAsc(member);
    }

    @Transactional
    public void submit(Member member, List<AvailabilitySlotDto> slots) {
        var cleaned = new ArrayList<AvailabilitySlotDto>();
        for (var dto : slots) {
            if (dto == null || dto.start == null || dto.end == null) continue;
            Instant st = dto.start.toInstant();
            Instant en = dto.end.toInstant();
            if (en.isAfter(st)) cleaned.add(dto);
        }
        cleaned.sort(Comparator.comparing(a -> a.start));

        // 기존 것 싹 지우고
        slotRepo.deleteByMember(member);

        // 다시 저장
        for (var dto : cleaned) {
            Instant st = dto.start.toInstant();
            Instant en = dto.end.toInstant();
            if (!en.isAfter(st)) {
                throw new IllegalArgumentException("end는 start보다 뒤여야 합니다.");
            }
            var s = new AvailabilitySlot();
            s.setMember(member);
            s.setStartUtc(st);
            s.setEndUtc(en);
            slotRepo.save(s);
        }

    }

    public OverlapResult computeOverlap(GroupRoom group) {
        List<Member> members = memberRepo.findByGroupRoom(group);
        if (members.isEmpty()) {
            return new OverlapResult();
        }
        // Build timeline events
        class E { Instant t; int delta; E(Instant t, int d){this.t=t;this.delta=d;} }
        List<E> events = new ArrayList<>();
        for (Member m : members) {
            for (AvailabilitySlot s : slotRepo.findByMember(m)) {
                events.add(new E(s.getStartUtc(), +1));
                events.add(new E(s.getEndUtc(), -1));
            }
        }
        events.sort(Comparator.comparing(e -> e.t));

        int need = members.size();
        int cur = 0;
        Instant curStart = null;
        OverlapResult result = new OverlapResult();
        for (E e : events) {
            int prev = cur;
            cur += e.delta;
            if (prev < need && cur >= need) {
                // entering full overlap
                curStart = e.t;
            } else if (prev >= need && cur < need) {
                // leaving full overlap
                if (curStart != null && e.t.isAfter(curStart)) {
                    OverlapResult.Interval iv = new OverlapResult.Interval();
                    iv.startUtc = curStart;
                    iv.endUtc = e.t;
                    result.commonSlots.add(iv);
                }
                curStart = null;
            }
        }

        // Suggest place
        result.suggestedPlace = suggestPlace(members);
        return result;
    }

    public AvailabilityHeatmapResponse getHeatmap(GroupRoom group) {
        var members = memberRepo.findByGroupRoom(group);
        var res = new AvailabilityHeatmapResponse();
        res.totalParticipants = members.size();
        if (members.isEmpty()) return res;

        var slots = slotRepo.findByMemberIn(members);
        ZoneId ZONE = ZoneId.of("Asia/Seoul"); // 필요에 따라 바꿔도 됨

        for (AvailabilitySlot s : slots) {
            ZonedDateTime cur = s.getStartUtc().atZone(ZONE);
            ZonedDateTime end = s.getEndUtc().atZone(ZONE);
            while (cur.isBefore(end)) {
                String dateKey = String.format("%04d-%02d-%02d", cur.getYear(), cur.getMonthValue(), cur.getDayOfMonth());
                int hour = cur.getHour();
                res.counts.computeIfAbsent(dateKey, k -> new HashMap<>())
                        .merge(hour, 1, Integer::sum);
                cur = cur.plusHours(1);
            }
        }
        return res;
    }

    public AvailabilityHeatmapDto buildHeatmap(GroupRoom group, ZoneId zone) {
        var dto = new AvailabilityHeatmapDto();
        var members = memberRepo.findByGroupRoom(group);
        dto.totalParticipants = members.size();

        for (Member m : members) {
            var slots = slotRepo.findByMember(m);
            for (AvailabilitySlot s : slots) {
                ZonedDateTime zStart = s.getStartUtc().atZone(ZoneId.of("UTC")).withZoneSameInstant(zone);
                ZonedDateTime zEnd   = s.getEndUtc().atZone(ZoneId.of("UTC")).withZoneSameInstant(zone);

                // end는 보통 exclusive로 처리, 1시간 단위로 카운팅
                for (ZonedDateTime t = zStart; t.isBefore(zEnd); t = t.plusHours(1)) {
                    String dateKey = t.toLocalDate().toString(); // YYYY-MM-DD
                    int hour = t.getHour();
                    dto.heatmap
                            .computeIfAbsent(dateKey, k -> new java.util.HashMap<>())
                            .merge(hour, 1, Integer::sum);
                }
            }
        }
        return dto;
    }

    private String suggestPlace(List<Member> members) {
        // If coordinates provided, return "중간 지점(lat,lng)"
        double sumLat = 0, sumLng = 0; int cnt = 0;
        Map<String, Integer> freq = new HashMap<>();
        for (Member m : members) {
            if (m.getDepartureLat() != null && m.getDepartureLng() != null) {
                sumLat += m.getDepartureLat();
                sumLng += m.getDepartureLng();
                cnt++;
            }
            if (m.getPreferredAreaText() != null) {
                freq.put(m.getPreferredAreaText(), freq.getOrDefault(m.getPreferredAreaText(), 0) + 1);
            }
        }
        if (cnt > 0) {
            double lat = sumLat / cnt;
            double lng = sumLng / cnt;
            return String.format("중간 지점(%.5f, %.5f)", lat, lng);
        }
        // else pick most common preferred area or fallback
        return freq.entrySet().stream()
                .sorted((a,b)->Integer.compare(b.getValue(), a.getValue()))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse("선호지역 다수결 기준 추후 결정");
    }
}
