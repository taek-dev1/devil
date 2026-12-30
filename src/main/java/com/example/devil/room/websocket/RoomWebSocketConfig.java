package com.example.devil.room.websocket;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class RoomWebSocketConfig implements WebSocketConfigurer {

    private final RoomWebSocketHandler roomWebSocketHandler;
    private final RoomHandshakeInterceptor roomHandshakeInterceptor;
    private final String frontendUrl;

    public RoomWebSocketConfig(
            RoomWebSocketHandler roomWebSocketHandler,
            RoomHandshakeInterceptor roomHandshakeInterceptor,
            @Value("${devil.frontend-url}") String frontendUrl
    ) {
        this.roomWebSocketHandler = roomWebSocketHandler;
        this.roomHandshakeInterceptor = roomHandshakeInterceptor;
        this.frontendUrl = frontendUrl;
    }

    @Override
    public void registerWebSocketHandlers(
            WebSocketHandlerRegistry registry
    ) {
        registry.addHandler(
                        roomWebSocketHandler,
                        "/ws/rooms/*"
                )
                .addInterceptors(roomHandshakeInterceptor)
                .setAllowedOrigins(frontendUrl);
    }
}