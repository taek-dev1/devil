package com.example.devil.auth.controller;

import com.example.devil.auth.dto.AuthMeResponse;
import com.example.devil.member.entity.Member;
import com.example.devil.member.service.MemberService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final MemberService memberService;

    public AuthController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping("/me")
    public AuthMeResponse me(
            @AuthenticationPrincipal OidcUser oidcUser
    ) {
        if (oidcUser == null) {
            return new AuthMeResponse(false, null, null, null);
        }

        Member member = memberService
                .findByGoogleSub(oidcUser.getSubject())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Member not found"
                ));

        return new AuthMeResponse(
                true,
                member.getId(),
                member.getName(),
                member.getProfileImageUrl()
        );
    }
}