package com.dungeoneer.playerCharacter.adapter.in.web.controller;

import com.dungeoneer.core.config.SecurityConfig;
import com.dungeoneer.core.web.GlobalExceptionHandler;
import com.dungeoneer.playerCharacter.application.dto.ArchetypeDto;
import com.dungeoneer.playerCharacter.application.dto.CursorPageResponse;
import com.dungeoneer.playerCharacter.application.dto.FeatDto;
import com.dungeoneer.playerCharacter.application.dto.ItemDto;
import com.dungeoneer.playerCharacter.application.dto.SpellDto;
import com.dungeoneer.playerCharacter.application.port.in.GetReferenceDataUseCase;
import com.dungeoneer.playerCharacter.domain.model.FeatType;
import com.dungeoneer.playerCharacter.domain.model.MechanicalEffects;
import com.dungeoneer.playerCharacter.domain.model.Ruleset;
import com.dungeoneer.playerCharacter.domain.model.SpellChoice;
import com.dungeoneer.playerCharacter.domain.model.SpellcastingType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ReferenceDataController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class ReferenceDataControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GetReferenceDataUseCase getReferenceDataUseCase;

    @Test
    @DisplayName("GET /api/reference/classes returns 200 OK and list of archetypes")
    void shouldReturnClassesWithoutFilter() throws Exception {
        ArchetypeDto fighter = new ArchetypeDto(
                UUID.randomUUID(), "Fighter", "d10", "STRENGTH",
                List.of("STRENGTH", "CONSTITUTION"),
                List.of("ALL_ARMOR", "SHIELDS"),
                List.of("SIMPLE", "MARTIAL"),
                SpellcastingType.NONE, null,
                Ruleset.SRD_2024, "SRD"
        );
        when(getReferenceDataUseCase.getClasses(null)).thenReturn(List.of(fighter));

        mockMvc.perform(get("/api/reference/classes")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Fighter"))
                .andExpect(jsonPath("$[0].hitDice").value("d10"));

        verify(getReferenceDataUseCase).getClasses(null);
    }

    @Test
    @DisplayName("GET /api/reference/spells returns 200 OK with CursorPageResponse")
    void shouldReturnSpellsPaginated() throws Exception {
        SpellDto spell = new SpellDto(
                UUID.randomUUID(), "SRD_2024", "magic-missile-2024", "Magic Missile", "Mísseis Mágicos",
                1, "Evocação", "1 ação", "36 metros", "V, S", "Instantânea", "Dardos de energia", "SRD"
        );
        CursorPageResponse<SpellDto> page = new CursorPageResponse<>(List.of(spell), "cursor-token", true, 1);
        when(getReferenceDataUseCase.getSpells(any(), eq(10), any(), any(), any(), any(), any())).thenReturn(page);

        mockMvc.perform(get("/api/reference/spells")
                        .param("limit", "10")
                        .param("q", "míssil")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Mísseis Mágicos"))
                .andExpect(jsonPath("$.nextCursor").value("cursor-token"))
                .andExpect(jsonPath("$.hasNext").value(true))
                .andExpect(jsonPath("$.pageSize").value(1));
    }

    @Test
    @DisplayName("GET /api/reference/spells with multiple levels and schools delegates lists to use case")
    void shouldPassMultiLevelsAndSchoolsToUseCase() throws Exception {
        CursorPageResponse<SpellDto> page = new CursorPageResponse<>(List.of(), null, false, 0);
        when(getReferenceDataUseCase.getSpells(any(), eq(20), any(), any(), eq(List.of(1, 2)), eq(List.of("Evocação", "Abjuração")), any()))
                .thenReturn(page);

        mockMvc.perform(get("/api/reference/spells")
                        .param("levels", "1", "2")
                        .param("schools", "Evocação", "Abjuração")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /api/reference/feats returns 200 OK with CursorPageResponse")
    void shouldReturnFeatsPaginated() throws Exception {
        FeatDto feat = new FeatDto(
                UUID.randomUUID(), "SRD_2024", "alert-2024", "Alert", "Alerta", "Nível 1", "Iniciativa", "SRD"
        );
        CursorPageResponse<FeatDto> page = new CursorPageResponse<>(List.of(feat), null, false, 1);
        when(getReferenceDataUseCase.getFeats(any(), eq(20), any(), any(), any(), any())).thenReturn(page);

        mockMvc.perform(get("/api/reference/feats")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Alerta"))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("GET /api/reference/feats with featTypes and ruleset returns feats with spellChoice")
    void shouldFilterFeatsByFeatTypesAndReturnMechanicalEffects() throws Exception {
        SpellChoice spellChoice = new SpellChoice(2, 1, 1, List.of("CLERIC", "DRUID", "WIZARD"), false);
        MechanicalEffects effects = new MechanicalEffects(
                Map.of(), 0, 0, 0, 0, List.of(),
                null, null, null, null, null,
                null, false, null, List.of(),
                spellChoice
        );
        FeatDto feat = new FeatDto(
                UUID.randomUUID(), "SRD_2024", "magic-initiate-2024", "Magic Initiate", "Iniciado em Magia",
                "Nível 1", "Aprende magias e truques", "SRD", FeatType.ORIGIN, effects
        );
        CursorPageResponse<FeatDto> page = new CursorPageResponse<>(List.of(feat), null, false, 1);
        when(getReferenceDataUseCase.getFeats(any(), eq(20), any(), eq(Ruleset.SRD_2024), eq(List.of("ORIGIN")), any()))
                .thenReturn(page);

        mockMvc.perform(get("/api/reference/feats")
                        .param("featTypes", "ORIGIN")
                        .param("ruleset", "SRD_2024")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].slug").value("magic-initiate-2024"))
                .andExpect(jsonPath("$.items[0].featType").value("ORIGIN"))
                .andExpect(jsonPath("$.items[0].mechanicalEffects.spellChoice.cantripsCount").value(2))
                .andExpect(jsonPath("$.items[0].mechanicalEffects.spellChoice.allowedClasses[0]").value("CLERIC"));
    }

    @Test
    @DisplayName("GET /api/reference/items returns 200 OK with CursorPageResponse")
    void shouldReturnItemsPaginated() throws Exception {
        ItemDto item = new ItemDto(
                UUID.randomUUID(), "SRD_2024", "longsword-2024", "Longsword", "Espada Longa",
                "WEAPON", "Arma Marcial", "NONE", false, "15 po", "1,5 kg", "Espada versátil", "SRD"
        );
        CursorPageResponse<ItemDto> page = new CursorPageResponse<>(List.of(item), null, false, 1);
        when(getReferenceDataUseCase.getItems(any(), eq(20), any(), any(), any(), any(), any())).thenReturn(page);

        mockMvc.perform(get("/api/reference/items")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Espada Longa"))
                .andExpect(jsonPath("$.items[0].itemCategory").value("WEAPON"));
    }

    @Test
    @DisplayName("GET /api/reference/items with multiple categories and rarities delegates lists to use case")
    void shouldPassMultiCategoriesAndRaritiesToUseCase() throws Exception {
        CursorPageResponse<ItemDto> page = new CursorPageResponse<>(List.of(), null, false, 0);
        when(getReferenceDataUseCase.getItems(any(), eq(20), any(), any(), eq(List.of("WEAPON", "ARMOR")), eq(List.of("RARE", "VERY_RARE")), any()))
                .thenReturn(page);

        mockMvc.perform(get("/api/reference/items")
                        .param("categories", "WEAPON", "ARMOR")
                        .param("rarities", "RARE", "VERY_RARE")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("GET /api/reference/spells with invalid limit (> 100) returns 400 Bad Request")
    void shouldReturnBadRequestWhenLimitExceedsMax() throws Exception {
        mockMvc.perform(get("/api/reference/spells")
                        .param("limit", "150")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("TE-01: GET /api/reference/spells?ruleset=HOMEBREW returns 400 Bad Request")
    void shouldRejectHomebrewRulesetOnOfficialEncyclopedia() throws Exception {
        mockMvc.perform(get("/api/reference/spells")
                        .param("ruleset", "HOMEBREW")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest());
    }
}
