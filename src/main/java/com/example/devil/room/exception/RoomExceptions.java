package com.example.devil.room.exception;

public final class RoomExceptions {

    private RoomExceptions() {
    }

    public static class NotFound extends IllegalArgumentException {
        public NotFound(String message) {
            super(message);
        }
    }

    public static class Forbidden extends IllegalArgumentException {
        public Forbidden(String message) {
            super(message);
        }
    }

    public static class Conflict extends IllegalStateException {
        public Conflict(String message) {
            super(message);
        }
    }
}