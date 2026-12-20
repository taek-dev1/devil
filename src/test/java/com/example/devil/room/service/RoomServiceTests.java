package com.example.devil.room.service;

import com.example.devil.room.domain.*;
import com.example.devil.room.repository.RoomRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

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

    private final RoomPlayer guest =
            new RoomPlayer("player-2", null, "게스트");

    private Room createPublicRoomForTest() {
        return service.createRoom(
                "blind-omok", "테스트 방", host,
                RoomVisibility.PUBLIC, settings
        );
    }

    @Test
    void 공개방에_입장할_수_있다() {
        Room room = createPublicRoomForTest();

        service.joinRoom(room.getRoomId(), guest, null);

        assertEquals(2, room.getPlayers().size());
        assertTrue(room.getPlayers().contains(guest));
    }

    @Test
    void 올바른_초대_코드로_비공개방에_입장할_수_있다() {
        Room room = service.createRoom(
                "blind-omok", "비공개방", host,
                RoomVisibility.PRIVATE, settings
        );

        service.joinRoom(
                room.getRoomId(), guest, room.getInviteCode()
        );

        assertEquals(2, room.getPlayers().size());
    }

    @Test
    void 잘못된_초대_코드로_입장할_수_없다() {
        Room room = service.createRoom(
                "blind-omok", "비공개방", host,
                RoomVisibility.PRIVATE, settings
        );

        assertThrows(IllegalArgumentException.class, () ->
                service.joinRoom(room.getRoomId(), guest, "WRONG")
        );

        assertThrows(IllegalArgumentException.class, () ->
                service.joinRoom(room.getRoomId(), guest, null)
        );

        assertEquals(1, room.getPlayers().size());
    }

    @Test
    void 동일한_플레이어는_중복_입장할_수_없다() {
        Room room = createPublicRoomForTest();

        assertThrows(IllegalStateException.class, () ->
                service.joinRoom(room.getRoomId(), host, null)
        );

        assertEquals(1, room.getPlayers().size());
    }

    @Test
    void 최대_인원을_초과하여_입장할_수_없다() {
        Room room = createPublicRoomForTest();

        RoomPlayer third =
                new RoomPlayer("player-3", null, "세 번째 플레이어");

        service.joinRoom(room.getRoomId(), guest, null);

        assertThrows(IllegalStateException.class, () ->
                service.joinRoom(room.getRoomId(), third, null)
        );

        assertEquals(2, room.getPlayers().size());
    }

    @Test
    void 일반_참여자는_퇴장할_수_있다() {
        Room room = createPublicRoomForTest();

        service.joinRoom(room.getRoomId(), guest, null);
        service.leaveRoom(room.getRoomId(), guest.playerId());

        assertEquals(1, room.getPlayers().size());
        assertFalse(room.getPlayers().contains(guest));
        assertTrue(repository.existsById(room.getRoomId()));
    }

    @Test
    void 참여하지_않은_플레이어는_퇴장할_수_없다() {
        Room room = createPublicRoomForTest();

        assertThrows(IllegalArgumentException.class, () ->
                service.leaveRoom(room.getRoomId(), guest.playerId())
        );

        assertEquals(1, room.getPlayers().size());
    }

    @Test
    void 방장이_퇴장하면_방이_삭제된다() {
        Room room = createPublicRoomForTest();

        service.joinRoom(room.getRoomId(), guest, null);
        service.leaveRoom(room.getRoomId(), host.playerId());

        assertFalse(repository.existsById(room.getRoomId()));

        assertThrows(IllegalArgumentException.class, () ->
                service.getRoom(room.getRoomId())
        );
    }

    @Test
    void 동시에_입장해도_최대_인원을_초과하지_않는다() throws Exception {
        Room room = createPublicRoomForTest();

        RoomPlayer third =
                new RoomPlayer("player-3", null, "세 번째 플레이어");

        CyclicBarrier barrier = new CyclicBarrier(2);

        try (var executor = Executors.newFixedThreadPool(2)) {
            Future<Boolean> first = executor.submit(() ->
                    tryJoin(room, guest, barrier)
            );

            Future<Boolean> second = executor.submit(() ->
                    tryJoin(room, third, barrier)
            );

            boolean firstJoined = first.get(10, TimeUnit.SECONDS);
            boolean secondJoined = second.get(10, TimeUnit.SECONDS);

            assertNotEquals(firstJoined, secondJoined);
            assertEquals(2, room.getPlayers().size());
        }
    }

    private boolean tryJoin(
            Room room,
            RoomPlayer player,
            CyclicBarrier barrier
    ) throws Exception {
        barrier.await(5, TimeUnit.SECONDS);

        try {
            service.joinRoom(room.getRoomId(), player, null);
            return true;
        } catch (IllegalStateException e) {
            assertEquals("대전방 인원이 가득 찼습니다.", e.getMessage());
            return false;
        }
    }

    @Test
    void 방장은_방_설정을_변경할_수_있다() {
        Room room = createPublicRoomForTest();

        RoomSettings newSettings =
                new RoomSettings(TurnTimeLimit.THIRTY_SECONDS, false);

        service.updateRoomSettings(
                room.getRoomId(), host.playerId(), newSettings
        );

        assertEquals(newSettings, room.getSettings());
    }

    @Test
    void 일반_참여자는_방_설정을_변경할_수_없다() {
        Room room = createPublicRoomForTest();

        service.joinRoom(room.getRoomId(), guest, null);

        assertThrows(IllegalArgumentException.class, () ->
                service.updateRoomSettings(
                        room.getRoomId(), guest.playerId(),
                        new RoomSettings(TurnTimeLimit.THIRTY_SECONDS, false)
                )
        );

        assertEquals(settings, room.getSettings());
    }

    @Test
    void 플레이어가_두_명이면_방장이_게임을_시작할_수_있다() {
        Room room = createPublicRoomForTest();

        service.joinRoom(room.getRoomId(), guest, null);
        service.startGame(room.getRoomId(), host.playerId());

        assertEquals(RoomStatus.PLAYING, room.getStatus());
    }

    @Test
    void 일반_참여자는_게임을_시작할_수_없다() {
        Room room = createPublicRoomForTest();

        service.joinRoom(room.getRoomId(), guest, null);

        assertThrows(IllegalArgumentException.class, () ->
                service.startGame(room.getRoomId(), guest.playerId())
        );

        assertEquals(RoomStatus.WAITING, room.getStatus());
    }

    @Test
    void 플레이어가_한_명이면_게임을_시작할_수_없다() {
        Room room = createPublicRoomForTest();

        assertThrows(IllegalStateException.class, () ->
                service.startGame(room.getRoomId(), host.playerId())
        );

        assertEquals(RoomStatus.WAITING, room.getStatus());
    }

    @Test
    void 이미_시작한_게임은_다시_시작할_수_없다() {
        Room room = createPublicRoomForTest();

        service.joinRoom(room.getRoomId(), guest, null);
        service.startGame(room.getRoomId(), host.playerId());

        assertThrows(IllegalStateException.class, () ->
                service.startGame(room.getRoomId(), host.playerId())
        );
    }

    @Test
    void 게임_시작_후에는_방_설정을_변경할_수_없다() {
        Room room = createPublicRoomForTest();

        service.joinRoom(room.getRoomId(), guest, null);
        service.startGame(room.getRoomId(), host.playerId());

        assertThrows(IllegalStateException.class, () ->
                service.updateRoomSettings(
                        room.getRoomId(), host.playerId(),
                        new RoomSettings(TurnTimeLimit.THIRTY_SECONDS, false)
                )
        );

        assertEquals(settings, room.getSettings());
    }

    @Test
    void 게임_진행_중에는_입장할_수_없다() {
        Room room = createPublicRoomForTest();

        RoomPlayer third =
                new RoomPlayer("player-3", null, "세 번째 플레이어");

        service.joinRoom(room.getRoomId(), guest, null);
        service.startGame(room.getRoomId(), host.playerId());

        IllegalStateException exception =
                assertThrows(IllegalStateException.class, () ->
                        service.joinRoom(room.getRoomId(), third, null)
                );

        assertEquals(
                "대기 중인 방에만 입장할 수 있습니다.",
                exception.getMessage()
        );
    }

    @Test
    void 게임_진행_중에는_일반_퇴장할_수_없다() {
        Room room = createPublicRoomForTest();

        service.joinRoom(room.getRoomId(), guest, null);
        service.startGame(room.getRoomId(), host.playerId());

        assertThrows(IllegalStateException.class, () ->
                service.leaveRoom(room.getRoomId(), guest.playerId())
        );

        assertThrows(IllegalStateException.class, () ->
                service.leaveRoom(room.getRoomId(), host.playerId())
        );

        assertEquals(2, room.getPlayers().size());
        assertTrue(repository.existsById(room.getRoomId()));
    }
}