package com.example.devil.room.domain;

import com.example.devil.room.exception.RoomExceptions;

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

    public synchronized void addPlayer(RoomPlayer player) {
        Objects.requireNonNull(player);

        if (status != RoomStatus.WAITING) {
            throw new RoomExceptions.Conflict("대기 중인 방에만 입장할 수 있습니다.");
        }

        if (players.stream().anyMatch(p ->
                p.playerId().equals(player.playerId()))) {
            throw new RoomExceptions.Conflict("이미 참여 중인 플레이어입니다.");
        }

        if (players.size() >= 2) {
            throw new RoomExceptions.Conflict("대전방 인원이 가득 찼습니다.");
        }

        players.add(player);
    }

    public synchronized void removePlayer(String playerId) {
        if (status != RoomStatus.WAITING) {
            throw new RoomExceptions.Conflict("대기 중인 방에서만 퇴장할 수 있습니다.");
        }

        if (hostPlayerId.equals(playerId)) {
            throw new RoomExceptions.Conflict("방장은 일반 퇴장 처리를 할 수 없습니다.");
        }

        boolean removed = players.removeIf(
                player -> player.playerId().equals(playerId)
        );

        if (!removed) {
            throw new RoomExceptions.Forbidden("참여 중인 플레이어가 아닙니다.");
        }
    }

    public synchronized void updateSettings(
            String playerId,
            RoomSettings newSettings
    ) {
        if (!hostPlayerId.equals(playerId)) {
            throw new RoomExceptions.Forbidden("방장만 설정을 변경할 수 있습니다.");
        }

        if (status != RoomStatus.WAITING) {
            throw new RoomExceptions.Conflict("대기 중인 방에서만 설정을 변경할 수 있습니다.");
        }

        this.settings = Objects.requireNonNull(newSettings);
    }

    public synchronized void startGame(String playerId) {
        if (!hostPlayerId.equals(playerId)) {
            throw new RoomExceptions.Forbidden("방장만 게임을 시작할 수 있습니다.");
        }

        if (status != RoomStatus.WAITING) {
            throw new RoomExceptions.Conflict("대기 중인 방에서만 게임을 시작할 수 있습니다.");
        }

        if (players.size() != 2) {
            throw new RoomExceptions.Conflict("플레이어가 2명이어야 게임을 시작할 수 있습니다.");
        }

        this.status = RoomStatus.PLAYING;
    }

    public synchronized List<RoomPlayer> getPlayers() {
        return List.copyOf(players);
    }

    public synchronized RoomStatus getStatus() {
        return status;
    }

    public synchronized RoomSettings getSettings() {
        return settings;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}