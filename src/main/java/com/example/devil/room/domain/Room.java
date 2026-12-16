package com.example.devil.room.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Room {

    private final String roomId;
    private final String gameId;
    private final String roomName;
    private final String hostPlayerId;
    private final RoomVisibility visibility;
    private final String inviteCode;
    private final List<RoomPlayer> players;
    private final Instant createdAt;

    private RoomStatus status;
    private RoomSettings settings;

    public Room(
            String gameId,
            String roomName,
            RoomPlayer host,
            RoomVisibility visibility,
            String inviteCode,
            RoomSettings settings
    ) {
        this.roomId = UUID.randomUUID().toString();
        this.gameId = Objects.requireNonNull(gameId);
        this.roomName = Objects.requireNonNull(roomName);
        this.hostPlayerId = Objects.requireNonNull(host).playerId();
        this.visibility = Objects.requireNonNull(visibility);
        this.settings = Objects.requireNonNull(settings);

        if (visibility == RoomVisibility.PRIVATE
                && (inviteCode == null || inviteCode.isBlank())) {
            throw new IllegalArgumentException("비공개방은 초대 코드가 필요합니다.");
        }

        this.inviteCode = visibility == RoomVisibility.PRIVATE
                ? inviteCode
                : null;

        this.players = new ArrayList<>();
        this.players.add(host);

        this.status = RoomStatus.WAITING;
        this.createdAt = Instant.now();
    }

    public String getRoomId() {
        return roomId;
    }

    public String getGameId() {
        return gameId;
    }

    public String getRoomName() {
        return roomName;
    }

    public String getHostPlayerId() {
        return hostPlayerId;
    }

    public RoomVisibility getVisibility() {
        return visibility;
    }

    public String getInviteCode() {
        return inviteCode;
    }

    public List<RoomPlayer> getPlayers() {
        return List.copyOf(players);
    }

    public RoomStatus getStatus() {
        return status;
    }

    public RoomSettings getSettings() {
        return settings;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}