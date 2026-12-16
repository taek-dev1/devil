package com.example.devil.room.domain;

import java.util.Objects;

public record RoomPlayer(
        String playerId,
        Long memberId,
        String displayName
) {
    public RoomPlayer {
        Objects.requireNonNull(playerId);
        Objects.requireNonNull(displayName);
    }

    public boolean isGuest() {
        return memberId == null;
    }
}