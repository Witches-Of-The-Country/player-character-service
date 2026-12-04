package com.dungeoneer.playerCharacter.adapter.in.web.controller;

import com.dungeoneer.core.web.GlobalExceptionHandler;
import com.dungeoneer.playerCharacter.application.dto.CharacterSpellSlotDto;
import com.dungeoneer.playerCharacter.application.port.in.ManageGrimoireUseCase;
import com.dungeoneer.playerCharacter.application.port.in.ManageStatusEffectsUseCase;
import com.dungeoneer.playerCharacter.domain.exception.CharacterNotFoundException;
import com.dungeoneer.playerCharacter.domain.exception.UnauthorizedActionException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(GrimoireController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class GrimoireControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ManageGrimoireUseCase grimoireUseCase;

    @MockitoBean
    private ManageStatusEffectsUseCase statusEffectsUseCase;

    private final UUID characterId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    @Test
    @DisplayName("GET /api/characters/{id}/spell-slots returns synced spell slots")
    void shouldGetSpellSlots() throws Exception {
        when(grimoireUseCase.getSpellSlots(characterId, userId)).thenReturn(List.of(
                new CharacterSpellSlotDto(UUID.randomUUID(), "STANDARD", 1, 4, 1, 3, false)
        ));

        mockMvc.perform(get("/api/characters/{id}/spell-slots", characterId)
                        .header("X-User-Id", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].slotType").value("STANDARD"))
                .andExpect(jsonPath("$[0].slotsMax").value(4));
    }

    @Test
    @DisplayName("POST /api/characters/{id}/spell-slots/reset resets slots to class defaults")
    void shouldResetSpellSlots() throws Exception {
        when(grimoireUseCase.resetSpellSlots(characterId, userId)).thenReturn(List.of(
                new CharacterSpellSlotDto(UUID.randomUUID(), "STANDARD", 1, 4, 0, 4, false)
        ));

        mockMvc.perform(post("/api/characters/{id}/spell-slots/reset", characterId)
                        .header("X-User-Id", userId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].isManualOverride").value(false));
    }

    @Test
    @DisplayName("PATCH /api/characters/{id}/spell-slots rejects invalid slotType and out-of-range slotsMax with 400")
    void shouldRejectInvalidUpdateSpellSlotRequest() throws Exception {
        String invalidSlotTypeJson = """
                {
                  "slotType": "INVALID",
                  "spellLevel": 1,
                  "slotsMax": 4
                }
                """;

        mockMvc.perform(patch("/api/characters/{id}/spell-slots", characterId)
                        .header("X-User-Id", userId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidSlotTypeJson))
                .andExpect(status().isUnprocessableEntity());

        String outOfRangeSlotsMaxJson = """
                {
                  "slotType": "STANDARD",
                  "spellLevel": 1,
                  "slotsMax": 25
                }
                """;

        mockMvc.perform(patch("/api/characters/{id}/spell-slots", characterId)
                        .header("X-User-Id", userId.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(outOfRangeSlotsMaxJson))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("GET/PATCH/POST /spell-slots enforce ownership (404 / 403 for non-owners)")
    void shouldEnforceOwnershipOnSpellSlotEndpoints() throws Exception {
        UUID otherUser = UUID.randomUUID();
        when(grimoireUseCase.getSpellSlots(characterId, otherUser))
                .thenThrow(new CharacterNotFoundException("Character not found: " + characterId));
        when(grimoireUseCase.resetSpellSlots(characterId, otherUser))
                .thenThrow(new UnauthorizedActionException("Access denied"));
        when(grimoireUseCase.updateSpellSlot(eq(characterId), eq(otherUser), any()))
                .thenThrow(new CharacterNotFoundException("Character not found: " + characterId));

        mockMvc.perform(get("/api/characters/{id}/spell-slots", characterId)
                        .header("X-User-Id", otherUser.toString()))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/characters/{id}/spell-slots/reset", characterId)
                        .header("X-User-Id", otherUser.toString()))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/characters/{id}/spell-slots", characterId)
                        .header("X-User-Id", otherUser.toString())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slotType\":\"STANDARD\",\"spellLevel\":1,\"slotsMax\":3}"))
                .andExpect(status().isNotFound());
    }
}
