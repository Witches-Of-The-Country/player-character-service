-- Migration V35: Add target_type (TARGET | SELF) to spell_status_effects
ALTER TABLE player_character.spell_status_effects
    ADD COLUMN IF NOT EXISTS target_type VARCHAR(20) NOT NULL DEFAULT 'TARGET';
