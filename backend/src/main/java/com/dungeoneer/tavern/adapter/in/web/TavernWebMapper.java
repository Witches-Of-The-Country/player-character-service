package com.dungeoneer.tavern.adapter.in.web;

import com.dungeoneer.tavern.application.dto.CreateTavernCommand;
import com.dungeoneer.tavern.application.dto.JoinTavernCommand;
import com.dungeoneer.tavern.application.dto.TavernMemberResult;
import com.dungeoneer.tavern.application.dto.TavernResult;
import com.dungeoneer.tavern.application.dto.UpdateTavernCommand;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class TavernWebMapper {

    public CreateTavernCommand toCommand(CreateTavernRequest request) {
        return new CreateTavernCommand(request.name(), request.description(), request.visibility());
    }

    public UpdateTavernCommand toCommand(UpdateTavernRequest request) {
        return new UpdateTavernCommand(request.name(), request.description(), request.visibility());
    }

    public JoinTavernCommand toCommand(JoinTavernRequest request) {
        return new JoinTavernCommand(request != null ? request.inviteCode() : null);
    }

    public TavernResponse toResponse(TavernResult result) {
        return new TavernResponse(
                result.id(),
                result.name(),
                result.description(),
                result.ownerId(),
                result.visibility(),
                result.inviteCode(),
                result.createdAt(),
                result.updatedAt(),
                result.myRole(),
                result.myStatus(),
                result.collaboratorCount()
        );
    }

    public TavernMemberResponse toResponse(TavernMemberResult result) {
        return new TavernMemberResponse(
                result.id(),
                result.tavernId(),
                result.userId(),
                result.role(),
                result.status(),
                result.joinedAt(),
                result.updatedAt()
        );
    }

    public Set<String> parseRolesHeader(String rolesHeader) {
        if (rolesHeader == null || rolesHeader.isBlank()) {
            return Collections.emptySet();
        }
        return Arrays.stream(rolesHeader.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }
}
