package com.equipe404.rotaviva.core.needs.repository;

import com.equipe404.rotaviva.core.needs.entity.Need;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NeedRepository extends JpaRepository<Need, UUID> {

    boolean existsByCenterIdAndResourceId(UUID centerId, UUID resourceId);

    Optional<Need> findByCenterIdAndResourceId(UUID centerId, UUID resourceId);

    List<Need> findAllByCenterId(UUID centerId);

    List<Need> findAllByResourceId(UUID resourceId);
}
