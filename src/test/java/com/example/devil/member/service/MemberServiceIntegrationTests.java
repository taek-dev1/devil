package com.example.devil.member.service;

import com.example.devil.member.entity.Member;
import com.example.devil.member.repository.MemberRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class MemberServiceIntegrationTests {
    private final MemberService memberService;
    private final MemberRepository memberRepository;
    private final EntityManager entityManager;

    @Autowired
    MemberServiceIntegrationTests(MemberService memberService, MemberRepository memberRepository,
                                  EntityManager entityManager) {
        this.memberService = memberService;
        this.memberRepository = memberRepository;
        this.entityManager = entityManager;
    }

    @Test
    void registersNewMemberAndRecordsFirstLogin() {
        String googleSub = "test-" + UUID.randomUUID();
        String profileImageUrl = "https://example.test/avatar.png";

        Instant beforeLogin = Instant.now();
        Member member = memberService.registerOrUpdateGoogleMember(
                googleSub, "new@example.test", "New Member", profileImageUrl);
        Instant afterLogin = Instant.now();
        entityManager.flush();
        entityManager.clear();

        Member saved = memberRepository.findByGoogleSub(googleSub).orElseThrow();
        assertNotNull(saved.getId());
        assertEquals(member.getId(), saved.getId());
        assertEquals("new@example.test", saved.getEmail());
        assertEquals("New Member", saved.getName());
        assertEquals(profileImageUrl, saved.getProfileImageUrl());
        assertLoginTime(saved.getLastLoginAt(), beforeLogin, afterLogin);
    }

    @Test
    void updatesExistingMemberWithSameGoogleSubjectAndRecordsNewLogin() {
        String googleSub = "test-" + UUID.randomUUID();
        Instant previousLogin = Instant.parse("2026-01-15T12:00:00Z");
        Member existing = new Member(googleSub, "old@example.test", "Old Name", "https://example.test/old.png");
        existing.recordLogin(previousLogin);
        memberRepository.saveAndFlush(existing);
        entityManager.clear();

        Instant beforeLogin = Instant.now();
        Member member = memberService.registerOrUpdateGoogleMember(
                googleSub, "updated@example.test", "New Name", null);
        Instant afterLogin = Instant.now();
        entityManager.flush();
        entityManager.clear();

        Member updated = memberRepository.findByGoogleSub(googleSub).orElseThrow();
        assertEquals(existing.getId(), member.getId());
        assertEquals(existing.getId(), updated.getId());
        assertEquals("updated@example.test", updated.getEmail());
        assertEquals("New Name", updated.getName());
        assertNull(updated.getProfileImageUrl());
        assertLoginTime(updated.getLastLoginAt(), beforeLogin, afterLogin);
        assertTrue(updated.getLastLoginAt().isAfter(previousLogin));
    }

    private static void assertLoginTime(Instant loginAt, Instant beforeLogin, Instant afterLogin) {
        assertNotNull(loginAt);
        // PostgreSQL stores timestamps with microsecond precision.
        assertTrue(!loginAt.isBefore(beforeLogin.minusNanos(1_000)) && !loginAt.isAfter(afterLogin.plusNanos(1_000)));
    }
}
