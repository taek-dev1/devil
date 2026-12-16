package com.example.devil.room.domain;

import java.util.Objects;

public record RoomSettings(
        TurnTimeLimit turnTimeLimit,
        boolean hintEnabled
) {
    public RoomSettings {
        Objects.requireNonNull(turnTimeLimit);
    }
}