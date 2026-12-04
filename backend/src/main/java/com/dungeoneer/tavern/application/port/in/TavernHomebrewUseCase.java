package com.dungeoneer.tavern.application.port.in;

import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewArchetypeRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewFeatRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewItemRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewLineageRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewSpellRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewStatusEffectRequest;
import com.dungeoneer.playerCharacter.application.dto.CreateHomebrewSubclassRequest;
import com.dungeoneer.tavern.application.dto.TavernHomebrewEntryResponse;
import com.dungeoneer.tavern.application.dto.TavernPendingQueueResponse;

import java.util.List;
import java.util.UUID;

public interface TavernHomebrewUseCase {

    TavernHomebrewEntryResponse createSpell(UUID actorUserId, UUID tavernId, String moduleTag, CreateHomebrewSpellRequest request);

    TavernHomebrewEntryResponse updateSpell(UUID actorUserId, UUID tavernId, UUID id, String moduleTag, CreateHomebrewSpellRequest request);

    TavernHomebrewEntryResponse createFeat(UUID actorUserId, UUID tavernId, String moduleTag, CreateHomebrewFeatRequest request);

    TavernHomebrewEntryResponse updateFeat(UUID actorUserId, UUID tavernId, UUID id, String moduleTag, CreateHomebrewFeatRequest request);

    TavernHomebrewEntryResponse createItem(UUID actorUserId, UUID tavernId, String moduleTag, CreateHomebrewItemRequest request);

    TavernHomebrewEntryResponse updateItem(UUID actorUserId, UUID tavernId, UUID id, String moduleTag, CreateHomebrewItemRequest request);

    TavernHomebrewEntryResponse createArchetype(UUID actorUserId, UUID tavernId, String moduleTag, CreateHomebrewArchetypeRequest request);

    TavernHomebrewEntryResponse updateArchetype(UUID actorUserId, UUID tavernId, UUID id, String moduleTag, CreateHomebrewArchetypeRequest request);

    TavernHomebrewEntryResponse createSubclass(UUID actorUserId, UUID tavernId, String moduleTag, CreateHomebrewSubclassRequest request);

    TavernHomebrewEntryResponse updateSubclass(UUID actorUserId, UUID tavernId, UUID id, String moduleTag, CreateHomebrewSubclassRequest request);

    TavernHomebrewEntryResponse createLineage(UUID actorUserId, UUID tavernId, String moduleTag, CreateHomebrewLineageRequest request);

    TavernHomebrewEntryResponse updateLineage(UUID actorUserId, UUID tavernId, UUID id, String moduleTag, CreateHomebrewLineageRequest request);

    TavernHomebrewEntryResponse createStatusEffect(UUID actorUserId, UUID tavernId, String moduleTag, CreateHomebrewStatusEffectRequest request);

    TavernHomebrewEntryResponse updateStatusEffect(UUID actorUserId, UUID tavernId, UUID id, String moduleTag, CreateHomebrewStatusEffectRequest request);

    void deleteEntry(UUID actorUserId, UUID tavernId, String category, UUID id);

    TavernHomebrewEntryResponse approveEntry(UUID actorUserId, UUID tavernId, String category, UUID id);

    TavernHomebrewEntryResponse rejectEntry(UUID actorUserId, UUID tavernId, String category, UUID id);

    TavernPendingQueueResponse listPendingQueue(UUID actorUserId, UUID tavernId);

    List<TavernHomebrewEntryResponse> listTavernCatalog(UUID actorUserId, UUID tavernId, String category, String moduleTag, String q, int limit);

    List<TavernHomebrewEntryResponse> listModularCatalog(UUID actorUserId, List<UUID> tavernIds, String category, String moduleTag, String q, int limit);
}
