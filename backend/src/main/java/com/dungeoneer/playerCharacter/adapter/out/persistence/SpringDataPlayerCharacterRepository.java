package com.dungeoneer.playerCharacter.adapter.out.persistence;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface SpringDataPlayerCharacterRepository extends JpaRepository<PlayerCharacterJpaEntity, UUID> {

    @Query("SELECT c.concentratingSpellId FROM PlayerCharacterJpaEntity c WHERE c.id = :id")
    Optional<UUID> findConcentratingSpellIdById(@Param("id") UUID id);

    @Override
    @EntityGraph(attributePaths = {"abilityScores", "classProgressions"})
    Optional<PlayerCharacterJpaEntity> findById(UUID id);

    @EntityGraph(attributePaths = {"abilityScores", "classProgressions"})
    Optional<PlayerCharacterJpaEntity> findByIdAndUserId(UUID id, UUID userId);

    @EntityGraph(attributePaths = {"abilityScores", "classProgressions"})
    List<PlayerCharacterJpaEntity> findAllByUserIdOrderByUpdatedAtDesc(UUID userId);

    void deleteByIdAndUserId(UUID id, UUID userId);

    boolean existsByIdAndUserId(UUID id, UUID userId);
}
