package com.dungeoneer.tavern.application.service;

import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewItemRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewSpellRequest;
import com.dungeoneer.playerCharacter.application.port.out.ReferenceDataRepository;
import com.dungeoneer.playerCharacter.domain.exception.CharacterValidationException;
import com.dungeoneer.playerCharacter.domain.model.Item;
import com.dungeoneer.playerCharacter.domain.model.Ruleset;
import com.dungeoneer.playerCharacter.domain.model.Spell;
import com.dungeoneer.tavern.application.dto.TavernHomebrewEntryResponse;
import com.dungeoneer.tavern.application.port.out.TavernMemberRepositoryPort;
import com.dungeoneer.tavern.application.port.out.TavernRepositoryPort;
import com.dungeoneer.tavern.domain.exception.TavernAccessDeniedException;
import com.dungeoneer.tavern.domain.exception.TavernNotFoundException;
import com.dungeoneer.tavern.domain.model.ModerationStatus;
import com.dungeoneer.tavern.domain.model.Tavern;
import com.dungeoneer.tavern.domain.model.TavernMember;
import com.dungeoneer.tavern.domain.model.TavernVisibility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TavernHomebrewServiceTest {

    @Mock
    private ReferenceDataRepository referenceRepository;
    @Mock
    private TavernRepositoryPort tavernRepository;
    @Mock
    private TavernMemberRepositoryPort memberRepository;

    private TavernHomebrewAuthorizationHelper authHelper;
    private TavernHomebrewService homebrewService;

    private UUID barkeeperId;
    private UUID drunkardId;
    private UUID otherDrunkardId;
    private Tavern publicTavern;
    private TavernMember barkeeper;
    private TavernMember drunkard;
    private TavernMember otherDrunkard;

    @BeforeEach
    void setUp() {
        authHelper = new TavernHomebrewAuthorizationHelper(tavernRepository, memberRepository);
        homebrewService = new TavernHomebrewService(referenceRepository, authHelper);

        Instant now = Instant.now();
        barkeeperId = UUID.randomUUID();
        drunkardId = UUID.randomUUID();
        otherDrunkardId = UUID.randomUUID();
        publicTavern = Tavern.create("Public Inn", "Desc", barkeeperId, TavernVisibility.PUBLIC, null, now);

        barkeeper = TavernMember.createBarkeeper(publicTavern.getId(), barkeeperId, now);
        drunkard = TavernMember.createJoinRequest(publicTavern.getId(), drunkardId, now);
        drunkard.approve(now);
        otherDrunkard = TavernMember.createJoinRequest(publicTavern.getId(), otherDrunkardId, now);
        otherDrunkard.approve(now);
    }

    @Test
    @DisplayName("TP-01 & TP-02: Drunkard submits spell (PENDING) -> Barkeeper approves (PUBLISHED) -> Drunkard edits (reverts to PENDING)")
    void drunkardSubmitApproveAndReModerationOnEdit() {
        when(tavernRepository.findById(publicTavern.getId())).thenReturn(Optional.of(publicTavern));
        when(memberRepository.findByTavernIdAndUserId(publicTavern.getId(), drunkardId)).thenReturn(Optional.of(drunkard));
        when(memberRepository.findByTavernIdAndUserId(publicTavern.getId(), barkeeperId)).thenReturn(Optional.of(barkeeper));
        when(referenceRepository.saveSpell(any(Spell.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateHomebrewSpellRequest req = new CreateHomebrewSpellRequest(
                "Chama Arcana", "Arcane Flame", 2, "EVOCATION", "1 ação", "18m", "V,S", "Instantânea", "Causa 3d8 de fogo", null
        );

        TavernHomebrewEntryResponse created = homebrewService.createSpell(drunkardId, publicTavern.getId(), "Curse of Strahd", req);
        assertThat(created.moderationStatus()).isEqualTo(ModerationStatus.PENDING);
        assertThat(created.moduleTag()).isEqualTo("Curse of Strahd");

        Spell pendingSpell = new Spell(created.id(), Ruleset.HOMEBREW, "chama-arcana", "Arcane Flame", "Chama Arcana",
                2, "EVOCATION", "1 ação", "18m", "V,S", "Instantânea", "Causa 3d8 de fogo", "HOMEBREW",
                drunkardId, null, publicTavern.getId(), ModerationStatus.PENDING, "Curse of Strahd", null);
        when(referenceRepository.findSpellById(created.id())).thenReturn(Optional.of(pendingSpell));

        TavernHomebrewEntryResponse approved = homebrewService.approveEntry(barkeeperId, publicTavern.getId(), "spells", created.id());
        assertThat(approved.moderationStatus()).isEqualTo(ModerationStatus.PUBLISHED);

        Spell publishedSpell = new Spell(created.id(), Ruleset.HOMEBREW, "chama-arcana", "Arcane Flame", "Chama Arcana",
                2, "EVOCATION", "1 ação", "18m", "V,S", "Instantânea", "Causa 3d8 de fogo", "HOMEBREW",
                drunkardId, null, publicTavern.getId(), ModerationStatus.PUBLISHED, "Curse of Strahd", null);
        when(referenceRepository.findSpellById(created.id())).thenReturn(Optional.of(publishedSpell));

        TavernHomebrewEntryResponse edited = homebrewService.updateSpell(drunkardId, publicTavern.getId(), created.id(), null, req);
        assertThat(edited.moderationStatus()).isEqualTo(ModerationStatus.PENDING);
    }

    @Test
    @DisplayName("TP-03: Barkeeper creates item directly as PUBLISHED")
    void barkeeperPublishesDirectly() {
        when(tavernRepository.findById(publicTavern.getId())).thenReturn(Optional.of(publicTavern));
        when(memberRepository.findByTavernIdAndUserId(publicTavern.getId(), barkeeperId)).thenReturn(Optional.of(barkeeper));
        when(referenceRepository.saveItem(any(Item.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateHomebrewItemRequest req = new CreateHomebrewItemRequest(
                "Adaga Sombria", "Shadow Dagger", "WEAPON", "Adaga", "RARE", true, "500 po", "0.5 kg", "Lâmina sombria"
        );
        TavernHomebrewEntryResponse created = homebrewService.createItem(barkeeperId, publicTavern.getId(), "Módulo Sombrio", req);
        assertThat(created.moderationStatus()).isEqualTo(ModerationStatus.PUBLISHED);
    }

    @Test
    @DisplayName("TE-02 & TE-03: Drunkard cannot edit/delete other's entry or approve/reject")
    void drunkardAuthBoundaries() {
        UUID spellId = UUID.randomUUID();
        Spell otherSpell = new Spell(spellId, Ruleset.HOMEBREW, "slug", "Other", "Outra Magia",
                1, "ABJURATION", "1 ação", "Toque", "V", "Instantânea", "Desc", "HOMEBREW",
                otherDrunkardId, null, publicTavern.getId(), ModerationStatus.PUBLISHED, null, null);

        when(tavernRepository.findById(publicTavern.getId())).thenReturn(Optional.of(publicTavern));
        when(memberRepository.findByTavernIdAndUserId(publicTavern.getId(), drunkardId)).thenReturn(Optional.of(drunkard));
        when(referenceRepository.findSpellById(spellId)).thenReturn(Optional.of(otherSpell));

        assertThatThrownBy(() -> homebrewService.deleteEntry(drunkardId, publicTavern.getId(), "spells", spellId))
                .isInstanceOf(TavernAccessDeniedException.class);

        assertThatThrownBy(() -> homebrewService.approveEntry(drunkardId, publicTavern.getId(), "spells", spellId))
                .isInstanceOf(TavernAccessDeniedException.class);
    }

    @Test
    @DisplayName("TE-04: Cross-Tavern IDOR returns TavernNotFoundException (404)")
    void crossTavernIdorReturns404() {
        UUID otherTavernId = UUID.randomUUID();
        UUID spellId = UUID.randomUUID();
        Spell spellFromOtherTavern = new Spell(spellId, Ruleset.HOMEBREW, "slug", "Spell", "Magia",
                1, "EVOCATION", "1 ação", "9m", "V", "Instantânea", "Desc", "HOMEBREW",
                barkeeperId, null, otherTavernId, ModerationStatus.PUBLISHED, null, null);

        when(tavernRepository.findById(publicTavern.getId())).thenReturn(Optional.of(publicTavern));
        when(memberRepository.findByTavernIdAndUserId(publicTavern.getId(), barkeeperId)).thenReturn(Optional.of(barkeeper));
        when(referenceRepository.findSpellById(spellId)).thenReturn(Optional.of(spellFromOtherTavern));

        assertThatThrownBy(() -> homebrewService.deleteEntry(barkeeperId, publicTavern.getId(), "spells", spellId))
                .isInstanceOf(TavernNotFoundException.class);
    }

    @Test
    @DisplayName("TE-05 & TE-06: Attachment guard rejects PENDING/deleted homebrew; non-member blocked from PRIVATE Tavern")
    void attachmentGuardAndPrivateTavernReadAccess() {
        UUID guestId = UUID.randomUUID();
        Tavern priv = Tavern.create("Private", null, barkeeperId, TavernVisibility.PRIVATE, "secret", Instant.now());

        when(tavernRepository.findById(priv.getId())).thenReturn(Optional.of(priv));
        when(memberRepository.findByTavernIdAndUserId(priv.getId(), guestId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> homebrewService.listTavernCatalog(guestId, priv.getId(), "spells", null, null, 20))
                .isInstanceOf(TavernAccessDeniedException.class);

        Spell pendingSpell = new Spell(UUID.randomUUID(), Ruleset.HOMEBREW, "slug", "Pending", "Pendente",
                1, "EVOCATION", "1 ação", "9m", "V", "Instantânea", "Desc", "HOMEBREW",
                drunkardId, null, publicTavern.getId(), ModerationStatus.PENDING, null, null);
        assertThatThrownBy(() -> authHelper.validateAttachableHomebrew(
                pendingSpell.getTavernId(), drunkardId, true, pendingSpell.getModerationStatus(), pendingSpell.getDeletedAt()))
                .isInstanceOf(CharacterValidationException.class);

        Spell deletedSpell = new Spell(UUID.randomUUID(), Ruleset.HOMEBREW, "slug", "Deleted", "Deletada",
                1, "EVOCATION", "1 ação", "9m", "V", "Instantânea", "Desc", "HOMEBREW",
                drunkardId, null, publicTavern.getId(), ModerationStatus.PUBLISHED, null, Instant.now());
        assertThatThrownBy(() -> authHelper.validateAttachableHomebrew(
                deletedSpell.getTavernId(), drunkardId, true, deletedSpell.getModerationStatus(), deletedSpell.getDeletedAt()))
                .isInstanceOf(CharacterValidationException.class);
    }

    @Test
    @DisplayName("TP-04: Non-member queries PUBLISHED entries of PUBLIC Tavern")
    void nonMemberQueriesPublicTavern() {
        UUID guestId = UUID.randomUUID();
        Spell pubSpell = new Spell(UUID.randomUUID(), Ruleset.HOMEBREW, "slug", "Sunbeam", "Raio Solar",
                6, "EVOCATION", "1 ação", "18m", "V,S", "1 min", "Luz", "HOMEBREW",
                barkeeperId, null, publicTavern.getId(), ModerationStatus.PUBLISHED, "Strahd", null);

        when(tavernRepository.findById(publicTavern.getId())).thenReturn(Optional.of(publicTavern));
        when(referenceRepository.findTavernSpells(List.of(publicTavern.getId()), ModerationStatus.PUBLISHED, "Strahd", null, 20))
                .thenReturn(List.of(pubSpell));

        List<TavernHomebrewEntryResponse> results = homebrewService.listTavernCatalog(guestId, publicTavern.getId(), "spells", "Strahd", null, 20);
        assertThat(results).hasSize(1);
        assertThat(results.get(0).moduleTag()).isEqualTo("Strahd");
    }
}
