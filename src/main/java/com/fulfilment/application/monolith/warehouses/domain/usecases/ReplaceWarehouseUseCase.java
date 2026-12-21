package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.ReplaceWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.NoSuchElementException;
import java.util.Objects;
import org.jboss.logging.Logger;

@ApplicationScoped
public class ReplaceWarehouseUseCase implements ReplaceWarehouseOperation {

  private static final Logger LOGGER = Logger.getLogger(ReplaceWarehouseUseCase.class);

  private final WarehouseStore warehouseStore;
  private final ArchiveWarehouseOperation archiveWarehouseOperation;
  private final CreateWarehouseOperation createWarehouseOperation;

  public ReplaceWarehouseUseCase(
      WarehouseStore warehouseStore,
      ArchiveWarehouseOperation archiveWarehouseOperation,
      CreateWarehouseOperation createWarehouseOperation) {
    this.warehouseStore = warehouseStore;
    this.archiveWarehouseOperation = archiveWarehouseOperation;
    this.createWarehouseOperation = createWarehouseOperation;
  }

  @Override
  public void replace(Warehouse newWarehouse) {
    Warehouse current = warehouseStore.findByBusinessUnitCode(newWarehouse.businessUnitCode);
    if (current == null) {
      throw new NoSuchElementException(
          "Warehouse with business unit code " + newWarehouse.businessUnitCode + " does not exist");
    }
    if (newWarehouse.capacity == null || newWarehouse.capacity < current.stock) {
      throw new IllegalArgumentException(
          String.format(
              "Capacity %s cannot accommodate the stock %d of the replaced warehouse",
              newWarehouse.capacity, current.stock));
    }
    if (!Objects.equals(newWarehouse.stock, current.stock)) {
      throw new IllegalArgumentException(
          String.format(
              "Stock %s must match the stock %d of the replaced warehouse",
              newWarehouse.stock, current.stock));
    }

    archiveWarehouseOperation.archive(current);
    createWarehouseOperation.create(newWarehouse);
    LOGGER.infof("Warehouse %s replaced", newWarehouse.businessUnitCode);
  }
}
