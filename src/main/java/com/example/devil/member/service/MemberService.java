package com.example.devil.member.service;

import com.example.devil.member.entity.Member;
import com.example.devil.member.repository.MemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
public class MemberService {
    private final MemberRepository memberRepository;

    public MemberService(MemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    /**
     * Registers or updates a member using profile data from a verified Google identity.
     */
    public Member registerOrUpdateGoogleMember(String googleSub, String email, String name, String profileImageUrl) {
        Member member = memberRepository.findByGoogleSub(googleSub).orElse(null);
        Instant loggedInAt = Instant.now();

        if (member == null) {
            Member newMember = new Member(googleSub, email, name, profileImageUrl);
            newMember.recordLogin(loggedInAt);
            return memberRepository.save(newMember);
        }

        member.updateProfile(email, name, profileImageUrl);
        member.recordLogin(loggedInAt);
        return member;
    }
}
