package org.example.synctogetherback.service;

import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.example.synctogetherback.dto.AvailabilityHeatmapDto;
import org.example.synctogetherback.dto.AvailabilityHeatmapResponse;
import org.example.synctogetherback.dto.AvailabilitySlotDto;
import org.example.synctogetherback.dto.OverlapResult;
import org.example.synctogetherback.model.AvailabilitySlot;
import org.example.synctogetherback.model.GroupRoom;
import org.example.synctogetherback.model.Member;
import org.example.synctogetherback.repo.AvailabilitySlotRepository;
import org.example.synctogetherback.repo.MemberRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.*;

@Slf4j
@Service
public class AvailabilityService {

    private final AvailabilitySlotRepository slotRepo;
    private final MemberRepository memberRepo;

    public AvailabilityService(AvailabilitySlotRepository slotRepo,
                               MemberRepository memberRepo) {
        this.slotRepo = slotRepo;
        this.memberRepo = memberRepo;
    }

    // ================== 공통 후보역 정의 (서울·수도권·경기권 중심) ==================

    private static class CandidatePlace {
        final String name;
        final double lat;
        final double lng;

        CandidatePlace(String name, double lat, double lng) {
            this.name = name;
            this.lat = lat;
            this.lng = lng;
        }
    }

    // 서울·수도권·경기 주요 역/상권 (필요하면 계속 추가 가능)
    private static final List<CandidatePlace> CANDIDATES = List.of(
            // 서울 도심
            new CandidatePlace("서울역",          37.5547, 126.9707),
            new CandidatePlace("시청역",          37.5656, 126.9769),
            new CandidatePlace("종각역",          37.5702, 126.9820),
            new CandidatePlace("종로3가역",       37.5716, 126.9918),
            new CandidatePlace("광화문역",        37.5716, 126.9769),

            // 강남권
            new CandidatePlace("강남역",          37.4979, 127.0276),
            new CandidatePlace("역삼역",          37.5006, 127.0364),
            new CandidatePlace("교대역",          37.4934, 127.0147),
            new CandidatePlace("고속터미널역",     37.5048, 127.0049),
            new CandidatePlace("잠실역",          37.5130, 127.1002),
            new CandidatePlace("선릉역",          37.5045, 127.0496),

            // 서남권
            new CandidatePlace("신림역",          37.4842, 126.9290),
            new CandidatePlace("사당역",          37.4765, 126.9816),
            new CandidatePlace("김포공항역",       37.5619, 126.8019),
            new CandidatePlace("가산디지털단지역", 37.4809, 126.8827),
            new CandidatePlace("구로디지털단지역", 37.4853, 126.9014),

            // 서북권
            new CandidatePlace("홍대입구역",       37.5572, 126.9238),
            new CandidatePlace("신촌역",          37.5551, 126.9368),
            new CandidatePlace("합정역",          37.5499, 126.9145),

            // 동북권
            new CandidatePlace("왕십리역",        37.5613, 127.0380),
            new CandidatePlace("건대입구역",      37.5404, 127.0690),
            new CandidatePlace("청량리역",        37.5800, 127.0474),
            new CandidatePlace("상봉역",          37.5961, 127.0857),

            // 인천권
            new CandidatePlace("부평역",          37.4895, 126.7246),
            new CandidatePlace("인천시청역",       37.4574, 126.7020),

            // 경기 남부
            new CandidatePlace("수원역",          37.2655, 127.0007),
            new CandidatePlace("오산역",          37.1459, 127.0662),
            new CandidatePlace("평택역",          36.9907, 127.0850),
            new CandidatePlace("안양역",          37.4017, 126.9229),
            new CandidatePlace("산본역",          37.3580, 126.9350),
            new CandidatePlace("안산중앙역",       37.3161, 126.8385),

            // 경기 북부 / 서부
            new CandidatePlace("의정부역",        37.7385, 127.0453),
            new CandidatePlace("일산 정발산역",    37.6590, 126.7730),

            // 경기 동부 / 분당·판교
            new CandidatePlace("분당 정자역",      37.3673, 127.1081),
            new CandidatePlace("판교역",          37.3943, 127.1113),

            // 수도권 외곽 예시
            new CandidatePlace("천안역",          36.8100, 127.1460)
    );

    // 하버사인 공식으로 두 좌표 사이 거리(km)
    private static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    // 추천 결과 DTO
    private static class PlaceSuggestion {
        final String label;
        final Double recommendedLat;
        final Double recommendedLng;

        PlaceSuggestion(String label, Double recommendedLat, Double recommendedLng) {
            this.label = label;
            this.recommendedLat = recommendedLat;
            this.recommendedLng = recommendedLng;
        }
    }

