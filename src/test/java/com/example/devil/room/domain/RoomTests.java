package com.example.devil.room.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RoomTests {

    private final RoomPlayer host =
            new RoomPlayer("player-1", 1L, "테스트 방장");

    private final RoomSettings settings =
            new RoomSettings(TurnTimeLimit.THIRTY_SECONDS, true);

    @Test
    void 방_생성_시_기본_정보가_정상적으로_설정된다() {
        Room room = new Room(
                "blind-omok",
                "테스트 방",
                host,
                RoomVisibility.PRIVATE,
                "ABC123",
                settings
        );

        assertNotNull(room.getRoomId());
        assertEquals("blind-omok", room.getGameId());
        assertEquals("테스트 방", room.getRoomName());
        assertEquals(host.playerId(), room.getHostPlayerId());
        assertEquals(RoomVisibility.PRIVATE, room.getVisibility());
        assertEquals("ABC123", room.getInviteCode());
        assertEquals(RoomStatus.WAITING, room.getStatus());
        assertEquals(settings, room.getSettings());
        assertNotNull(room.getCreatedAt());
        assertEquals(1, room.getPlayers().size());
        assertEquals(host, room.getPlayers().getFirst());
    }

    @Test
    void 생성된_방의_ID는_서로_다르다() {
        Room first = createPublicRoom();
        Room second = createPublicRoom();

        assertNotEquals(first.getRoomId(), second.getRoomId());
    }

    @Test
    void 비공개방은_초대_코드가_필수다() {
        assertThrows(IllegalArgumentException.class, () ->
                new Room(
                        "blind-omok",
                        "테스트 방",
                        host,
                        RoomVisibility.PRIVATE,
                        null,
                        settings
                )
        );
    }

    @Test
    void 공개방은_초대_코드를_저장하지_않는다() {
        Room room = createPublicRoom();

        assertNull(room.getInviteCode());
    }

    @Test
    void 외부에서_참가자_목록을_수정할_수_없다() {
        Room room = createPublicRoom();

        assertThrows(UnsupportedOperationException.class, () ->
                room.getPlayers().clear()
        );

        assertEquals(1, room.getPlayers().size());
    }

    @Test
    void 회원과_비회원을_구분할_수_있다() {
        RoomPlayer guest =
                new RoomPlayer("player-2", null, "게스트");

        assertFalse(host.isGuest());
        assertTrue(guest.isGuest());
    }

    private Room createPublicRoom() {
        return new Room(
                "blind-omok",
                "테스트 방",
                host,
                RoomVisibility.PUBLIC,
                null,
                settings
        );
    }
}