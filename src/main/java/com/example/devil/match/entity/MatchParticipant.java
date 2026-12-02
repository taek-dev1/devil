package com.example.devil.match.entity;

import com.example.devil.match.type.MatchResult;
import com.example.devil.match.type.ParticipantType;
import com.example.devil.member.entity.Member;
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

import java.util.Objects;

@Entity
@Table(name = "match_participant")
public class MatchParticipant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "participant_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false, foreignKey = @ForeignKey(name = "fk_match_participant_match"))
    private GameMatch match;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", foreignKey = @ForeignKey(name = "fk_match_participant_member"))
    private Member member;

    @Enumerated(EnumType.STRING)
    @Column(name = "participant_type", nullable = false, length = 20)
    private ParticipantType participantType;

    @Enumerated(EnumType.STRING)
    @Column(name = "result", nullable = false, length = 20)
    private MatchResult result;

    @Column(name = "score")
    private Long score;

    @Column(name = "rank")
    private Integer rank;

    @Column(name = "elapsed_time_ms")
    private Long elapsedTimeMs;

    protected MatchParticipant() {
    }

    public MatchParticipant(GameMatch match, Member member, ParticipantType participantType, MatchResult result,
                            Long score, Integer rank, Long elapsedTimeMs) {
        this.match = Objects.requireNonNull(match);
        this.participantType = Objects.requireNonNull(participantType);
        this.result = Objects.requireNonNull(result);
        if ((participantType == ParticipantType.MEMBER) != (member != null)) {
            throw new IllegalArgumentException("A member is required only for MEMBER participants");
        }
        if (rank != null && rank < 1) {
            throw new IllegalArgumentException("Rank must be at least 1");
        }
        if (elapsedTimeMs != null && elapsedTimeMs < 0) {
            throw new IllegalArgumentException("Elapsed time must be non-negative");
        }
        this.member = member;
        this.score = score;
        this.rank = rank;
        this.elapsedTimeMs = elapsedTimeMs;
    }

    public Long getId() {
        return id;
    }

    public GameMatch getMatch() {
        return match;
    }

    public Member getMember() {
        return member;
    }

    public ParticipantType getParticipantType() {
        return participantType;
    }

    public MatchResult getResult() {
        return result;
    }

    public Long getScore() {
        return score;
    }

    public Integer getRank() {
        return rank;
    }

    public Long getElapsedTimeMs() {
        return elapsedTimeMs;
    }
}
