package org.example.synctogetherback.repo;

import org.example.synctogetherback.model.GroupRoom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface GroupRoomRepository extends JpaRepository<GroupRoom, Long> {
    Optional<GroupRoom> findByNameAndInviteCode(String name, String inviteCode);
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from GroupRoom g where g.responseDeadlineUtc <= :cutoff")
    int deleteExpired(@Param("cutoff") Instant cutoff);
}
