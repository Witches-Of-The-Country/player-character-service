ALTER TABLE player_character.character_items
    ADD COLUMN IF NOT EXISTS action_charges JSONB NOT NULL DEFAULT '{}'::jsonb;
