package com.example.devil.match.repository;

import com.example.devil.match.entity.GameMatch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GameMatchRepository extends JpaRepository<GameMatch, Long> {
    List<GameMatch> findByGame_Id(Long gameId);
}
