-- V40: Fix misclassified SRD item categories (clothing, magic weapons/armors, ammunition, mounts/vehicles) and backfill default_slot

-- 1. Restore wearable clothing (túnica, vestes, roupas, fantasia) from MISC back to EQUIPMENT with CHEST slot
UPDATE player_character.items
SET item_category = 'EQUIPMENT',
    default_slot = 'CHEST'
WHERE (
    slug LIKE 'robes-%'
    OR slug LIKE 'vestments-%'
    OR slug LIKE 'clothes-%'
    OR LOWER(name) ~* '(^t[úu]nica\b|\bvestes\b|\broupas\b|\bfantasia\b|\brobes\b|\bvestments\b|\bclothes\b)'
)
  AND item_category IN ('MISC', 'EQUIPMENT', 'ADVENTURING_GEAR', 'MAGIC');

-- 2. Normalize MAGIC weapons (item_type = 'Arma') to WEAPON
UPDATE player_character.items
SET item_category = 'WEAPON'
WHERE item_category = 'MAGIC'
  AND LOWER(item_type) IN ('arma', 'weapon');

-- 3. Normalize MAGIC armors/shields (item_type = 'Armadura') to ARMOR + default_slot
UPDATE player_character.items
SET item_category = 'ARMOR',
    default_slot = CASE
        WHEN LOWER(name) ~* '(escudo|shield)' THEN 'LEFT_HAND'
        ELSE 'CHEST'
    END
WHERE item_category = 'MAGIC'
  AND LOWER(item_type) IN ('armadura', 'armor', 'escudo', 'shield');

-- 4. Reclassify Ammunition and Mounts/Vehicles to MISC (non-equippable)
UPDATE player_character.items
SET item_category = 'MISC',
    default_slot = NULL
WHERE LOWER(item_type) IN ('munição', 'municao', 'ammunition', 'montaria e veículo', 'montaria e veiculo', 'mount', 'vehicle');

-- Ensure any character_items pointing to newly reclassified MISC items are unequipped
UPDATE player_character.character_items ci
SET is_equipped = FALSE,
    equipped_slot = NULL
FROM player_character.items i
WHERE ci.item_id = i.id
  AND i.item_category = 'MISC'
  AND (ci.is_equipped = TRUE OR ci.equipped_slot IS NOT NULL);

-- 5. Backfill default_slot for wearable WONDROUS and EQUIPMENT items where default_slot is NULL
UPDATE player_character.items
SET default_slot = CASE
    WHEN LOWER(name) ~* '(t[úu]nica|veste|roupa|fantasia|robe|vestment|clothes)' THEN 'CHEST'
    WHEN LOWER(name) ~* '(bota|boot|sapato|sand[áa]lia)' THEN 'BOOTS'
    WHEN LOWER(name) ~* '(luva|manopla|bra[çc]adeira|gauntlet|bracer|glove)' THEN 'GLOVES'
    WHEN LOWER(name) ~* '(capacete|elmo|tiara|diadema|chap[ée]u|coroa|helm|headband|circlet|hat)' THEN 'HELMET'
    WHEN LOWER(name) ~* '(cal[çc]a|perneira|greva|greave)' THEN 'PANTS'
    WHEN LOWER(name) ~* '(capa|manto|cloak|cape|mantle)' THEN 'CLOAK'
    WHEN LOWER(name) ~* '(colar|amuleto|medalh[ãa]o|amulet|necklace|periapt|broche|brooch)' THEN 'NECKLACE'
    WHEN LOWER(name) ~* '(cinto|cintur[ãa]o|faixa|belt|girdle)' THEN 'TRINKET'
    ELSE default_slot
END
WHERE default_slot IS NULL
  AND item_category IN ('EQUIPMENT', 'WONDROUS');
