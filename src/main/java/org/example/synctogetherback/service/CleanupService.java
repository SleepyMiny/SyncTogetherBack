package org.example.synctogetherback.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.example.synctogetherback.repo.GroupRoomRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class CleanupService {
    private final GroupRoomRepository groupRoomRepository;

    @Value("${app.cleanup.graceDays:7}")
    private int graceDays;

    // 매시간 0분에 실행. (원하면 더 자주/덜 자주로 조절)
    @Transactional
    @Scheduled(cron = "0 0 * * * *")
    public void purgeExpiredGroups() {
        Instant cutoff = Instant.now().minus(graceDays, ChronoUnit.DAYS);
        int deleted = groupRoomRepository.deleteExpired(cutoff);
    }
}
