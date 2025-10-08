package org.example.synctogetherback.repo;

import org.example.synctogetherback.model.AvailabilitySlot;
import org.example.synctogetherback.model.Member;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AvailabilitySlotRepository extends JpaRepository<AvailabilitySlot, Long> {
    List<AvailabilitySlot> findByMember(Member member);
    List<AvailabilitySlot> findByMemberOrderByStartUtcAsc(Member member);
    void deleteByMember(Member member);
    List<AvailabilitySlot> findByMemberIn(List<Member> members);


}
