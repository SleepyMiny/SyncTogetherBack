package org.example.synctogetherback.service;

import org.example.synctogetherback.dto.AvailabilitySlotDto;
import org.example.synctogetherback.dto.OverlapResult;
import org.example.synctogetherback.model.AvailabilitySlot;
import org.example.synctogetherback.model.Member;
import org.example.synctogetherback.model.GroupRoom;
import org.example.synctogetherback.repo.AvailabilitySlotRepository;
import org.example.synctogetherback.repo.MemberRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AvailabilityService {
    private final AvailabilitySlotRepository slotRepo;
    private final MemberRepository memberRepo;

    public AvailabilityService(AvailabilitySlotRepository slotRepo, MemberRepository memberRepo) {
        this.slotRepo = slotRepo;
        this.memberRepo = memberRepo;
    }

    public void submit(Member member, List<AvailabilitySlotDto> slots) {
        slotRepo.deleteByMember(member);
        for (AvailabilitySlotDto dto : slots) {
            AvailabilitySlot s = new AvailabilitySlot();
            s.setMember(member);
            s.setStartUtc(dto.start.toInstant());
            s.setEndUtc(dto.end.toInstant());
            if (!s.getEndUtc().isAfter(s.getStartUtc())) {
                throw new IllegalArgumentException("end는 start보다 뒤여야 합니다.");
            }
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
