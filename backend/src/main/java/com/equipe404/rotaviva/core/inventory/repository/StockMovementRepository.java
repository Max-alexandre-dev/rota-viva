package com.equipe404.rotaviva.core.inventory.repository;

import com.equipe404.rotaviva.core.inventory.entity.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {
}
