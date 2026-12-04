package com.dungeoneer.playerCharacter.adapter.out.persistence;

import jakarta.persistence.*;

import java.util.UUID;

@Entity
@Table(name = "spell_status_effects", schema = "player_character")
public class SpellStatusEffectJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "spell_id", nullable = false)
    private UUID spellId;

    @Column(name = "status_effect_id", nullable = false)
    private UUID statusEffectId;

    @Column(name = "trigger_type", nullable = false, length = 30)
    private String triggerType = "ON_FAILED_SAVE";

    @Column(name = "save_ability", length = 10)
    private String saveAbility;

    @Column(name = "duration_rounds")
    private Integer durationRounds;

    @Column(name = "repeat_save_end_of_turn", nullable = false)
    private boolean repeatSaveEndOfTurn;

    @Column(name = "target_type", nullable = false, length = 20)
    private String targetType = "TARGET";

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getSpellId() { return spellId; }
    public void setSpellId(UUID spellId) { this.spellId = spellId; }
    public UUID getStatusEffectId() { return statusEffectId; }
    public void setStatusEffectId(UUID statusEffectId) { this.statusEffectId = statusEffectId; }
    public String getTriggerType() { return triggerType; }
    public void setTriggerType(String triggerType) { this.triggerType = triggerType; }
    public String getSaveAbility() { return saveAbility; }
    public void setSaveAbility(String saveAbility) { this.saveAbility = saveAbility; }
    public Integer getDurationRounds() { return durationRounds; }
    public void setDurationRounds(Integer durationRounds) { this.durationRounds = durationRounds; }
    public boolean isRepeatSaveEndOfTurn() { return repeatSaveEndOfTurn; }
    public void setRepeatSaveEndOfTurn(boolean repeatSaveEndOfTurn) { this.repeatSaveEndOfTurn = repeatSaveEndOfTurn; }
    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType != null ? targetType : "TARGET"; }
}
