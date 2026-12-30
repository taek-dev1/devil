package com.example.devil.room.websocket;

import com.example.devil.room.domain.Room;
import com.example.devil.room.domain.RoomPlayer;
import com.example.devil.room.exception.RoomExceptions;
import com.example.devil.room.service.RoomService;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.stream.Collectors;

@Component
public class RoomWebSocketHandler extends TextWebSocketHandler {

    private final RoomService roomService;

    private final ConcurrentMap<String, WebSocketSession> sessions =
            new ConcurrentHashMap<>();

    public RoomWebSocketHandler(RoomService roomService) {
        this.roomService = roomService;
    }

    @Override
    public void afterConnectionEstablished(
            WebSocketSession session
    ) throws Exception {

        String roomId = (String) session.getAttributes().get("roomId");
        String playerId = (String) session.getAttributes().get("playerId");

        if (roomId == null || playerId == null) {
            session.close(CloseStatus.POLICY_VIOLATION);
            return;
        }

        WebSocketSession safeSession =
                new ConcurrentWebSocketSessionDecorator(
                        session,
                        5000,
                        64 * 1024
                );

        sessions.put(session.getId(), safeSession);

        if (!getPlayerIds(roomId).contains(playerId)) {
            closeSession(safeSession, CloseStatus.POLICY_VIOLATION);
            return;
        }

        sendMessage(safeSession, "{\"type\":\"CONNECTED\"}");
    }

    @Override
    public void afterConnectionClosed(
            WebSocketSession session,
            CloseStatus status
    ) {
        sessions.remove(session.getId());
    }

    @Override
    public void handleTransportError(
            WebSocketSession session,
            Throwable exception
    ) {
        WebSocketSession storedSession = sessions.get(session.getId());

        closeSession(
                storedSession != null ? storedSession : session,
                CloseStatus.SERVER_ERROR
        );
    }

    @EventListener
    public void onRoomChanged(RoomChangedEvent event) {
        String roomId = event.roomId();

        Set<String> playerIds = getPlayerIds(roomId);

        for (WebSocketSession session : sessions.values()) {

            String connectedRoomId =
                    (String) session.getAttributes().get("roomId");

            if (!roomId.equals(connectedRoomId)) {
                continue;
            }

            String playerId =
                    (String) session.getAttributes().get("playerId");

            sendMessage(session, "{\"type\":\"ROOM_CHANGED\"}");

            if (!playerIds.contains(playerId)) {
                closeSession(session, CloseStatus.NORMAL);
            }
        }
    }

    private Set<String> getPlayerIds(String roomId) {
        try {
            Room room = roomService.getRoom(roomId);

            return room.getPlayers().stream()
                    .map(RoomPlayer::playerId)
                    .collect(Collectors.toSet());

        } catch (RoomExceptions.NotFound exception) {
            return Set.of();
        }
    }

    private void sendMessage(
            WebSocketSession session,
            String message
    ) {
        if (!session.isOpen()) {
            sessions.remove(session.getId(), session);
            return;
        }

        try {
            session.sendMessage(new TextMessage(message));

        } catch (IOException | RuntimeException exception) {
            closeSession(session, CloseStatus.SERVER_ERROR);
        }
    }

    private void closeSession(
            WebSocketSession session,
            CloseStatus status
    ) {
        sessions.remove(session.getId(), session);

        try {
            if (session.isOpen()) {
                session.close(status);
            }
        } catch (IOException | RuntimeException ignored) {
        }
    }
}