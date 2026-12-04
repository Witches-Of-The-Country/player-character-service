package com.dungeoneer.tavern.application.port.in;

import com.dungeoneer.tavern.application.dto.JoinTavernCommand;
import com.dungeoneer.tavern.application.dto.TavernMemberResult;

import java.util.List;
import java.util.UUID;

public interface ManageTavernMembershipUseCase {

    TavernMemberResult requestJoin(UUID actorUserId, UUID tavernId, JoinTavernCommand command);

    TavernMemberResult requestJoinByInviteCode(UUID actorUserId, String inviteCode);

    List<TavernMemberResult> listMembers(UUID actorUserId, UUID tavernId);

    TavernMemberResult approveMember(UUID actorUserId, UUID tavernId, UUID memberId);

    TavernMemberResult rejectMember(UUID actorUserId, UUID tavernId, UUID memberId);

    TavernMemberResult promoteToWaiter(UUID actorUserId, UUID tavernId, UUID memberId);

    TavernMemberResult demoteToDrunkard(UUID actorUserId, UUID tavernId, UUID memberId);

    void removeMember(UUID actorUserId, UUID tavernId, UUID memberId);

    void leaveTavern(UUID actorUserId, UUID tavernId);
}
