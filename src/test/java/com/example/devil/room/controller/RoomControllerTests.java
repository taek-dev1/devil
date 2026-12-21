package com.example.devil.room.controller;

import com.example.devil.room.repository.RoomRepository;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class RoomControllerTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    @Qualifier("springSecurityFilterChain")
    private Filter securityFilterChain;

    @Autowired
    private RoomRepository roomRepository;

    private MockMvc mvc;

    private static final String SETTINGS = """
            {
                "turnTimeLimit": "THIRTY_SECONDS",
                "hintEnabled": false
            }
            """;

    private record Browser(
            MockHttpSession session,
            String headerName,
            String token
    ) {
    }

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(securityFilterChain)
                .build();
    }

    @AfterEach
    void cleanUp() {
        roomRepository.findAll().forEach(room ->
                roomRepository.deleteById(room.getRoomId())
        );
    }

    private Browser newBrowser() throws Exception {
        MockHttpSession session = new MockHttpSession();

        String body = mvc.perform(
                        get("/api/auth/csrf").session(session)
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return new Browser(
                session,
                JsonPath.read(body, "$.headerName"),
                JsonPath.read(body, "$.token")
        );
    }

    private String createRequest(String visibility) {
        return """
                {
                    "gameId": "blind-omok",
                    "roomName": "테스트 방",
                    "visibility": "%s",
                    "settings": {
                        "turnTimeLimit": "THIRTY_SECONDS",
                        "hintEnabled": true
                    }
                }
                """.formatted(visibility);
    }

    private String createRoom(
            Browser browser,
            String visibility
    ) throws Exception {
        String body = mvc.perform(
                        post("/api/rooms")
                                .session(browser.session())
                                .header(browser.headerName(), browser.token())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(createRequest(visibility))
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.host").value(true))
                .andExpect(jsonPath("$.joined").value(true))
                .andExpect(jsonPath("$.players[0].guest").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(body, "$.roomId");
    }

    @Test
    void 비회원은_공개방을_생성하고_조회할_수_있다() throws Exception {
        Browser host = newBrowser();
        Browser guest = newBrowser();

        String roomId = createRoom(host, "PUBLIC");

        mvc.perform(get("/api/rooms")
                        .param("gameId", "blind-omok")
                        .session(guest.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].roomId").value(roomId))
                .andExpect(jsonPath("$[0].host").value(false))
                .andExpect(jsonPath("$[0].joined").value(false));

        mvc.perform(get("/api/rooms/{roomId}", roomId)
                        .session(host.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.host").value(true));
    }

    @Test
    void 비공개방은_초대_코드와_접근_권한을_검증한다() throws Exception {
        Browser host = newBrowser();
        Browser guest = newBrowser();

        String roomId = createRoom(host, "PRIVATE");

        String hostResponse = mvc.perform(
                        get("/api/rooms/{roomId}", roomId)
                                .session(host.session())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inviteCode").isString())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String inviteCode = JsonPath.read(
                hostResponse, "$.inviteCode"
        );

        mvc.perform(get("/api/rooms")
                        .param("gameId", "blind-omok")
                        .session(guest.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        mvc.perform(get("/api/rooms/{roomId}", roomId)
                        .session(guest.session()))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/rooms/{roomId}/join", roomId)
                        .session(guest.session())
                        .header(guest.headerName(), guest.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"inviteCode": "WRONG"}
                                """))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/rooms/{roomId}/join", roomId)
                        .session(guest.session())
                        .header(guest.headerName(), guest.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"inviteCode": "%s"}
                                """.formatted(inviteCode)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.joined").value(true))
                .andExpect(jsonPath("$.players.length()").value(2))
                .andExpect(jsonPath("$.inviteCode").doesNotExist());

        mvc.perform(get("/api/rooms/{roomId}", roomId)
                        .session(guest.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inviteCode").doesNotExist());
    }

    @Test
    void 방장만_설정을_변경하고_게임을_시작할_수_있다() throws Exception {
        Browser host = newBrowser();
        Browser guest = newBrowser();

        String roomId = createRoom(host, "PUBLIC");

        mvc.perform(post("/api/rooms/{roomId}/start", roomId)
                        .session(host.session())
                        .header(host.headerName(), host.token()))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/rooms/{roomId}/join", roomId)
                        .session(guest.session())
                        .header(guest.headerName(), guest.token()))
                .andExpect(status().isOk());

        mvc.perform(patch("/api/rooms/{roomId}/settings", roomId)
                        .session(guest.session())
                        .header(guest.headerName(), guest.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SETTINGS))
                .andExpect(status().isForbidden());

        mvc.perform(patch("/api/rooms/{roomId}/settings", roomId)
                        .session(host.session())
                        .header(host.headerName(), host.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SETTINGS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.settings.hintEnabled").value(false));

        mvc.perform(post("/api/rooms/{roomId}/start", roomId)
                        .session(guest.session())
                        .header(guest.headerName(), guest.token()))
                .andExpect(status().isForbidden());

        mvc.perform(post("/api/rooms/{roomId}/start", roomId)
                        .session(host.session())
                        .header(host.headerName(), host.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PLAYING"));

        mvc.perform(patch("/api/rooms/{roomId}/settings", roomId)
                        .session(host.session())
                        .header(host.headerName(), host.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(SETTINGS))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/rooms/{roomId}/leave", roomId)
                        .session(guest.session())
                        .header(guest.headerName(), guest.token()))
                .andExpect(status().isConflict());
    }

    @Test
    void 일반_참여자는_퇴장하고_방장은_방을_삭제할_수_있다() throws Exception {
        Browser host = newBrowser();
        Browser guest = newBrowser();

        String roomId = createRoom(host, "PUBLIC");

        mvc.perform(post("/api/rooms/{roomId}/join", roomId)
                        .session(guest.session())
                        .header(guest.headerName(), guest.token()))
                .andExpect(status().isOk());

        mvc.perform(post("/api/rooms/{roomId}/leave", roomId)
                        .session(guest.session())
                        .header(guest.headerName(), guest.token()))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/rooms/{roomId}", roomId)
                        .session(host.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.players.length()").value(1));

        mvc.perform(post("/api/rooms/{roomId}/leave", roomId)
                        .session(host.session())
                        .header(host.headerName(), host.token()))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/rooms/{roomId}", roomId)
                        .session(host.session()))
                .andExpect(status().isNotFound());
    }

    @Test
    void CSRF_토큰이_없으면_방을_생성할_수_없다() throws Exception {
        Browser browser = newBrowser();

        mvc.perform(post("/api/rooms")
                        .session(browser.session())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createRequest("PUBLIC")))
                .andExpect(status().isForbidden());
    }

    @Test
    void 잘못된_요청이면_400을_반환한다() throws Exception {
        Browser browser = newBrowser();

        mvc.perform(post("/api/rooms")
                        .session(browser.session())
                        .header(browser.headerName(), browser.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "gameId": "blind-omok",
                                    "roomName": "테스트 방",
                                    "visibility": "PUBLIC"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
}