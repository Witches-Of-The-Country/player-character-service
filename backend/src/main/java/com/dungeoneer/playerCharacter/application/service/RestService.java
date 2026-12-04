package com.dungeoneer.playerCharacter.application.service;

import com.dungeoneer.playerCharacter.adapter.out.persistence.CharacterSpellJpaEntity;
import com.dungeoneer.playerCharacter.adapter.out.persistence.CharacterSpellSlotJpaEntity;
import com.dungeoneer.playerCharacter.adapter.out.persistence.SpringDataCharacterSpellRepository;
import com.dungeoneer.playerCharacter.adapter.out.persistence.SpringDataCharacterSpellSlotRepository;
import com.dungeoneer.playerCharacter.application.dto.CharacterSheetResult;
import com.dungeoneer.playerCharacter.application.dto.RestCommand;
import com.dungeoneer.playerCharacter.application.port.in.RestUseCase;
import com.dungeoneer.playerCharacter.application.port.out.PlayerCharacterRepositoryPort;
import com.dungeoneer.playerCharacter.application.port.out.ReferenceDataRepository;
import com.dungeoneer.playerCharacter.domain.exception.CharacterValidationException;
import com.dungeoneer.playerCharacter.domain.exception.RestValidationException;
import com.dungeoneer.playerCharacter.domain.model.Archetype;
import com.dungeoneer.playerCharacter.domain.model.CharacterFeat;
import com.dungeoneer.playerCharacter.domain.model.CharacterItem;
import com.dungeoneer.playerCharacter.domain.model.ClassProgression;
import com.dungeoneer.playerCharacter.domain.model.Feat;
import com.dungeoneer.playerCharacter.domain.model.FeatChargeCalculator;
import com.dungeoneer.playerCharacter.domain.model.Item;
import com.dungeoneer.playerCharacter.domain.model.ItemGrantedAction;
import com.dungeoneer.playerCharacter.domain.model.MechanicalEffects;
import com.dungeoneer.playerCharacter.domain.model.PlayerCharacter;
import com.dungeoneer.playerCharacter.domain.model.RestType;
import com.dungeoneer.playerCharacter.domain.model.RulesEngine;
import com.dungeoneer.playerCharacter.domain.model.WeaponMechanics;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Service
@Transactional
public class RestService implements RestUseCase {

    @FunctionalInterface
    public interface DiceRoller {
        int roll(int sides);
    }

    private final PlayerCharacterRepositoryPort characterRepository;
    private final ReferenceDataRepository referenceDataRepository;
    private final CharacterSheetHydrator sheetHydrator;
    private final DiceRoller diceRoller;
    private final SpringDataCharacterSpellSlotRepository spellSlotRepository;
    private final SpringDataCharacterSpellRepository characterSpellRepository;

    @Autowired
    public RestService(
            PlayerCharacterRepositoryPort characterRepository,
            ReferenceDataRepository referenceDataRepository,
            CharacterSheetHydrator sheetHydrator,
            SpringDataCharacterSpellSlotRepository spellSlotRepository,
            SpringDataCharacterSpellRepository characterSpellRepository
    ) {
        this(characterRepository, referenceDataRepository, sheetHydrator,
                sides -> ThreadLocalRandom.current().nextInt(1, Math.max(1, sides) + 1),
                spellSlotRepository, characterSpellRepository);
    }

    public RestService(
            PlayerCharacterRepositoryPort characterRepository,
            ReferenceDataRepository referenceDataRepository,
            CharacterSheetHydrator sheetHydrator
    ) {
        this(characterRepository, referenceDataRepository, sheetHydrator,
                sides -> ThreadLocalRandom.current().nextInt(1, Math.max(1, sides) + 1), null, null);
    }

    public RestService(
            PlayerCharacterRepositoryPort characterRepository,
            ReferenceDataRepository referenceDataRepository,
            CharacterSheetHydrator sheetHydrator,
            DiceRoller diceRoller
    ) {
        this(characterRepository, referenceDataRepository, sheetHydrator, diceRoller, null, null);
    }

