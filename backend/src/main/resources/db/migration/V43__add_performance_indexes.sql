-- Partial and trigram indexes aligned with active catalog and tavern queries

CREATE INDEX IF NOT EXISTS idx_items_active_ruleset_name
    ON player_character.items (ruleset, name, id)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_spells_active_ruleset_name
    ON player_character.spells (ruleset, name, id)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_feats_active_ruleset_name
    ON player_character.feats (ruleset, name, id)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_archetypes_active_ruleset_name
    ON player_character.archetypes (ruleset, name, id)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_lineages_active_ruleset_name
    ON player_character.lineages (ruleset, name, id)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_subclasses_active_archetype
    ON player_character.subclasses (archetype_id, ruleset, name)
    WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_spells_name_trgm
    ON player_character.spells USING GIN (name gin_trgm_ops);

CREATE INDEX IF NOT EXISTS idx_feats_name_trgm
    ON player_character.feats USING GIN (name gin_trgm_ops);

CREATE INDEX IF NOT EXISTS idx_tavern_members_user_status
    ON player_character.tavern_members (user_id, status, tavern_id);

CREATE INDEX IF NOT EXISTS idx_taverns_active_visibility
    ON player_character.taverns (visibility, created_at DESC)
    WHERE deleted_at IS NULL;
