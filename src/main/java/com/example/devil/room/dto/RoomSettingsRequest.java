package com.example.devil.room.dto;

import com.example.devil.room.domain.RoomSettings;
import com.example.devil.room.domain.TurnTimeLimit;

public record RoomSettingsRequest(
        TurnTimeLimit turnTimeLimit,
        Boolean hintEnabled
) {
    public RoomSettings toDomain() {
        if (turnTimeLimit == null || hintEnabled == null) {
            throw new IllegalArgumentException("게임 설정이 필요합니다.");
        }

        return new RoomSettings(turnTimeLimit, hintEnabled);
    }
}