    public RestService(
            PlayerCharacterRepositoryPort characterRepository,
            ReferenceDataRepository referenceDataRepository,
            CharacterSheetHydrator sheetHydrator,
            DiceRoller diceRoller,
            SpringDataCharacterSpellSlotRepository spellSlotRepository,
            SpringDataCharacterSpellRepository characterSpellRepository
    ) {
        this.characterRepository = characterRepository;
        this.referenceDataRepository = referenceDataRepository;
        this.sheetHydrator = sheetHydrator;
        this.diceRoller = diceRoller != null ? diceRoller : sides -> ThreadLocalRandom.current().nextInt(1, Math.max(1, sides) + 1);
        this.spellSlotRepository = spellSlotRepository;
        this.characterSpellRepository = characterSpellRepository;
    }

    @Override
    public CharacterSheetResult takeRest(UUID characterId, UUID userId, RestCommand command) {
        PlayerCharacter character = getCharacter(characterId, userId);

        if (character.getHitPointsCurrent() <= 0) {
            throw new CharacterValidationException("Dead or unconscious characters (0 HP) cannot take a rest.");
        }

        RestType type = command.restType();
        RulesEngine rulesEngine = RulesEngine.forRuleset(character.getRuleset());
        int proficiencyBonus = rulesEngine.calculateProficiencyBonus(character.getLevel());

        PlayerCharacter characterToSave = character;

        if (type == RestType.LONG) {
            // Long Rest:
            // 1. Restore current HP to max HP (PRESERVING temporary hit points)
            characterToSave = characterToSave.withCurrentHp(character.getHitPointsMax());

            // 2. Hit Dice recovery: half of total character level rounded down, min 1
            int diceToRecover = rulesEngine.calculateHitDiceRecovery(character.getLevel());
            List<ClassProgression> updatedProgressions = new ArrayList<>();
            for (ClassProgression cp : character.getClassProgressions()) {
                if (diceToRecover <= 0 || cp.getHitDiceSpent() <= 0) {
                    updatedProgressions.add(cp);
                } else {
                    int recoverFromThis = Math.min(diceToRecover, cp.getHitDiceSpent());
                    updatedProgressions.add(cp.recoverHitDice(recoverFromThis));
                    diceToRecover -= recoverFromThis;
                }
            }
            characterToSave = characterToSave.withClassProgressions(updatedProgressions);

            // 3. Exhaustion recovery: decrement by 1, minimum 0
            int newExhaustion = rulesEngine.calculateExhaustionRecovery(character.getExhaustion());
            characterToSave = characterToSave.withExhaustion(newExhaustion);

            // 4. Recover feat charges configured for long rest
            List<CharacterFeat> updatedFeats = recoverFeats(characterId, character, RestType.LONG, proficiencyBonus);
            characterToSave = characterToSave.withFeats(updatedFeats);

            // 5. Restore spell slots & innate free casts (all restored on Long Rest)
            recoverSpellSlotsAndInnateCasts(characterId, RestType.LONG);
            characterToSave = characterToSave.withItems(recoverItemActions(characterToSave, RestType.LONG));

        } else if (type == RestType.SHORT) {
            // Short Rest:
            int conModifier = character.getAbilityScores() != null ? character.getAbilityScores().getConstitutionModifier() : 0;
            int totalHealed = 0;

            if (command.hitDiceSpends() != null && !command.hitDiceSpends().isEmpty()) {
                Map<UUID, ClassProgression> progressionMap = new LinkedHashMap<>();
                for (ClassProgression cp : character.getClassProgressions()) {
                    progressionMap.put(cp.getId(), cp);
                }

                for (RestCommand.HitDiceSpendRequest spendReq : command.hitDiceSpends()) {
                    ClassProgression cp = progressionMap.get(spendReq.classProgressionId());
                    if (cp == null) {
                        throw new RestValidationException("Class progression not found: " + spendReq.classProgressionId());
                    }
                    if (spendReq.count() > cp.getAvailableHitDice()) {
                        throw new RestValidationException(
                                "Cannot spend " + spendReq.count() + " Hit Dice. Only " + cp.getAvailableHitDice() + " available for class progression " + cp.getId()
                        );
                    }

                    int dieValue = 8;
                    if (referenceDataRepository != null) {
                        Archetype archetype = referenceDataRepository.findArchetypeById(cp.getArchetypeId()).orElse(null);
                        if (archetype != null && archetype.getHitDice() != null) {
                            dieValue = archetype.getHitDice().getDieValue();
                        }
                    }

                    for (int i = 0; i < spendReq.count(); i++) {
                        int roll = diceRoller.roll(dieValue);
                        int healedThisDie = rulesEngine.calculateHitDieHealing(roll, conModifier);
                        totalHealed += healedThisDie;
                    }

                    progressionMap.put(cp.getId(), cp.spendHitDice(spendReq.count()));
                }

                characterToSave = characterToSave.withClassProgressions(new ArrayList<>(progressionMap.values()));
            } else if (command.hpHealed() != null && command.hpHealed() > 0) {
                totalHealed = command.hpHealed();
            }

            int newHp = Math.min(character.getHitPointsMax(), character.getHitPointsCurrent() + totalHealed);
            characterToSave = characterToSave.withCurrentHp(newHp);

            // Recover feat charges configured for short rest
            List<CharacterFeat> updatedFeats = recoverFeats(characterId, character, RestType.SHORT, proficiencyBonus);
            characterToSave = characterToSave.withFeats(updatedFeats);

            // Recover Pact Magic slots & SHORT_REST innate free casts
            recoverSpellSlotsAndInnateCasts(characterId, RestType.SHORT);
            characterToSave = characterToSave.withItems(recoverItemActions(characterToSave, RestType.SHORT));
        }

        characterRepository.save(characterToSave);

        PlayerCharacter fresh = getCharacter(characterId, userId);
        return sheetHydrator.hydrate(fresh);
    }

