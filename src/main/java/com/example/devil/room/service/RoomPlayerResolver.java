package com.example.devil.room.service;

import com.example.devil.member.entity.Member;
import com.example.devil.member.service.MemberService;
import com.example.devil.room.domain.RoomPlayer;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.HexFormat;

@Service
public class RoomPlayerResolver {

    private final MemberService memberService;
    private final SecretKeySpec guestKey;

    public RoomPlayerResolver(MemberService memberService) {
        this.memberService = memberService;

        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        this.guestKey = new SecretKeySpec(key, "HmacSHA256");
    }

    public RoomPlayer resolve(
            OidcUser oidcUser,
            HttpSession session
    ) {
        if (oidcUser != null) {
            Member member = memberService
                    .findByGoogleSub(oidcUser.getSubject())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.UNAUTHORIZED,
                            "Member not found"
                    ));

            return new RoomPlayer(
                    "member-" + member.getId(),
                    member.getId(),
                    member.getName()
            );
        }

        String guestId = createGuestId(session);

        return new RoomPlayer(
                "guest-" + guestId,
                null,
                "게스트-" + guestId.substring(0, 6)
        );
    }

    private String createGuestId(HttpSession session) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(guestKey);

            return HexFormat.of().formatHex(
                    mac.doFinal(
                            session.getId()
                                    .getBytes(StandardCharsets.UTF_8)
                    )
            );
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(
                    "비회원 ID 생성에 실패했습니다.", e
            );
        }
    }
}