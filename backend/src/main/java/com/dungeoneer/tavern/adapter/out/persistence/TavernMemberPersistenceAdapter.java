package com.dungeoneer.tavern.adapter.out.persistence;

import com.dungeoneer.tavern.application.port.out.TavernMemberRepositoryPort;
import com.dungeoneer.tavern.domain.model.TavernMember;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class TavernMemberPersistenceAdapter implements TavernMemberRepositoryPort {

    private final SpringDataTavernMemberRepository memberRepository;

    public TavernMemberPersistenceAdapter(SpringDataTavernMemberRepository memberRepository) {
        this.memberRepository = memberRepository;
    }

    @Override
    public TavernMember save(TavernMember member) {
        return memberRepository.save(TavernMemberJpaEntity.fromDomain(member)).toDomain();
    }

    @Override
    public Optional<TavernMember> findById(UUID id) {
        return memberRepository.findById(id).map(TavernMemberJpaEntity::toDomain);
    }

    @Override
    public Optional<TavernMember> findByTavernIdAndUserId(UUID tavernId, UUID userId) {
        return memberRepository.findByTavernIdAndUserId(tavernId, userId).map(TavernMemberJpaEntity::toDomain);
    }

    @Override
    public Map<UUID, TavernMember> findByTavernIdsAndUserId(Collection<UUID> tavernIds, UUID userId) {
        if (tavernIds == null || tavernIds.isEmpty() || userId == null) {
            return Map.of();
        }
        return memberRepository.findByTavernIdInAndUserId(tavernIds, userId).stream()
                .map(TavernMemberJpaEntity::toDomain)
                .collect(Collectors.toMap(TavernMember::getTavernId, Function.identity(), (a, b) -> a));
    }

    @Override
    public List<TavernMember> findByTavernId(UUID tavernId) {
        return memberRepository.findByTavernIdOrderByJoinedAtAsc(tavernId)
                .stream()
                .map(TavernMemberJpaEntity::toDomain)
                .toList();
    }

    @Override
    public long countApprovedCollaborators(UUID tavernId) {
        return memberRepository.countApprovedCollaborators(tavernId);
    }

    @Override
    public Map<UUID, Long> countApprovedCollaboratorsByTavernIds(Collection<UUID> tavernIds) {
        if (tavernIds == null || tavernIds.isEmpty()) {
            return Map.of();
        }
        return memberRepository.countApprovedCollaboratorsByTavernIds(tavernIds).stream()
                .collect(Collectors.toMap(
                        SpringDataTavernMemberRepository.TavernCollaboratorCountProjection::getTavernId,
                        SpringDataTavernMemberRepository.TavernCollaboratorCountProjection::getCollaboratorCount,
                        (a, b) -> a
                ));
    }

    @Override
    public void delete(TavernMember member) {
        memberRepository.deleteById(member.getId());
    }
}
