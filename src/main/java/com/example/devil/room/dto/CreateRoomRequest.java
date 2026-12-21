package com.example.devil.room.dto;

import com.example.devil.room.domain.RoomVisibility;

public record CreateRoomRequest(
        String gameId,
        String roomName,
        RoomVisibility visibility,
        RoomSettingsRequest settings
) {
}