package org.example.synctogetherback.repo;

import org.example.synctogetherback.model.GroupRoom;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface GroupRoomRepository extends JpaRepository<GroupRoom, Long> {
    Optional<GroupRoom> findByNameAndInviteCode(String name, String inviteCode);
}