    private void recoverSpellSlotsAndInnateCasts(UUID characterId, RestType restType) {
        if (spellSlotRepository != null) {
            List<CharacterSpellSlotJpaEntity> slots = spellSlotRepository.findByCharacterIdOrderBySlotTypeAscSpellLevelAsc(characterId);
            List<CharacterSpellSlotJpaEntity> updatedSlots = new ArrayList<>();
            for (CharacterSpellSlotJpaEntity slot : slots) {
                boolean shouldReset = restType == RestType.LONG || "PACT".equalsIgnoreCase(slot.getSlotType());
                if (shouldReset && slot.getSlotsUsed() > 0) {
                    slot.setSlotsUsed(0);
                    updatedSlots.add(slot);
                }
            }
            if (!updatedSlots.isEmpty()) {
                spellSlotRepository.saveAll(updatedSlots);
            }
        }
        if (characterSpellRepository != null) {
            List<CharacterSpellJpaEntity> spells = characterSpellRepository.findByCharacterId(characterId);
            List<CharacterSpellJpaEntity> updatedSpells = new ArrayList<>();
            for (CharacterSpellJpaEntity entry : spells) {
                if (entry.getFreeCastsMax() == null || entry.getResetOn() == null) {
                    continue;
                }
                String resetOn = entry.getResetOn().trim().toUpperCase();
                boolean shouldReset = "SHORT_REST".equals(resetOn)
                        || (restType == RestType.LONG && "LONG_REST".equals(resetOn));
                if (shouldReset && !entry.getFreeCastsMax().equals(entry.getFreeCastsRemaining())) {
                    entry.setFreeCastsRemaining(entry.getFreeCastsMax());
                    updatedSpells.add(entry);
                }
            }
            if (!updatedSpells.isEmpty()) {
                characterSpellRepository.saveAll(updatedSpells);
            }
        }
    }

