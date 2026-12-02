package com.example.devil.match.repository;

import com.example.devil.match.entity.MatchParticipant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MatchParticipantRepository extends JpaRepository<MatchParticipant, Long> {
    List<MatchParticipant> findByMatch_Id(Long matchId);

    List<MatchParticipant> findByMember_Id(Long memberId);
}
