package com.dungeoneer.tavern.application.dto;

import com.dungeoneer.tavern.domain.model.TavernVisibility;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateTavernCommand(
        @NotBlank(message = "Tavern name is required")
        @Size(max = 120, message = "Tavern name must not exceed 120 characters")
        String name,

        @Size(max = 2000, message = "Tavern description must not exceed 2000 characters")
        String description,

        @NotNull(message = "Tavern visibility is required")
        TavernVisibility visibility
) {
}
