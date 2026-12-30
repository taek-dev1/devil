package com.example.devil.room.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

@Component
public class RoomWebSocketHandler extends TextWebSocketHandler {

    @Override
    public void afterConnectionEstablished(
            WebSocketSession session
    ) throws Exception {

        session.sendMessage(
                new TextMessage("{\"type\":\"CONNECTED\"}")
        );
    }
}