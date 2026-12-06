package com.rentalvisualba.inventory.repository;

import com.rentalvisualba.inventory.entity.InventoryItemView;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface InventoryItemViewRepository
    extends JpaRepository<InventoryItemView, String>, JpaSpecificationExecutor<InventoryItemView> {}
