package com.example.devil.room.service;

import com.example.devil.room.domain.*;
import com.example.devil.room.repository.RoomRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RoomServiceTests {

    private final RoomRepository repository = new RoomRepository();
    private final RoomService service = new RoomService(repository);

    private final RoomPlayer host =
            new RoomPlayer("player-1", 1L, "테스트 방장");

    private final RoomSettings settings =
            new RoomSettings(TurnTimeLimit.THIRTY_SECONDS, true);

    @Test
    void 공개방을_생성하고_저장할_수_있다() {
        Room room = service.createRoom(
                "blind-omok", "테스트 방", host,
                RoomVisibility.PUBLIC, settings
        );

        assertNotNull(room.getRoomId());
        assertNull(room.getInviteCode());
        assertTrue(repository.existsById(room.getRoomId()));
        assertEquals(host.playerId(), room.getHostPlayerId());
    }

    @Test
    void 비공개방은_초대_코드가_자동으로_생성된다() {
        Room room = service.createRoom(
                "blind-omok", "비공개방", host,
                RoomVisibility.PRIVATE, settings
        );

        assertNotNull(room.getInviteCode());
        assertTrue(room.getInviteCode().matches("[0-9A-F]{8}"));
        assertTrue(repository.existsById(room.getRoomId()));
    }

    @Test
    void 게임_ID가_비어있으면_방을_생성할_수_없다() {
        for (String gameId : new String[]{null, "", "   "}) {
            assertThrows(IllegalArgumentException.class, () ->
                    service.createRoom(
                            gameId, "테스트 방", host,
                            RoomVisibility.PUBLIC, settings
                    )
            );
        }

        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void 방_이름이_비어있으면_방을_생성할_수_없다() {
        for (String roomName : new String[]{null, "", "   "}) {
            assertThrows(IllegalArgumentException.class, () ->
                    service.createRoom(
                            "blind-omok", roomName, host,
                            RoomVisibility.PUBLIC, settings
                    )
            );
        }

        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void 선택한_게임의_방만_조회할_수_있다() {
        Room omokRoom = service.createRoom(
                "blind-omok", "오목 방", host,
                RoomVisibility.PUBLIC, settings
        );

        service.createRoom(
                "hidden-word", "히든워드 방", host,
                RoomVisibility.PUBLIC, settings
        );

        List<Room> rooms = service.getRooms("blind-omok");

        assertEquals(1, rooms.size());
        assertTrue(rooms.contains(omokRoom));
    }

    @Test
    void 비공개방은_방_목록에_포함되지_않는다() {
        Room publicRoom = service.createRoom(
                "blind-omok", "공개방", host,
                RoomVisibility.PUBLIC, settings
        );

        Room privateRoom = service.createRoom(
                "blind-omok", "비공개방", host,
                RoomVisibility.PRIVATE, settings
        );

        List<Room> rooms = service.getRooms("blind-omok");

        assertEquals(1, rooms.size());
        assertTrue(rooms.contains(publicRoom));
        assertFalse(rooms.contains(privateRoom));
    }

    @Test
    void 특정_방을_조회할_수_있다() {
        Room room = service.createRoom(
                "blind-omok", "테스트 방", host,
                RoomVisibility.PUBLIC, settings
        );

        assertEquals(room, service.getRoom(room.getRoomId()));
    }

    @Test
    void 존재하지_않는_방을_조회하면_예외가_발생한다() {
        assertThrows(IllegalArgumentException.class, () ->
                service.getRoom("unknown")
        );
    }
}