    @Override
    public CharacterSheetResult useFeat(UUID characterId, UUID userId, UUID characterFeatId) {
        PlayerCharacter character = getCharacter(characterId, userId);
        CharacterFeat feat = characterRepository.findFeatsByCharacterId(characterId).stream()
                .filter(cf -> cf.getId().equals(characterFeatId))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Character feat not found: " + characterFeatId));

        CharacterFeat workingFeat = feat;
        if (workingFeat.getMaxCharges() == null) {
            Feat featDef = referenceDataRepository != null
                    ? referenceDataRepository.findFeatById(workingFeat.getFeatId()).orElse(null)
                    : null;
            MechanicalEffects effects = featDef != null ? featDef.getMechanicalEffects() : null;
            if (effects != null) {
                RulesEngine rulesEngine = RulesEngine.forRuleset(character.getRuleset());
                int pb = rulesEngine.calculateProficiencyBonus(character.getLevel());
                Integer calculatedMax = FeatChargeCalculator.calculateMaxCharges(
                        effects,
                        character.getAbilityScores(),
                        pb,
                        character.getLevel()
                );
                if (calculatedMax != null && calculatedMax > 0) {
                    workingFeat = workingFeat.withMaxCharges(calculatedMax);
                    if (workingFeat.getCurrentCharges() == null) {
                        workingFeat = workingFeat.withCurrentCharges(calculatedMax);
                    }
                }
            }
        }

        if (workingFeat.getMaxCharges() != null && workingFeat.getMaxCharges() > 0) {
            if (workingFeat.getCurrentCharges() == null || workingFeat.getCurrentCharges() <= 0) {
                throw new IllegalStateException("No charges remaining for feat");
            }
            characterRepository.saveCharacterFeat(workingFeat.withCurrentCharges(workingFeat.getCurrentCharges() - 1));
        }

        PlayerCharacter fresh = getCharacter(characterId, userId);
        return sheetHydrator.hydrate(fresh);
    }

    private List<CharacterFeat> recoverFeats(UUID characterId, PlayerCharacter character, RestType restType, int proficiencyBonus) {
        List<CharacterFeat> feats = character.getFeats() != null && !character.getFeats().isEmpty()
                ? character.getFeats()
                : characterRepository.findFeatsByCharacterId(characterId);
        Map<UUID, Feat> featDefs = referenceDataRepository != null && !feats.isEmpty()
                ? ReferenceBatchHelper.resolve(
                        feats.stream().map(CharacterFeat::getFeatId).toList(),
                        referenceDataRepository::findFeatsByIds,
                        referenceDataRepository::findFeatById)
                : Map.of();
        List<CharacterFeat> updatedFeats = new ArrayList<>();
        for (CharacterFeat feat : feats) {
            Feat featDef = featDefs.get(feat.getFeatId());
            MechanicalEffects effects = featDef != null ? featDef.getMechanicalEffects() : null;

            CharacterFeat workingFeat = feat;
            if (workingFeat.getMaxCharges() == null && effects != null) {
                Integer calculatedMax = FeatChargeCalculator.calculateMaxCharges(
                        effects,
                        character.getAbilityScores(),
                        proficiencyBonus,
                        character.getLevel()
                );
                if (calculatedMax != null && calculatedMax > 0) {
                    workingFeat = workingFeat.withMaxCharges(calculatedMax);
                    if (workingFeat.getCurrentCharges() == null) {
                        workingFeat = workingFeat.withCurrentCharges(0);
                    }
                }
            }

            if (workingFeat.getMaxCharges() != null && workingFeat.getMaxCharges() > 0) {
                CharacterFeat recovered = workingFeat.recoverCharges(
                        restType,
                        effects,
                        character.getAbilityScores(),
                        proficiencyBonus,
                        character.getLevel(),
                        character.getRuleset()
                );
                characterRepository.saveCharacterFeat(recovered);
                updatedFeats.add(recovered);
            } else {
                updatedFeats.add(workingFeat);
            }
        }
        return updatedFeats;
    }

