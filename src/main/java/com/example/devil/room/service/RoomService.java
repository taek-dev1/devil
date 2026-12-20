package com.example.devil.room.service;

import com.example.devil.room.domain.*;
import com.example.devil.room.repository.RoomRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class RoomService {

    private final RoomRepository roomRepository;

    public RoomService(RoomRepository roomRepository) {
        this.roomRepository = roomRepository;
    }

    public Room createRoom(
            String gameId,
            String roomName,
            RoomPlayer host,
            RoomVisibility visibility,
            RoomSettings settings
    ) {
        // 1. 입력값 검증 (이번에 추가)
        if (gameId == null || gameId.isBlank()) {
            throw new IllegalArgumentException("게임 ID가 필요합니다.");
        }

        if (roomName == null || roomName.isBlank()) {
            throw new IllegalArgumentException("방 이름이 필요합니다.");
        }

        // 2. 초대 코드 생성
        String inviteCode = null;

        if (visibility == RoomVisibility.PRIVATE) {
            inviteCode = UUID.randomUUID()
                    .toString()
                    .substring(0, 8)
                    .toUpperCase();
        }

        // 3. 대전방 객체 생성
        Room room = new Room(
                gameId,
                roomName,
                host,
                visibility,
                inviteCode,
                settings
        );

        // 4. 대전방 저장 및 반환
        return roomRepository.save(room);
    }

    public List<Room> getRooms(String gameId) {
        return roomRepository.findAll()
                .stream()
                .filter(room -> room.getGameId().equals(gameId))
                .filter(room -> room.getVisibility() == RoomVisibility.PUBLIC)
                .toList();
    }

    public Room getRoom(String roomId) {
        return roomRepository.findById(roomId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "존재하지 않는 대전방입니다."
                ));
    }

    public synchronized Room joinRoom(
            String roomId,
            RoomPlayer player,
            String inviteCode
    ) {
        Room room = getRoom(roomId);

        if (room.getVisibility() == RoomVisibility.PRIVATE) {
            if (!room.getInviteCode().equalsIgnoreCase(inviteCode)) {
                throw new IllegalArgumentException("초대 코드가 일치하지 않습니다.");
            }
        }

        room.addPlayer(player);

        return room;
    }

    public synchronized void leaveRoom(
            String roomId,
            String playerId
    ) {
        Room room = getRoom(roomId);

        if (room.getStatus() != RoomStatus.WAITING) {
            throw new IllegalStateException("대기 중인 방에서만 퇴장할 수 있습니다.");
        }

        if (room.getHostPlayerId().equals(playerId)) {
            roomRepository.deleteById(roomId);
            return;
        }

        room.removePlayer(playerId);
    }

    public synchronized Room updateRoomSettings(
            String roomId,
            String playerId,
            RoomSettings newSettings
    ) {
        Room room = getRoom(roomId);

        room.updateSettings(playerId, newSettings);

        return room;
    }

    public synchronized Room startGame(
            String roomId,
            String playerId
    ) {
        Room room = getRoom(roomId);

        room.startGame(playerId);

        return room;
    }
}