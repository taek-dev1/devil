package com.example.devil.room.dto;

public record RoomPlayerResponse(
        String displayName,
        boolean guest,
        boolean host,
        boolean me
) {
}