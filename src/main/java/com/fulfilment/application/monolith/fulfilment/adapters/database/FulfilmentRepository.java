package com.fulfilment.application.monolith.fulfilment.adapters.database;

import com.fulfilment.application.monolith.fulfilment.domain.models.FulfilmentAssignment;
import com.fulfilment.application.monolith.fulfilment.domain.ports.FulfilmentStore;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

@ApplicationScoped
public class FulfilmentRepository
    implements FulfilmentStore, PanacheRepository<DbFulfilmentAssignment> {

  @Override
  public List<FulfilmentAssignment> getAll() {
    return listAll().stream().map(DbFulfilmentAssignment::toFulfilmentAssignment).toList();
  }

  @Override
  public List<FulfilmentAssignment> findByStore(Long storeId) {
    return list("storeId", storeId).stream()
        .map(DbFulfilmentAssignment::toFulfilmentAssignment)
        .toList();
  }

  @Override
  public List<FulfilmentAssignment> findByWarehouse(String warehouseBusinessUnitCode) {
    return list("warehouseBusinessUnitCode", warehouseBusinessUnitCode).stream()
        .map(DbFulfilmentAssignment::toFulfilmentAssignment)
        .toList();
  }

  @Override
  public boolean exists(Long storeId, Long productId, String warehouseBusinessUnitCode) {
    return count(
            "storeId = ?1 and productId = ?2 and warehouseBusinessUnitCode = ?3",
            storeId,
            productId,
            warehouseBusinessUnitCode)
        > 0;
  }

  @Override
  public void create(FulfilmentAssignment assignment) {
    var entity = new DbFulfilmentAssignment();
    entity.storeId = assignment.storeId;
    entity.productId = assignment.productId;
    entity.warehouseBusinessUnitCode = assignment.warehouseBusinessUnitCode;
    persist(entity);
    assignment.id = entity.id;
  }
}
