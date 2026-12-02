package com.example.devil.persistence;

import com.example.devil.game.entity.Game;
import com.example.devil.game.repository.GameRepository;
import com.example.devil.match.entity.GameMatch;
import com.example.devil.match.entity.MatchParticipant;
import com.example.devil.match.repository.GameMatchRepository;
import com.example.devil.match.repository.MatchParticipantRepository;
import com.example.devil.match.type.EndReason;
import com.example.devil.match.type.MatchResult;
import com.example.devil.match.type.ParticipantType;
import com.example.devil.match.type.PlayMode;
import com.example.devil.member.entity.Member;
import com.example.devil.member.repository.MemberRepository;
import jakarta.persistence.EntityManager;
import org.hibernate.Hibernate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class JpaRepositoryIntegrationTests {

    private final GameRepository games;
    private final MemberRepository members;
    private final GameMatchRepository matches;
    private final MatchParticipantRepository participants;
    private final EntityManager entityManager;

    @Autowired
    JpaRepositoryIntegrationTests(GameRepository games, MemberRepository members, GameMatchRepository matches,
                                  MatchParticipantRepository participants, EntityManager entityManager) {
        this.games = games;
        this.members = members;
        this.matches = matches;
        this.participants = participants;
        this.entityManager = entityManager;
    }

    @Test
    void findsTheGameSeededByFlyway() {
        Game game = blindOmok();

        assertNotNull(game.getId());
        assertEquals("블라인드 오목", game.getName());
        assertEquals(1, game.getDisplayOrder());
        assertTrue(game.isActive());
        assertNull(game.getThumbnailUrl());
        assertNotNull(game.getCreatedAt());
        assertNotNull(game.getUpdatedAt());
    }

    @Test
    void savesAndFindsAMemberByGoogleSubject() {
        String subject = "test-" + UUID.randomUUID();
        Member inserted = members.saveAndFlush(new Member(subject, "sample@example.test", "회원", null));
        entityManager.clear();

        Member found = members.findByGoogleSub(subject).orElseThrow();
        assertEquals(inserted.getId(), found.getId());
        assertEquals("sample@example.test", found.getEmail());
        assertNull(found.getProfileImageUrl());
        assertNull(found.getLastLoginAt());
        Instant createdAt = found.getCreatedAt();
        Instant updatedAt = found.getUpdatedAt();
        assertNotNull(createdAt);
        assertNotNull(updatedAt);

        String profileUrl = "https://example.test/" + "a".repeat(300);
        Instant loginAt = Instant.parse("2026-01-15T12:00:00Z");
        found.updateProfile("updated@example.test", "새 이름", profileUrl);
        found.recordLogin(loginAt);
        members.flush();
        entityManager.clear();

        Member updated = members.findById(found.getId()).orElseThrow();
        assertEquals("updated@example.test", updated.getEmail());
        assertEquals("새 이름", updated.getName());
        assertEquals(profileUrl, updated.getProfileImageUrl());
        assertEquals(loginAt, updated.getLastLoginAt());
        assertEquals(createdAt, updated.getCreatedAt());
        assertFalse(updated.getUpdatedAt().isBefore(updatedAt));
    }

    @Test
    void savesAndFindsMatchesAndParticipantsWithNullableFields() {
        Game game = blindOmok();
        Member member = members.save(new Member("test-" + UUID.randomUUID(), "player@example.test", "참가자", null));
        Instant start = Instant.parse("2026-01-15T12:00:00Z");
        Instant end = start.plusSeconds(30);
        GameMatch aiMatch = matches.save(new GameMatch(game, PlayMode.AI, "medium", start, end, EndReason.NORMAL));
        GameMatch singleMatch = matches.save(new GameMatch(game, PlayMode.SINGLE, null, start, end, EndReason.NORMAL));
        MatchParticipant player = new MatchParticipant(aiMatch, member, ParticipantType.MEMBER, MatchResult.WIN, 120L, 1, 25_000L);
        MatchParticipant opponent = new MatchParticipant(aiMatch, null, ParticipantType.AI, MatchResult.LOSE, null, null, null);
        MatchParticipant guest = new MatchParticipant(singleMatch, null, ParticipantType.GUEST, MatchResult.COMPLETED, null, null, null);
        participants.saveAllAndFlush(List.of(player, opponent, guest));
        entityManager.clear();

        GameMatch loadedMatch = matches.findByGame_Id(game.getId()).stream()
                .filter(match -> match.getId().equals(aiMatch.getId()))
                .findFirst()
                .orElseThrow();
        assertFalse(Hibernate.isInitialized(loadedMatch.getGame()));
        assertEquals(game.getGameCode(), loadedMatch.getGame().getGameCode());
        assertEquals(PlayMode.AI, loadedMatch.getPlayMode());
        assertEquals("medium", loadedMatch.getDifficulty());
        assertEquals(start, loadedMatch.getStartedAt());
        assertEquals(end, loadedMatch.getEndedAt());
        assertEquals(EndReason.NORMAL, loadedMatch.getEndReason());
        assertNull(matches.findById(singleMatch.getId()).orElseThrow().getDifficulty());

        MatchParticipant loadedPlayer = participants.findByMember_Id(member.getId()).getFirst();
        assertEquals(player.getId(), loadedPlayer.getId());
        assertFalse(Hibernate.isInitialized(loadedPlayer.getMember()));
        assertEquals(member.getGoogleSub(), loadedPlayer.getMember().getGoogleSub());
        assertEquals(aiMatch.getId(), loadedPlayer.getMatch().getId());
        assertEquals(ParticipantType.MEMBER, loadedPlayer.getParticipantType());
        assertEquals(MatchResult.WIN, loadedPlayer.getResult());
        assertEquals(120L, loadedPlayer.getScore());
        assertEquals(1, loadedPlayer.getRank());
        assertEquals(25_000L, loadedPlayer.getElapsedTimeMs());

        List<MatchParticipant> aiParticipants = participants.findByMatch_Id(aiMatch.getId());
        assertEquals(2, aiParticipants.size());
        MatchParticipant loadedOpponent = aiParticipants.stream()
                .filter(participant -> participant.getParticipantType() == ParticipantType.AI)
                .findFirst()
                .orElseThrow();
        assertEquals(MatchResult.LOSE, loadedOpponent.getResult());
        assertNull(loadedOpponent.getMember());
        assertNull(loadedOpponent.getScore());
        assertNull(loadedOpponent.getRank());
        assertNull(loadedOpponent.getElapsedTimeMs());

        MatchParticipant loadedGuest = participants.findByMatch_Id(singleMatch.getId()).getFirst();
        assertEquals(ParticipantType.GUEST, loadedGuest.getParticipantType());
        assertEquals(MatchResult.COMPLETED, loadedGuest.getResult());
        assertNull(loadedGuest.getMember());
    }

    @Test
    void rejectsParticipantTypesThatDoNotMatchMemberPresence() {
        Instant now = Instant.now();
        GameMatch match = new GameMatch(blindOmok(), PlayMode.PVP, null, now, now, EndReason.NORMAL);
        Member member = new Member("test-" + UUID.randomUUID(), "player@example.test", "참가자", null);

        assertThrows(IllegalArgumentException.class, () ->
                new MatchParticipant(match, null, ParticipantType.MEMBER, MatchResult.DRAW, null, null, null));
        assertThrows(IllegalArgumentException.class, () ->
                new MatchParticipant(match, member, ParticipantType.GUEST, MatchResult.DRAW, null, null, null));
        assertThrows(IllegalArgumentException.class, () ->
                new MatchParticipant(match, member, ParticipantType.AI, MatchResult.DRAW, null, null, null));
    }

    private Game blindOmok() {
        return games.findByGameCode("blind-omok").orElseThrow();
    }
}
