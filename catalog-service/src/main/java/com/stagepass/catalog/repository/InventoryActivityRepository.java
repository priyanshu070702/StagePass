package com.stagepass.catalog.repository;

import com.stagepass.catalog.domain.InventoryActivity;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;

public interface InventoryActivityRepository extends ReactiveMongoRepository<InventoryActivity, String> {
}
