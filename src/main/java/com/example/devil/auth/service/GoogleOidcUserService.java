package com.example.devil.auth.service;

import com.example.devil.member.service.MemberService;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;

@Service
public class GoogleOidcUserService extends OidcUserService {

    private final MemberService memberService;

    public GoogleOidcUserService(MemberService memberService) {
        this.memberService = memberService;
    }

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest)
            throws OAuth2AuthenticationException {

        OidcUser oidcUser = super.loadUser(userRequest);

        String googleSub = oidcUser.getSubject();
        String email = oidcUser.getEmail();
        String name = oidcUser.getFullName();
        String profileImageUrl = oidcUser.getPicture();

        if (isBlank(googleSub) || isBlank(email) || isBlank(name)) {
            throw new OAuth2AuthenticationException(
                    new OAuth2Error("invalid_user_info"),
                    "Required Google user information is missing"
            );
        }

        memberService.registerOrUpdateGoogleMember(
                googleSub,
                email,
                name,
                profileImageUrl
        );

        return oidcUser;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}