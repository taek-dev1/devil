package com.example.devil.room.controller;

import com.example.devil.room.domain.Room;
import com.example.devil.room.domain.RoomPlayer;
import com.example.devil.room.dto.*;
import com.example.devil.room.service.RoomPlayerResolver;
import com.example.devil.room.service.RoomService;
import com.example.devil.room.websocket.RoomChangedEvent;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rooms")
public class RoomController {

    private final RoomService roomService;
    private final RoomPlayerResolver playerResolver;
    private final ApplicationEventPublisher eventPublisher;

    public RoomController(
            RoomService roomService,
            RoomPlayerResolver playerResolver,
            ApplicationEventPublisher eventPublisher
    ) {
        this.roomService = roomService;
        this.playerResolver = playerResolver;
        this.eventPublisher = eventPublisher;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomResponse createRoom(
            @RequestBody CreateRoomRequest request,
            @AuthenticationPrincipal OidcUser oidcUser,
            HttpSession session
    ) {
        if (request.visibility() == null || request.settings() == null) {
            throw new IllegalArgumentException(
                    "방 공개 여부와 게임 설정이 필요합니다."
            );
        }

        RoomPlayer player = playerResolver.resolve(oidcUser, session);

        Room room = roomService.createRoom(
                request.gameId(),
                request.roomName(),
                player,
                request.visibility(),
                request.settings().toDomain()
        );

        return RoomResponse.from(room, player.playerId());
    }

    @GetMapping
    public List<RoomResponse> getRooms(
            @RequestParam("gameId") String gameId,
            @AuthenticationPrincipal OidcUser oidcUser,
            HttpSession session
    ) {
        if (gameId.isBlank()) {
            throw new IllegalArgumentException("게임 ID가 필요합니다.");
        }

        RoomPlayer player = playerResolver.resolve(oidcUser, session);

        return roomService.getRooms(gameId).stream()
                .map(room -> RoomResponse.from(room, player.playerId()))
                .toList();
    }

    @GetMapping("/{roomId}")
    public RoomResponse getRoom(
            @PathVariable("roomId") String roomId,
            @AuthenticationPrincipal OidcUser oidcUser,
            HttpSession session
    ) {
        RoomPlayer player = playerResolver.resolve(oidcUser, session);

        Room room = roomService.getRoomForPlayer(
                roomId, player.playerId()
        );

        return RoomResponse.from(room, player.playerId());
    }

    @PostMapping("/{roomId}/join")
    public RoomResponse joinRoom(
            @PathVariable("roomId") String roomId,
            @RequestBody(required = false) JoinRoomRequest request,
            @AuthenticationPrincipal OidcUser oidcUser,
            HttpSession session
    ) {
        RoomPlayer player = playerResolver.resolve(oidcUser, session);

        String inviteCode = request == null
                ? null
                : request.inviteCode();

        Room room = roomService.joinRoom(
                roomId, player, inviteCode
        );

        eventPublisher.publishEvent(new RoomChangedEvent(roomId));

        return RoomResponse.from(room, player.playerId());
    }

    @PostMapping("/{roomId}/leave")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void leaveRoom(
            @PathVariable("roomId") String roomId,
            @AuthenticationPrincipal OidcUser oidcUser,
            HttpSession session
    ) {
        RoomPlayer player = playerResolver.resolve(oidcUser, session);

        roomService.leaveRoom(roomId, player.playerId());

        eventPublisher.publishEvent(new RoomChangedEvent(roomId));
    }

    @PatchMapping("/{roomId}/settings")
    public RoomResponse updateSettings(
            @PathVariable("roomId") String roomId,
            @RequestBody RoomSettingsRequest request,
            @AuthenticationPrincipal OidcUser oidcUser,
            HttpSession session
    ) {
        RoomPlayer player = playerResolver.resolve(oidcUser, session);

        Room room = roomService.updateRoomSettings(
                roomId,
                player.playerId(),
                request.toDomain()
        );

        eventPublisher.publishEvent(new RoomChangedEvent(roomId));

        return RoomResponse.from(room, player.playerId());
    }

    @PostMapping("/{roomId}/start")
    public RoomResponse startGame(
            @PathVariable("roomId") String roomId,
            @AuthenticationPrincipal OidcUser oidcUser,
            HttpSession session
    ) {
        RoomPlayer player = playerResolver.resolve(oidcUser, session);

        Room room = roomService.startGame(
                roomId, player.playerId()
        );

        eventPublisher.publishEvent(new RoomChangedEvent(roomId));

        return RoomResponse.from(room, player.playerId());
    }
}