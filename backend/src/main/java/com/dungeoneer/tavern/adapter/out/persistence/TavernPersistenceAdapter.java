package com.dungeoneer.tavern.adapter.out.persistence;

import com.dungeoneer.tavern.application.port.out.TavernRepositoryPort;
import com.dungeoneer.tavern.domain.model.Tavern;
import com.dungeoneer.tavern.domain.model.TavernVisibility;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class TavernPersistenceAdapter implements TavernRepositoryPort {

    private final SpringDataTavernRepository tavernRepository;

    public TavernPersistenceAdapter(SpringDataTavernRepository tavernRepository) {
        this.tavernRepository = tavernRepository;
    }

    @Override
    public Tavern save(Tavern tavern) {
        return tavernRepository.save(TavernJpaEntity.fromDomain(tavern)).toDomain();
    }

    @Override
    public Optional<Tavern> findById(UUID id) {
        return tavernRepository.findByIdAndDeletedAtIsNull(id).map(TavernJpaEntity::toDomain);
    }

    @Override
    public Optional<Tavern> findByIdForUpdate(UUID id) {
        return tavernRepository.findByIdForUpdate(id).map(TavernJpaEntity::toDomain);
    }

    @Override
    public Optional<Tavern> findByInviteCode(String inviteCode) {
        return tavernRepository.findByInviteCodeAndDeletedAtIsNull(inviteCode).map(TavernJpaEntity::toDomain);
    }

    @Override
    public List<Tavern> findAllPublic() {
        return tavernRepository.findByVisibilityAndDeletedAtIsNullOrderByCreatedAtDesc(TavernVisibility.PUBLIC)
                .stream()
                .map(TavernJpaEntity::toDomain)
                .toList();
    }

    @Override
    public List<Tavern> findByMemberUserId(UUID userId) {
        return tavernRepository.findApprovedByMemberUserId(userId)
                .stream()
                .map(TavernJpaEntity::toDomain)
                .toList();
    }
}
