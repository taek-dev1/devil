package com.example.devil.room.service;

import com.example.devil.member.entity.Member;
import com.example.devil.member.service.MemberService;
import com.example.devil.room.domain.RoomPlayer;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RoomPlayerResolverTests {

    private final MemberService memberService =
            mock(MemberService.class);

    private final RoomPlayerResolver resolver =
            new RoomPlayerResolver(memberService);

    @Test
    void 비회원은_동일한_세션에서_동일한_ID를_사용한다() {
        MockHttpSession firstSession = new MockHttpSession();
        MockHttpSession secondSession = new MockHttpSession();

        RoomPlayer first = resolver.resolve(null, firstSession);
        RoomPlayer second = resolver.resolve(null, firstSession);
        RoomPlayer third = resolver.resolve(null, secondSession);

        assertTrue(first.isGuest());
        assertEquals(first.playerId(), second.playerId());
        assertNotEquals(first.playerId(), third.playerId());
        assertNotEquals(firstSession.getId(), first.playerId());
    }

    @Test
    void 회원은_DB에_저장된_회원_정보를_사용한다() {
        OidcUser oidcUser = mock(OidcUser.class);
        Member member = mock(Member.class);

        when(oidcUser.getSubject()).thenReturn("google-sub");
        when(member.getId()).thenReturn(1L);
        when(member.getName()).thenReturn("테스트 회원");

        when(memberService.findByGoogleSub("google-sub"))
                .thenReturn(Optional.of(member));

        RoomPlayer player = resolver.resolve(
                oidcUser, new MockHttpSession()
        );

        assertEquals("member-1", player.playerId());
        assertEquals(1L, player.memberId());
        assertEquals("테스트 회원", player.displayName());
        assertFalse(player.isGuest());
    }
}