    private PlaceSuggestion suggestPlace(List<Member> members) {
        double sumLat = 0.0;
        double sumLng = 0.0;
        int cnt = 0;

        // 텍스트 기반 다수결용 (좌표가 하나도 없을 때만 사용)
        Map<String, Integer> areaFreq = new HashMap<>();

        for (Member m : members) {
            // 1) 좌표 누적
            if (m.getDepartureLat() != null && m.getDepartureLng() != null) {
                sumLat += m.getDepartureLat();
                sumLng += m.getDepartureLng();
                cnt++;
            }

            // 2) 텍스트 (예: "부산", "염창역") 도 같이 모아둠
            if (m.getDepartureText() != null && !m.getDepartureText().isBlank()) {
                areaFreq.merge(m.getDepartureText(), 1, Integer::sum);
            }
        }

        // ===== 1. 좌표가 있는 경우 → 좌표 중심 + 후보역 스냅 =====
        if (cnt > 0) {
            double centerLat = sumLat / cnt;
            double centerLng = sumLng / cnt;

            CandidatePlace best = null;
            double bestDistKm = Double.MAX_VALUE;

            for (CandidatePlace cp : CANDIDATES) {
                double d = distanceKm(centerLat, centerLng, cp.lat, cp.lng);
                if (d < bestDistKm) {
                    bestDistKm = d;
                    best = cp;
                }
            }

            // threshold 없이 항상 가장 가까운 후보역으로 스냅
            // (부산 + 서울 섞여 있어도, 중간쯤에 있는 역(천안/수원 등) 하나로 고정)
            if (best != null) {
                return new PlaceSuggestion(
                        best.name + " 근처",
                        best.lat,
                        best.lng
                );
            }

            // 이론상 여기까지 오는 경우는 거의 없지만, 방어 코드
            return new PlaceSuggestion(
                    String.format("중간 지점(%.5f, %.5f)", centerLat, centerLng),
                    centerLat,
                    centerLng
            );
        }

        // ===== 2. 좌표가 전혀 없고 텍스트만 있는 경우 → 다수결 =====
        if (!areaFreq.isEmpty()) {
            String majority = areaFreq.entrySet().stream()
                    .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                    .map(Map.Entry::getKey)
                    .findFirst()
                    .orElse("선호지역 다수결 기준 추후 결정");

            // 좌표는 일단 서울 시청으로 기본값 세팅
            return new PlaceSuggestion(
                    majority + " 근처",
                    37.5665,
                    126.9780
            );
        }

        // ===== 3. 아무 정보도 없으면 null =====
        return null;
    }

    // ================== 기존 서비스 로직 ==================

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
        OverlapResult result = new OverlapResult();

        if (members.isEmpty()) {
            return result;
        }

        // Build timeline events
        class E {
            Instant t;
            int delta;

            E(Instant t, int d) { this.t = t; this.delta = d; }
        }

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

        // 서울·수도권·경기권 기준 추천 장소 계산
        PlaceSuggestion ps = suggestPlace(members);
        if (ps != null) {
            result.suggestedPlace = ps.label;         // 예: "강남역 근처"
            result.recommendedLat = ps.recommendedLat;
            result.recommendedLng = ps.recommendedLng;
        } else {
            result.suggestedPlace = "선호지역 다수결 기준 추후 결정";
            result.recommendedLat = null;
            result.recommendedLng = null;
        }

        // 필요하면 모임 이유 같은 것도 여기서 세팅
        // result.reason = group.getPurpose();

        return result;
    }

    public AvailabilityHeatmapResponse getHeatmap(GroupRoom group) {
        var members = memberRepo.findByGroupRoom(group);
        var res = new AvailabilityHeatmapResponse();
        res.totalParticipants = members.size();
        if (members.isEmpty()) return res;

        var slots = slotRepo.findByMemberIn(members);
        ZoneId ZONE = ZoneId.of("Asia/Seoul"); // 필요에 따라 바꿀 수 있음

        for (AvailabilitySlot s : slots) {
            ZonedDateTime cur = s.getStartUtc().atZone(ZONE);
            ZonedDateTime end = s.getEndUtc().atZone(ZONE);
            while (cur.isBefore(end)) {
                String dateKey = String.format(
                        "%04d-%02d-%02d",
                        cur.getYear(), cur.getMonthValue(), cur.getDayOfMonth()
                );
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
                ZonedDateTime zStart = s.getStartUtc()
                        .atZone(ZoneId.of("UTC")).withZoneSameInstant(zone);
                ZonedDateTime zEnd = s.getEndUtc()
                        .atZone(ZoneId.of("UTC")).withZoneSameInstant(zone);

                // end는 보통 exclusive로 처리, 1시간 단위로 카운팅
                for (ZonedDateTime t = zStart; t.isBefore(zEnd); t = t.plusHours(1)) {
                    String dateKey = t.toLocalDate().toString(); // YYYY-MM-DD
                    int hour = t.getHour();
                    dto.heatmap
                            .computeIfAbsent(dateKey, k -> new HashMap<>())
                            .merge(hour, 1, Integer::sum);
                }
            }
        }
        return dto;
    }
}
