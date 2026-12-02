package com.example.devil.match.entity;

import com.example.devil.game.entity.Game;
import com.example.devil.match.type.EndReason;
import com.example.devil.match.type.PlayMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "game_match")
public class GameMatch {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "match_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "game_id", nullable = false, foreignKey = @ForeignKey(name = "fk_game_match_game"))
    private Game game;

    @Enumerated(EnumType.STRING)
    @Column(name = "play_mode", nullable = false, length = 20)
    private PlayMode playMode;

    @Column(name = "difficulty", length = 20)
    private String difficulty;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at", nullable = false)
    private Instant endedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "end_reason", nullable = false, length = 30)
    private EndReason endReason;

    protected GameMatch() {
    }

    public GameMatch(Game game, PlayMode playMode, String difficulty, Instant startedAt, Instant endedAt, EndReason endReason) {
        this.game = Objects.requireNonNull(game);
        this.playMode = Objects.requireNonNull(playMode);
        this.difficulty = difficulty;
        this.startedAt = Objects.requireNonNull(startedAt);
        this.endedAt = Objects.requireNonNull(endedAt);
        this.endReason = Objects.requireNonNull(endReason);
        if (endedAt.isBefore(startedAt)) {
            throw new IllegalArgumentException("Match end time must not precede its start time");
        }
    }

    public Long getId() {
        return id;
    }

    public Game getGame() {
        return game;
    }

    public PlayMode getPlayMode() {
        return playMode;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getEndedAt() {
        return endedAt;
    }

    public EndReason getEndReason() {
        return endReason;
    }
}
