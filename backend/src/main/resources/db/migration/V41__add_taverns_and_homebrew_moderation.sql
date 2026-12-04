-- V41: Add Taverns, Tavern Members, and Homebrew Moderation columns across reference tables

CREATE TABLE IF NOT EXISTS player_character.taverns (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(120) NOT NULL,
    description TEXT,
    owner_id    UUID NOT NULL,
    visibility  VARCHAR(20) NOT NULL DEFAULT 'PUBLIC' CHECK (visibility IN ('PUBLIC', 'PRIVATE')),
    invite_code VARCHAR(64) UNIQUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted_at  TIMESTAMPTZ NULL
);

CREATE INDEX IF NOT EXISTS idx_taverns_visibility_deleted
    ON player_character.taverns (visibility, deleted_at);

CREATE INDEX IF NOT EXISTS idx_taverns_owner
    ON player_character.taverns (owner_id)
    WHERE deleted_at IS NULL;

CREATE TABLE IF NOT EXISTS player_character.tavern_members (
    id         UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tavern_id  UUID NOT NULL REFERENCES player_character.taverns(id) ON DELETE CASCADE,
    user_id    UUID NOT NULL,
    role       VARCHAR(20) NOT NULL CHECK (role IN ('BARKEEPER', 'WAITER', 'DRUNKARD')),
    status     VARCHAR(20) NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    joined_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_tavern_members_tavern_user UNIQUE (tavern_id, user_id)
);

CREATE INDEX IF NOT EXISTS idx_tavern_members_tavern_status
    ON player_character.tavern_members (tavern_id, status);

CREATE INDEX IF NOT EXISTS idx_tavern_members_user_status
    ON player_character.tavern_members (user_id, status);

-- Extend all 8 reference tables with Tavern & Moderation columns
ALTER TABLE player_character.spells
    ADD COLUMN IF NOT EXISTS tavern_id UUID NULL REFERENCES player_character.taverns(id),
    ADD COLUMN IF NOT EXISTS moderation_status VARCHAR(30) NULL,
    ADD COLUMN IF NOT EXISTS module_tag VARCHAR(80) NULL,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ NULL;

ALTER TABLE player_character.feats
    ADD COLUMN IF NOT EXISTS tavern_id UUID NULL REFERENCES player_character.taverns(id),
    ADD COLUMN IF NOT EXISTS moderation_status VARCHAR(30) NULL,
    ADD COLUMN IF NOT EXISTS module_tag VARCHAR(80) NULL,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ NULL;

ALTER TABLE player_character.items
    ADD COLUMN IF NOT EXISTS tavern_id UUID NULL REFERENCES player_character.taverns(id),
    ADD COLUMN IF NOT EXISTS moderation_status VARCHAR(30) NULL,
    ADD COLUMN IF NOT EXISTS module_tag VARCHAR(80) NULL,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ NULL;

ALTER TABLE player_character.archetypes
    ADD COLUMN IF NOT EXISTS tavern_id UUID NULL REFERENCES player_character.taverns(id),
    ADD COLUMN IF NOT EXISTS moderation_status VARCHAR(30) NULL,
    ADD COLUMN IF NOT EXISTS module_tag VARCHAR(80) NULL,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ NULL;

ALTER TABLE player_character.subclasses
    ADD COLUMN IF NOT EXISTS tavern_id UUID NULL REFERENCES player_character.taverns(id),
    ADD COLUMN IF NOT EXISTS moderation_status VARCHAR(30) NULL,
    ADD COLUMN IF NOT EXISTS module_tag VARCHAR(80) NULL,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ NULL;

ALTER TABLE player_character.lineages
    ADD COLUMN IF NOT EXISTS tavern_id UUID NULL REFERENCES player_character.taverns(id),
    ADD COLUMN IF NOT EXISTS moderation_status VARCHAR(30) NULL,
    ADD COLUMN IF NOT EXISTS module_tag VARCHAR(80) NULL,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ NULL;

ALTER TABLE player_character.backgrounds
    ADD COLUMN IF NOT EXISTS tavern_id UUID NULL REFERENCES player_character.taverns(id),
    ADD COLUMN IF NOT EXISTS moderation_status VARCHAR(30) NULL,
    ADD COLUMN IF NOT EXISTS module_tag VARCHAR(80) NULL,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ NULL;

ALTER TABLE player_character.status_effects
    ADD COLUMN IF NOT EXISTS tavern_id UUID NULL REFERENCES player_character.taverns(id),
    ADD COLUMN IF NOT EXISTS moderation_status VARCHAR(30) NULL,
    ADD COLUMN IF NOT EXISTS module_tag VARCHAR(80) NULL,
    ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ NULL;

CREATE INDEX IF NOT EXISTS idx_spells_tavern_mod ON player_character.spells (tavern_id, moderation_status, deleted_at);
CREATE INDEX IF NOT EXISTS idx_feats_tavern_mod ON player_character.feats (tavern_id, moderation_status, deleted_at);
CREATE INDEX IF NOT EXISTS idx_items_tavern_mod ON player_character.items (tavern_id, moderation_status, deleted_at);
CREATE INDEX IF NOT EXISTS idx_archetypes_tavern_mod ON player_character.archetypes (tavern_id, moderation_status, deleted_at);
CREATE INDEX IF NOT EXISTS idx_subclasses_tavern_mod ON player_character.subclasses (tavern_id, moderation_status, deleted_at);
CREATE INDEX IF NOT EXISTS idx_lineages_tavern_mod ON player_character.lineages (tavern_id, moderation_status, deleted_at);
CREATE INDEX IF NOT EXISTS idx_backgrounds_tavern_mod ON player_character.backgrounds (tavern_id, moderation_status, deleted_at);
CREATE INDEX IF NOT EXISTS idx_status_effects_tavern_mod ON player_character.status_effects (tavern_id, moderation_status, deleted_at);

