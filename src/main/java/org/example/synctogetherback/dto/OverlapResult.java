package org.example.synctogetherback.dto;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class OverlapResult {
    public static class Interval {
        public Instant startUtc;
        public Instant endUtc;
    }

    // 공통 가능한 구간
    public List<Interval> commonSlots = new ArrayList<>();

    // 추천 장소 이름 (예: "강남역 근처")
    public String suggestedPlace;

    // 프론트에서 지도 가운데 찍을 좌표
    public Double recommendedLat;
    public Double recommendedLng;

    // 나중에 모임 이유 같은 설명 넣고 싶으면
    public String reason;
}
