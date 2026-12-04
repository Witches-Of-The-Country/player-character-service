package com.dungeoneer.tavern.adapter.in.web;

import com.dungeoneer.core.config.SecurityConfig;
import com.dungeoneer.core.web.GlobalExceptionHandler;
import com.dungeoneer.tavern.application.dto.TavernMemberResult;
import com.dungeoneer.tavern.application.dto.TavernResult;
import com.dungeoneer.tavern.application.port.in.ManageTavernMembershipUseCase;
import com.dungeoneer.tavern.application.port.in.ManageTavernUseCase;
import com.dungeoneer.tavern.domain.exception.InvalidInviteCodeException;
import com.dungeoneer.tavern.domain.exception.TavernAccessDeniedException;
import com.dungeoneer.tavern.domain.exception.TavernNotFoundException;
import com.dungeoneer.tavern.domain.model.MembershipStatus;
import com.dungeoneer.tavern.domain.model.TavernRole;
import com.dungeoneer.tavern.domain.model.TavernVisibility;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TavernController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, TavernWebMapper.class})
class TavernControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private ManageTavernUseCase manageTavernUseCase;

    @MockitoBean
    private ManageTavernMembershipUseCase membershipUseCase;

    @Test
    @DisplayName("POST /api/taverns returns 201 Created for DUNGEON_MASTER")
    void createTavernReturns201() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID tavernId = UUID.randomUUID();
        Instant now = Instant.now();

        TavernResult result = new TavernResult(
                tavernId, "Green Dragon", "Cozy tavern", userId,
                TavernVisibility.PUBLIC, null, now, now,
                TavernRole.BARKEEPER, MembershipStatus.APPROVED, 0L
        );

        when(manageTavernUseCase.createTavern(eq(userId), eq(Set.of("PLAYER", "DUNGEON_MASTER")), any()))
                .thenReturn(result);

        mockMvc.perform(post("/api/taverns")
                        .header("X-User-Id", userId.toString())
                        .header("X-User-Roles", "PLAYER,DUNGEON_MASTER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateTavernRequest("Green Dragon", "Cozy tavern", TavernVisibility.PUBLIC))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(tavernId.toString()))
                .andExpect(jsonPath("$.myRole").value("BARKEEPER"));
    }

    @Test
    @DisplayName("TE-01: POST /api/taverns without DUNGEON_MASTER returns 403 ProblemDetail")
    void createTavernWithoutDmReturns403() throws Exception {
        UUID userId = UUID.randomUUID();

        when(manageTavernUseCase.createTavern(eq(userId), eq(Set.of("PLAYER")), any()))
                .thenThrow(new TavernAccessDeniedException("Only users with DUNGEON_MASTER role can create a Tavern"));

        mockMvc.perform(post("/api/taverns")
                        .header("X-User-Id", userId.toString())
                        .header("X-User-Roles", "PLAYER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateTavernRequest("Forbidden", null, TavernVisibility.PUBLIC))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.title").value("Forbidden"));
    }

    @Test
    @DisplayName("POST /api/taverns with blank name returns 422 Validation Error")
    void createTavernValidationReturns422() throws Exception {
        UUID userId = UUID.randomUUID();

        mockMvc.perform(post("/api/taverns")
                        .header("X-User-Id", userId.toString())
                        .header("X-User-Roles", "DUNGEON_MASTER")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateTavernRequest("", null, TavernVisibility.PUBLIC))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.title").value("Validation Error"));
    }

    @Test
    @DisplayName("GET /api/taverns and /api/taverns/my return 200 OK")
    void listPublicAndMyTaverns() throws Exception {
        UUID userId = UUID.randomUUID();
        Instant now = Instant.now();
        TavernResult result = new TavernResult(
                UUID.randomUUID(), "Public Inn", null, userId,
                TavernVisibility.PUBLIC, null, now, now, null, null, 3L
        );

        when(manageTavernUseCase.listPublicTaverns(userId)).thenReturn(List.of(result));
        when(manageTavernUseCase.listMyTaverns(userId)).thenReturn(List.of(result));

        mockMvc.perform(get("/api/taverns").header("X-User-Id", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Public Inn"));

        mockMvc.perform(get("/api/taverns/my").header("X-User-Id", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].collaboratorCount").value(3));
    }

    @Test
    @DisplayName("GET /api/taverns/{id} with invalid inviteCode returns 404 Not Found")
    void getPrivateTavernInvalidInviteCodeReturns404() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID tavernId = UUID.randomUUID();

        when(manageTavernUseCase.getTavernDetails(userId, tavernId, "bad-code"))
                .thenThrow(new InvalidInviteCodeException("Invalid invite code"));

        mockMvc.perform(get("/api/taverns/{id}", tavernId)
                        .header("X-User-Id", userId.toString())
                        .param("inviteCode", "bad-code"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource Not Found"));
    }

    @Test
    @DisplayName("PUT /api/taverns/{id} and POST invite-code/regenerate return 200 OK")
    void updateAndRegenerateInviteCode() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID tavernId = UUID.randomUUID();
        Instant now = Instant.now();
        TavernResult updated = new TavernResult(
                tavernId, "Updated", "Desc", userId,
                TavernVisibility.PRIVATE, "new-code", now, now,
                TavernRole.BARKEEPER, MembershipStatus.APPROVED, 1L
        );

        when(manageTavernUseCase.updateTavern(eq(userId), eq(tavernId), any())).thenReturn(updated);
        when(manageTavernUseCase.regenerateInviteCode(userId, tavernId)).thenReturn(updated);

        mockMvc.perform(put("/api/taverns/{id}", tavernId)
                        .header("X-User-Id", userId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateTavernRequest("Updated", "Desc", TavernVisibility.PRIVATE))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inviteCode").value("new-code"));

        mockMvc.perform(post("/api/taverns/{id}/invite-code/regenerate", tavernId)
                        .header("X-User-Id", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inviteCode").value("new-code"));
    }

    @Test
    @DisplayName("DELETE /api/taverns/{id} returns 204 for Barkeeper, 403 for Waiter, 404 when missing")
    void deleteTavernStatusCodes() throws Exception {
        UUID barkeeperId = UUID.randomUUID();
        UUID waiterId = UUID.randomUUID();
        UUID tavernId = UUID.randomUUID();

        doNothing().when(manageTavernUseCase).deleteTavern(barkeeperId, tavernId);
        doThrow(new TavernAccessDeniedException("Only the Barkeeper can delete a Tavern"))
                .when(manageTavernUseCase).deleteTavern(waiterId, tavernId);
        doThrow(new TavernNotFoundException("Not found"))
                .when(manageTavernUseCase).deleteTavern(barkeeperId, UUID.fromString("00000000-0000-0000-0000-000000000099"));

        mockMvc.perform(delete("/api/taverns/{id}", tavernId)
                        .header("X-User-Id", barkeeperId.toString()))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/taverns/{id}", tavernId)
                        .header("X-User-Id", waiterId.toString()))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/taverns/{id}", "00000000-0000-0000-0000-000000000099")
                        .header("X-User-Id", barkeeperId.toString()))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("POST /api/taverns/join joins by inviteCode only and returns 404 on invalid code")
    void joinByInviteCode() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID tavernId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        Instant now = Instant.now();

        when(membershipUseCase.requestJoinByInviteCode(userId, "VALID-CODE"))
                .thenReturn(new TavernMemberResult(
                        memberId, tavernId, userId, TavernRole.DRUNKARD, MembershipStatus.PENDING, now, now
                ));
        when(membershipUseCase.requestJoinByInviteCode(userId, "BAD-CODE"))
                .thenThrow(new InvalidInviteCodeException("Invalid invite code"));

        mockMvc.perform(post("/api/taverns/join")
                        .header("X-User-Id", userId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inviteCode\":\"VALID-CODE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tavernId").value(tavernId.toString()))
                .andExpect(jsonPath("$.status").value("PENDING"));

        mockMvc.perform(post("/api/taverns/join")
                        .header("X-User-Id", userId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inviteCode\":\"BAD-CODE\"}"))
                .andExpect(status().isNotFound());
    }
}
