package com.example.devil.room.dto;

import com.example.devil.room.domain.*;

import java.time.Instant;
import java.util.List;

public record RoomResponse(
        String roomId,
        String gameId,
        String roomName,
        RoomVisibility visibility,
        RoomStatus status,
        RoomSettings settings,
        List<RoomPlayerResponse> players,
        boolean host,
        boolean joined,
        String inviteCode,
        Instant createdAt
) {
    public static RoomResponse from(Room room, String playerId) {
        synchronized (room) {
            boolean host = room.getHostPlayerId().equals(playerId);

            List<RoomPlayerResponse> players =
                    room.getPlayers().stream()
                            .map(player -> new RoomPlayerResponse(
                                    player.displayName(),
                                    player.isGuest(),
                                    room.getHostPlayerId()
                                            .equals(player.playerId()),
                                    player.playerId().equals(playerId)
                            ))
                            .toList();

            return new RoomResponse(
                    room.getRoomId(),
                    room.getGameId(),
                    room.getRoomName(),
                    room.getVisibility(),
                    room.getStatus(),
                    room.getSettings(),
                    players,
                    host,
                    players.stream().anyMatch(RoomPlayerResponse::me),
                    host ? room.getInviteCode() : null,
                    room.getCreatedAt()
            );
        }
    }
}