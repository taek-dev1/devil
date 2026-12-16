package com.example.devil.room.domain;

public enum TurnTimeLimit {
    THIRTY_SECONDS(30),
    SIXTY_SECONDS(60),
    NINETY_SECONDS(90),
    UNLIMITED(0);

    private final int seconds;

    TurnTimeLimit(int seconds) {
        this.seconds = seconds;
    }

    public int getSeconds() {
        return seconds;
    }
}