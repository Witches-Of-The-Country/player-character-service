package com.dungeoneer.tavern.application.port.in;

import com.dungeoneer.tavern.application.dto.CreateTavernCommand;
import com.dungeoneer.tavern.application.dto.TavernResult;
import com.dungeoneer.tavern.application.dto.UpdateTavernCommand;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface ManageTavernUseCase {

    TavernResult createTavern(UUID actorUserId, Set<String> actorRoles, CreateTavernCommand command);

    List<TavernResult> listPublicTaverns(UUID actorUserId);

    List<TavernResult> listMyTaverns(UUID actorUserId);

    TavernResult getTavernDetails(UUID actorUserId, UUID tavernId, String inviteCode);

    TavernResult updateTavern(UUID actorUserId, UUID tavernId, UpdateTavernCommand command);

    TavernResult regenerateInviteCode(UUID actorUserId, UUID tavernId);

    void deleteTavern(UUID actorUserId, UUID tavernId);
}
