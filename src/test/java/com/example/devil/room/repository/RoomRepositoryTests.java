package com.example.devil.room.repository;

import com.example.devil.room.domain.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RoomRepositoryTests {

    private final RoomRepository repository = new RoomRepository();

    @Test
    void 방을_저장하고_조회할_수_있다() {
        Room room = createRoom();

        repository.save(room);

        assertEquals(
                room,
                repository.findById(room.getRoomId()).orElseThrow()
        );
    }

    @Test
    void 전체_방_목록을_조회할_수_있다() {
        Room first = createRoom();
        Room second = createRoom();

        repository.save(first);
        repository.save(second);

        assertEquals(2, repository.findAll().size());
        assertTrue(repository.findAll().contains(first));
        assertTrue(repository.findAll().contains(second));
    }

    @Test
    void 방의_존재_여부를_확인할_수_있다() {
        Room room = createRoom();

        assertFalse(repository.existsById(room.getRoomId()));

        repository.save(room);

        assertTrue(repository.existsById(room.getRoomId()));
    }

    @Test
    void 방을_삭제할_수_있다() {
        Room room = createRoom();

        repository.save(room);
        repository.deleteById(room.getRoomId());

        assertFalse(repository.existsById(room.getRoomId()));
        assertTrue(repository.findById(room.getRoomId()).isEmpty());
    }

    @Test
    void 존재하지_않는_방을_조회하면_빈_Optional을_반환한다() {
        assertTrue(repository.findById("unknown").isEmpty());
    }

    @Test
    void 외부에서_방_목록을_수정할_수_없다() {
        repository.save(createRoom());

        assertThrows(UnsupportedOperationException.class, () ->
                repository.findAll().clear()
        );

        assertEquals(1, repository.findAll().size());
    }

    private Room createRoom() {
        return new Room(
                "blind-omok",
                "테스트 방",
                new RoomPlayer("player-1", 1L, "방장"),
                RoomVisibility.PUBLIC,
                null,
                new RoomSettings(TurnTimeLimit.THIRTY_SECONDS, true)
        );
    }
}