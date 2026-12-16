package com.example.devil.room.repository;

import com.example.devil.room.domain.Room;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class RoomRepository {

    private final Map<String, Room> rooms = new ConcurrentHashMap<>();

    public Room save(Room room) {
        rooms.put(room.getRoomId(), room);
        return room;
    }

    public Optional<Room> findById(String roomId) {
        return Optional.ofNullable(rooms.get(roomId));
    }

    public List<Room> findAll() {
        return List.copyOf(rooms.values());
    }

    public void deleteById(String roomId) {
        rooms.remove(roomId);
    }

    public boolean existsById(String roomId) {
        return rooms.containsKey(roomId);
    }
}