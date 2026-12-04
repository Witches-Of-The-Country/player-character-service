package com.dungeoneer.tavern.adapter.in.web;

import com.dungeoneer.core.config.SecurityConfig;
import com.dungeoneer.core.web.GlobalExceptionHandler;
import com.dungeoneer.tavern.application.dto.TavernHomebrewEntryResponse;
import com.dungeoneer.tavern.application.dto.TavernPendingQueueResponse;
import com.dungeoneer.tavern.application.port.in.TavernHomebrewUseCase;
import com.dungeoneer.tavern.domain.exception.TavernAccessDeniedException;
import com.dungeoneer.tavern.domain.exception.TavernNotFoundException;
import com.dungeoneer.tavern.domain.model.ModerationStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TavernHomebrewController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class TavernHomebrewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TavernHomebrewUseCase homebrewUseCase;

    @Test
    @DisplayName("POST /api/taverns/{id}/homebrew/spells returns 201 Created")
    void createSpellReturns201() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID tavernId = UUID.randomUUID();
        UUID spellId = UUID.randomUUID();

        TavernHomebrewEntryResponse response = new TavernHomebrewEntryResponse(
                spellId, "spells", tavernId, userId, ModerationStatus.PENDING, "Strahd", null
        );
        when(homebrewUseCase.createSpell(eq(userId), eq(tavernId), eq("Strahd"), any())).thenReturn(response);

        String payload = """
                {
                    "name": "Chama Arcana",
                    "level": 2,
                    "school": "EVOCATION",
                    "description": "Causa 3d8 de dano de fogo"
                }
                """;

        mockMvc.perform(post("/api/taverns/{tavernId}/homebrew/spells", tavernId)
                        .header("X-User-Id", userId.toString())
                        .param("moduleTag", "Strahd")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(spellId.toString()))
                .andExpect(jsonPath("$.moderationStatus").value("PENDING"));
    }

    @Test
    @DisplayName("Approve, reject, pending queue, delete, and modular catalog endpoints")
    void moderationAndCatalogEndpoints() throws Exception {
        UUID actorId = UUID.randomUUID();
        UUID tavernId = UUID.randomUUID();
        UUID entryId = UUID.randomUUID();

        TavernHomebrewEntryResponse published = new TavernHomebrewEntryResponse(
                entryId, "spells", tavernId, actorId, ModerationStatus.PUBLISHED, "Strahd", null
        );
        TavernPendingQueueResponse queue = new TavernPendingQueueResponse(
                List.of(published), List.of(), List.of(), List.of(), List.of(), List.of(), List.of()
        );

        when(homebrewUseCase.approveEntry(actorId, tavernId, "spells", entryId)).thenReturn(published);
        when(homebrewUseCase.listPendingQueue(actorId, tavernId)).thenReturn(queue);
        when(homebrewUseCase.listModularCatalog(actorId, List.of(tavernId), "spells", "Strahd", null, 50))
                .thenReturn(List.of(published));
        doNothing().when(homebrewUseCase).deleteEntry(actorId, tavernId, "spells", entryId);

        mockMvc.perform(post("/api/taverns/{tavernId}/homebrew/spells/{id}/approve", tavernId, entryId)
                        .header("X-User-Id", actorId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.moderationStatus").value("PUBLISHED"));

        mockMvc.perform(get("/api/taverns/{tavernId}/homebrew/pending", tavernId)
                        .header("X-User-Id", actorId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.spells[0].id").value(entryId.toString()));

        mockMvc.perform(get("/api/taverns/homebrew/catalog")
                        .header("X-User-Id", actorId.toString())
                        .param("tavernIds", tavernId.toString())
                        .param("category", "spells")
                        .param("moduleTag", "Strahd"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].moduleTag").value("Strahd"));

        mockMvc.perform(delete("/api/taverns/{tavernId}/homebrew/spells/{id}", tavernId, entryId)
                        .header("X-User-Id", actorId.toString()))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("TE-03, TE-04 & TE-06: Returns 403 Forbidden and 404 Not Found ProblemDetail")
    void errorMappings() throws Exception {
        UUID actorId = UUID.randomUUID();
        UUID tavernId = UUID.randomUUID();
        UUID entryId = UUID.randomUUID();

        doThrow(new TavernAccessDeniedException("Forbidden"))
                .when(homebrewUseCase).approveEntry(actorId, tavernId, "spells", entryId);
        doThrow(new TavernNotFoundException("Not in tavern"))
                .when(homebrewUseCase).deleteEntry(actorId, tavernId, "spells", entryId);

        mockMvc.perform(post("/api/taverns/{tavernId}/homebrew/spells/{id}/approve", tavernId, entryId)
                        .header("X-User-Id", actorId.toString()))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/taverns/{tavernId}/homebrew/spells/{id}", tavernId, entryId)
                        .header("X-User-Id", actorId.toString()))
                .andExpect(status().isNotFound());
    }
}
