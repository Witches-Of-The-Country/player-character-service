package com.dungeoneer.playerCharacter.domain.model;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Pure domain parser normalizing freeform item weight strings (e.g. "1,5 kg", "10 lb", "—")
 * into kilograms using the D&D PT-BR standard (1 lb = 0.5 kg).
 */
public final class ItemWeightParser {

    private static final Pattern NUMBER_PATTERN = Pattern.compile("(-?\\d+(?:[.,]\\d+)?)");

    private ItemWeightParser() {
    }

    /**
     * Parses a raw weight string into kilograms.
     * Returns 0.0 for null, blank, dash ("—"), negative, or unparseable values.
     */
    public static double parseToKg(String rawWeight) {
        if (rawWeight == null || rawWeight.isBlank()) {
            return 0.0;
        }
        String trimmed = rawWeight.trim();
        Matcher matcher = NUMBER_PATTERN.matcher(trimmed);
        if (!matcher.find()) {
            return 0.0;
        }
        String numericToken = matcher.group(1).replace(',', '.');
        double value;
        try {
            value = Double.parseDouble(numericToken);
        } catch (NumberFormatException ex) {
            return 0.0;
        }
        if (value <= 0.0 || !Double.isFinite(value)) {
            return 0.0;
        }

        String lower = trimmed.toLowerCase(Locale.ROOT);
        double kg = lower.contains("lb") ? value * 0.5 : value;
        return roundKg(kg);
    }

    /**
     * Rounds a kilogram value to 2 decimal places to avoid binary floating-point artifacts.
     */
    public static double roundKg(double kg) {
        if (kg <= 0.0 || !Double.isFinite(kg)) {
            return 0.0;
        }
        return Math.round(kg * 100.0) / 100.0;
    }
}
