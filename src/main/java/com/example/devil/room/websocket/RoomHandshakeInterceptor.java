package com.example.devil.room.websocket;

import com.example.devil.room.domain.Room;
import com.example.devil.room.domain.RoomPlayer;
import com.example.devil.room.exception.RoomExceptions;
import com.example.devil.room.service.RoomPlayerResolver;
import com.example.devil.room.service.RoomService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

@Component
public class RoomHandshakeInterceptor implements HandshakeInterceptor {

    private final RoomService roomService;
    private final RoomPlayerResolver roomPlayerResolver;

    public RoomHandshakeInterceptor(
            RoomService roomService,
            RoomPlayerResolver roomPlayerResolver
    ) {
        this.roomService = roomService;
        this.roomPlayerResolver = roomPlayerResolver;
    }

    @Override
    public boolean beforeHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler handler,
            Map<String, Object> attributes
    ) {
        if (!(request instanceof ServletServerHttpRequest servletRequest)) {
            response.setStatusCode(HttpStatus.BAD_REQUEST);
            return false;
        }

        HttpSession session = servletRequest
                .getServletRequest()
                .getSession(false);

        if (session == null) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        OidcUser oidcUser =
                authentication != null
                        && authentication.getPrincipal() instanceof OidcUser user
                        ? user
                        : null;

        String path = request.getURI().getPath();
        String roomId = path.substring(path.lastIndexOf('/') + 1);

        try {
            RoomPlayer player = roomPlayerResolver.resolve(
                    oidcUser,
                    session
            );

            Room room = roomService.getRoom(roomId);

            boolean joined = room.getPlayers()
                    .stream()
                    .anyMatch(roomPlayer ->
                            roomPlayer.playerId().equals(player.playerId())
                    );

            if (!joined) {
                response.setStatusCode(HttpStatus.FORBIDDEN);
                return false;
            }

            attributes.put("roomId", roomId);
            attributes.put("playerId", player.playerId());

            return true;

        } catch (RoomExceptions.NotFound e) {
            response.setStatusCode(HttpStatus.NOT_FOUND);
            return false;

        } catch (ResponseStatusException e) {
            response.setStatusCode(e.getStatusCode());
            return false;
        }
    }

    @Override
    public void afterHandshake(
            ServerHttpRequest request,
            ServerHttpResponse response,
            WebSocketHandler handler,
            Exception exception
    ) {
    }
}