package com.example.devil.member.service;

import com.example.devil.member.entity.Member;
import com.example.devil.member.repository.MemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
@Transactional
public class MemberService {

    private final MemberRepository memberRepository;

    public MemberService(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    public Member registerOrUpdateGoogleMember(
            String googleSub,
            String email,
            String name,
            String profileImageUrl
    ) {
        validateRequired(googleSub, "googleSub");
        validateRequired(email, "email");
        validateRequired(name, "name");

        Instant loggedInAt = Instant.now();

        memberRepository.upsertGoogleMember(
                googleSub,
                email,
                name,
                profileImageUrl,
                loggedInAt
        );

        return memberRepository.findByGoogleSub(googleSub)
                .orElseThrow(() ->
                        new IllegalStateException("Member not found after upsert"));
    }

    private void validateRequired(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " is required");
        }
    }

    @Transactional(readOnly = true)
    public Optional<Member> findByGoogleSub(String googleSub) {
        return memberRepository.findByGoogleSub(googleSub);
    }
}