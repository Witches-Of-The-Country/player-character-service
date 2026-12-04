-- Performance indexes for character sheet child lookups and catalog queries

CREATE INDEX IF NOT EXISTS idx_character_items_character_id
    ON player_character.character_items(character_id);

CREATE INDEX IF NOT EXISTS idx_character_feats_character_id
    ON player_character.character_feats(character_id);

CREATE INDEX IF NOT EXISTS idx_items_ruleset_owner_name
    ON player_character.items(ruleset, owner_id, name, id);

CREATE INDEX IF NOT EXISTS idx_spells_ruleset_owner_name
    ON player_character.spells(ruleset, owner_id, name, id);

CREATE INDEX IF NOT EXISTS idx_feats_ruleset_owner_name
    ON player_character.feats(ruleset, owner_id, name, id);

CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE INDEX IF NOT EXISTS idx_items_name_trgm
    ON player_character.items USING GIN (name gin_trgm_ops);

CREATE INDEX IF NOT EXISTS idx_items_name_en_trgm
    ON player_character.items USING GIN (name_en gin_trgm_ops);