    @Override
    public CharacterSheetResult useItemAction(UUID characterId, UUID userId, UUID itemId, String actionName) {
        PlayerCharacter character = getCharacter(characterId, userId);
        if (actionName == null || actionName.isBlank()) {
            throw new CharacterValidationException("Action name is required.");
        }
        String targetName = actionName.trim();
        List<CharacterItem> items = character.getItems() != null && !character.getItems().isEmpty()
                ? character.getItems()
                : characterRepository.findItemsByCharacterId(characterId);
        CharacterItem targetCharItem = items.stream()
                .filter(ci -> ci.isEquipped() && (ci.getItemId().equals(itemId) || ci.getId().equals(itemId)))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Equipped item not found: " + itemId));

        Item itemDef = referenceDataRepository != null
                ? referenceDataRepository.findItemById(targetCharItem.getItemId()).orElse(null)
                : null;
        if (itemDef == null || !(itemDef.getMechanicalProperties() instanceof WeaponMechanics wep)) {
            throw new NoSuchElementException("Weapon mechanics not found for item: " + itemId);
        }

        ItemGrantedAction granted = wep.actions().stream()
                .filter(a -> a.name().equalsIgnoreCase(targetName))
                .findFirst()
                .orElseThrow(() -> new NoSuchElementException("Item action not found: " + targetName));

        if (granted.maxCharges() == null || granted.maxCharges() <= 0) {
            throw new CharacterValidationException("Item action does not use charges: " + targetName);
        }

        CharacterItem updated = targetCharItem.consumeActionCharge(granted.name(), granted.maxCharges());
        characterRepository.saveCharacterItem(updated);

        List<CharacterItem> updatedItems = items.stream()
                .map(ci -> ci.getId().equals(updated.getId()) ? updated : ci)
                .toList();
        return sheetHydrator.hydrate(character.withItems(updatedItems));
    }

    private List<CharacterItem> recoverItemActions(PlayerCharacter character, RestType restType) {
        List<CharacterItem> currentItems = character.getItems();
        if (currentItems == null || currentItems.isEmpty()) {
            currentItems = characterRepository.findItemsByCharacterId(character.getId());
        }
        if (currentItems == null || currentItems.isEmpty() || referenceDataRepository == null) {
            return currentItems == null ? List.of() : currentItems;
        }
        List<UUID> itemIdsToLookup = currentItems.stream()
                .filter(ci -> ci.getActionCharges() != null && !ci.getActionCharges().isEmpty())
                .map(CharacterItem::getItemId)
                .distinct()
                .toList();
        Map<UUID, Item> itemDefs = itemIdsToLookup.isEmpty()
                ? Map.of()
                : ReferenceBatchHelper.resolve(
                        itemIdsToLookup,
                        referenceDataRepository::findItemsByIds,
                        referenceDataRepository::findItemById);

        List<CharacterItem> updatedItems = new ArrayList<>(currentItems.size());
        for (CharacterItem charItem : currentItems) {
            if (charItem.getActionCharges() == null || charItem.getActionCharges().isEmpty()) {
                updatedItems.add(charItem);
                continue;
            }
            Item itemDef = itemDefs.get(charItem.getItemId());
            if (itemDef == null || !(itemDef.getMechanicalProperties() instanceof WeaponMechanics wep) || wep.actions().isEmpty()) {
                updatedItems.add(charItem);
                continue;
            }
            Map<String, Integer> nextCharges = new HashMap<>(charItem.getActionCharges());
            boolean changed = false;
            for (ItemGrantedAction action : wep.actions()) {
                if (action.maxCharges() == null || action.maxCharges() <= 0 || action.rechargeOn() == null) {
                    continue;
                }
                String recharge = action.rechargeOn().trim().toUpperCase();
                boolean shouldRecover = "SHORT_REST".equals(recharge)
                        || (restType == RestType.LONG && "LONG_REST".equals(recharge));
                if (shouldRecover && nextCharges.containsKey(action.name())) {
                    nextCharges.put(action.name(), action.maxCharges());
                    changed = true;
                }
            }
            updatedItems.add(changed ? charItem.withActionCharges(nextCharges) : charItem);
        }
        return updatedItems;
    }

    private PlayerCharacter getCharacter(UUID characterId, UUID userId) {
        return characterRepository.findByIdAndUserId(characterId, userId)
                .orElseThrow(() -> new NoSuchElementException("Character not found: " + characterId));
    }
}
