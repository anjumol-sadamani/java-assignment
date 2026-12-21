package com.fulfilment.application.monolith.fulfilment.domain.ports;

import com.fulfilment.application.monolith.fulfilment.domain.models.FulfilmentAssignment;
import java.util.List;

public interface FulfilmentStore {

  List<FulfilmentAssignment> getAll();

  List<FulfilmentAssignment> findByStore(Long storeId);

  List<FulfilmentAssignment> findByWarehouse(String warehouseBusinessUnitCode);

  boolean exists(Long storeId, Long productId, String warehouseBusinessUnitCode);

  void create(FulfilmentAssignment assignment);
}