-- Backfill legacy HOMEBREW rows into a default migrated Tavern per distinct owner_id (preserving all UUIDs)
DO $$
DECLARE
    v_legacy_system_owner CONSTANT UUID := '00000000-0000-0000-0000-000000000000'::UUID;
    rec RECORD;
    v_tavern_id UUID;
BEGIN
    FOR rec IN
        SELECT DISTINCT COALESCE(owner_id, v_legacy_system_owner) AS effective_owner_id
        FROM (
            SELECT owner_id FROM player_character.spells WHERE (ruleset = 'HOMEBREW' OR source = 'HOMEBREW') AND tavern_id IS NULL
            UNION
            SELECT owner_id FROM player_character.feats WHERE (ruleset = 'HOMEBREW' OR source = 'HOMEBREW') AND tavern_id IS NULL
            UNION
            SELECT owner_id FROM player_character.items WHERE (ruleset = 'HOMEBREW' OR source = 'HOMEBREW') AND tavern_id IS NULL
            UNION
            SELECT owner_id FROM player_character.archetypes WHERE (ruleset = 'HOMEBREW' OR source = 'HOMEBREW') AND tavern_id IS NULL
            UNION
            SELECT owner_id FROM player_character.subclasses WHERE (ruleset = 'HOMEBREW' OR source = 'HOMEBREW') AND tavern_id IS NULL
            UNION
            SELECT owner_id FROM player_character.lineages WHERE (ruleset = 'HOMEBREW' OR source = 'HOMEBREW') AND tavern_id IS NULL
            UNION
            SELECT owner_id FROM player_character.backgrounds WHERE (ruleset = 'HOMEBREW' OR source = 'HOMEBREW') AND tavern_id IS NULL
            UNION
            SELECT owner_id FROM player_character.status_effects WHERE (ruleset = 'HOMEBREW' OR source = 'HOMEBREW') AND tavern_id IS NULL
        ) legacy_owners
    LOOP
        v_tavern_id := gen_random_uuid();

        INSERT INTO player_character.taverns (id, name, description, owner_id, visibility, invite_code)
        VALUES (
            v_tavern_id,
            'Taverna Legada',
            'Taverna criada automaticamente na migração de homebrews legados.',
            rec.effective_owner_id,
            'PRIVATE',
            NULL
        );

        INSERT INTO player_character.tavern_members (id, tavern_id, user_id, role, status)
        VALUES (
            gen_random_uuid(),
            v_tavern_id,
            rec.effective_owner_id,
            'BARKEEPER',
            'APPROVED'
        )
        ON CONFLICT (tavern_id, user_id) DO NOTHING;

        UPDATE player_character.spells
        SET tavern_id = v_tavern_id, moderation_status = 'PUBLISHED'
        WHERE (ruleset = 'HOMEBREW' OR source = 'HOMEBREW')
          AND tavern_id IS NULL
          AND COALESCE(owner_id, v_legacy_system_owner) = rec.effective_owner_id;

        UPDATE player_character.feats
        SET tavern_id = v_tavern_id, moderation_status = 'PUBLISHED'
        WHERE (ruleset = 'HOMEBREW' OR source = 'HOMEBREW')
          AND tavern_id IS NULL
          AND COALESCE(owner_id, v_legacy_system_owner) = rec.effective_owner_id;

        UPDATE player_character.items
        SET tavern_id = v_tavern_id, moderation_status = 'PUBLISHED'
        WHERE (ruleset = 'HOMEBREW' OR source = 'HOMEBREW')
          AND tavern_id IS NULL
          AND COALESCE(owner_id, v_legacy_system_owner) = rec.effective_owner_id;

        UPDATE player_character.archetypes
        SET tavern_id = v_tavern_id, moderation_status = 'PUBLISHED'
        WHERE (ruleset = 'HOMEBREW' OR source = 'HOMEBREW')
          AND tavern_id IS NULL
          AND COALESCE(owner_id, v_legacy_system_owner) = rec.effective_owner_id;

        UPDATE player_character.subclasses
        SET tavern_id = v_tavern_id, moderation_status = 'PUBLISHED'
        WHERE (ruleset = 'HOMEBREW' OR source = 'HOMEBREW')
          AND tavern_id IS NULL
          AND COALESCE(owner_id, v_legacy_system_owner) = rec.effective_owner_id;

        UPDATE player_character.lineages
        SET tavern_id = v_tavern_id, moderation_status = 'PUBLISHED'
        WHERE (ruleset = 'HOMEBREW' OR source = 'HOMEBREW')
          AND tavern_id IS NULL
          AND COALESCE(owner_id, v_legacy_system_owner) = rec.effective_owner_id;

        UPDATE player_character.backgrounds
        SET tavern_id = v_tavern_id, moderation_status = 'PUBLISHED'
        WHERE (ruleset = 'HOMEBREW' OR source = 'HOMEBREW')
          AND tavern_id IS NULL
          AND COALESCE(owner_id, v_legacy_system_owner) = rec.effective_owner_id;

        UPDATE player_character.status_effects
        SET tavern_id = v_tavern_id, moderation_status = 'PUBLISHED'
        WHERE (ruleset = 'HOMEBREW' OR source = 'HOMEBREW')
          AND tavern_id IS NULL
          AND COALESCE(owner_id, v_legacy_system_owner) = rec.effective_owner_id;
    END LOOP;
END $$;
