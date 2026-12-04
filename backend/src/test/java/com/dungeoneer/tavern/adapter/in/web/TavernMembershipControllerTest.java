package com.dungeoneer.tavern.adapter.in.web;

import com.dungeoneer.core.config.SecurityConfig;
import com.dungeoneer.core.web.GlobalExceptionHandler;
import com.dungeoneer.tavern.application.dto.TavernMemberResult;
import com.dungeoneer.tavern.application.port.in.ManageTavernMembershipUseCase;
import com.dungeoneer.tavern.domain.exception.InvalidInviteCodeException;
import com.dungeoneer.tavern.domain.exception.TavernCapacityExceededException;
import com.dungeoneer.tavern.domain.exception.TavernConflictException;
import com.dungeoneer.tavern.domain.model.MembershipStatus;
import com.dungeoneer.tavern.domain.model.TavernRole;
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
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TavernMembershipController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class, TavernWebMapper.class})
class TavernMembershipControllerTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @MockitoBean
    private ManageTavernMembershipUseCase membershipUseCase;

    @Test
    @DisplayName("POST /join returns 201 PENDING, and 404/409 on invalid inviteCode/conflict")
    void joinTavernEndpoints() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID tavernId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        Instant now = Instant.now();

        TavernMemberResult pending = new TavernMemberResult(
                memberId, tavernId, userId, TavernRole.DRUNKARD, MembershipStatus.PENDING, now, now
        );

        when(membershipUseCase.requestJoin(eq(userId), eq(tavernId), any()))
                .thenReturn(pending)
                .thenThrow(new InvalidInviteCodeException("Invalid invite code"))
                .thenThrow(new TavernConflictException("Already requested"));

        mockMvc.perform(post("/api/taverns/{tavernId}/members/join", tavernId)
                        .header("X-User-Id", userId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new JoinTavernRequest(null))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.role").value("DRUNKARD"));

        mockMvc.perform(post("/api/taverns/{tavernId}/members/join", tavernId)
                        .header("X-User-Id", userId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new JoinTavernRequest("wrong"))))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/taverns/{tavernId}/members/join", tavernId)
                        .header("X-User-Id", userId.toString()))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("POST /approve returns 200 OK or 422 when 100-collaborator cap is exceeded")
    void approveAndCapacityExceeded() throws Exception {
        UUID actorId = UUID.randomUUID();
        UUID tavernId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        Instant now = Instant.now();

        TavernMemberResult approved = new TavernMemberResult(
                memberId, tavernId, UUID.randomUUID(), TavernRole.DRUNKARD, MembershipStatus.APPROVED, now, now
        );

        when(membershipUseCase.approveMember(actorId, tavernId, memberId))
                .thenReturn(approved)
                .thenThrow(new TavernCapacityExceededException("Max 100 collaborators reached"));

        mockMvc.perform(post("/api/taverns/{tavernId}/members/{memberId}/approve", tavernId, memberId)
                        .header("X-User-Id", actorId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(post("/api/taverns/{tavernId}/members/{memberId}/approve", tavernId, memberId)
                        .header("X-User-Id", actorId.toString()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.title").value("Tavern Capacity Exceeded"));
    }

    @Test
    @DisplayName("GET members, reject, promote, demote, remove, and leave endpoints")
    void memberLifecycleEndpoints() throws Exception {
        UUID actorId = UUID.randomUUID();
        UUID tavernId = UUID.randomUUID();
        UUID memberId = UUID.randomUUID();
        Instant now = Instant.now();

        TavernMemberResult waiter = new TavernMemberResult(
                memberId, tavernId, UUID.randomUUID(), TavernRole.WAITER, MembershipStatus.APPROVED, now, now
        );
        TavernMemberResult drunkard = new TavernMemberResult(
                memberId, tavernId, UUID.randomUUID(), TavernRole.DRUNKARD, MembershipStatus.APPROVED, now, now
        );
        TavernMemberResult rejected = new TavernMemberResult(
                memberId, tavernId, UUID.randomUUID(), TavernRole.DRUNKARD, MembershipStatus.REJECTED, now, now
        );

        when(membershipUseCase.listMembers(actorId, tavernId)).thenReturn(List.of(waiter));
        when(membershipUseCase.rejectMember(actorId, tavernId, memberId)).thenReturn(rejected);
        when(membershipUseCase.promoteToWaiter(actorId, tavernId, memberId)).thenReturn(waiter);
        when(membershipUseCase.demoteToDrunkard(actorId, tavernId, memberId)).thenReturn(drunkard);
        doNothing().when(membershipUseCase).removeMember(actorId, tavernId, memberId);
        doNothing().when(membershipUseCase).leaveTavern(actorId, tavernId);

        mockMvc.perform(get("/api/taverns/{tavernId}/members", tavernId)
                        .header("X-User-Id", actorId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].role").value("WAITER"));

        mockMvc.perform(post("/api/taverns/{tavernId}/members/{memberId}/reject", tavernId, memberId)
                        .header("X-User-Id", actorId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        mockMvc.perform(post("/api/taverns/{tavernId}/members/{memberId}/promote", tavernId, memberId)
                        .header("X-User-Id", actorId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("WAITER"));

        mockMvc.perform(post("/api/taverns/{tavernId}/members/{memberId}/demote", tavernId, memberId)
                        .header("X-User-Id", actorId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("DRUNKARD"));

        mockMvc.perform(delete("/api/taverns/{tavernId}/members/{memberId}", tavernId, memberId)
                        .header("X-User-Id", actorId.toString()))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/taverns/{tavernId}/members/me", tavernId)
                        .header("X-User-Id", actorId.toString()))
                .andExpect(status().isNoContent());
    }
}
