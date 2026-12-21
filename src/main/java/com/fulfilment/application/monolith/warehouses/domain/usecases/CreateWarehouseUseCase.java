package com.fulfilment.application.monolith.warehouses.domain.usecases;

import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.LocalDateTime;
import java.util.List;
import org.jboss.logging.Logger;

@ApplicationScoped
public class CreateWarehouseUseCase implements CreateWarehouseOperation {

  private static final Logger LOGGER = Logger.getLogger(CreateWarehouseUseCase.class);

  private final WarehouseStore warehouseStore;
  private final LocationResolver locationResolver;

  public CreateWarehouseUseCase(WarehouseStore warehouseStore, LocationResolver locationResolver) {
    this.warehouseStore = warehouseStore;
    this.locationResolver = locationResolver;
  }

  @Override
  public void create(Warehouse warehouse) {
    validateRequest(warehouse);
    validateBusinessUnitCodeIsFree(warehouse);
    validateLocation(warehouse);

    warehouse.createdAt = LocalDateTime.now();
    warehouseStore.create(warehouse);
    LOGGER.infof(
        "Warehouse %s created at location %s", warehouse.businessUnitCode, warehouse.location);
  }

  private void validateRequest(Warehouse warehouse) {
    if (warehouse.businessUnitCode == null
        || warehouse.location == null
        || warehouse.capacity == null
        || warehouse.stock == null) {
      throw new IllegalArgumentException(
          "Business unit code, location, capacity and stock are required");
    }
    if (warehouse.capacity < 0 || warehouse.stock < 0) {
      throw new IllegalArgumentException("Capacity and stock must not be negative");
    }
    if (warehouse.stock > warehouse.capacity) {
      throw new IllegalArgumentException(
          String.format(
              "Stock %d exceeds warehouse capacity %d", warehouse.stock, warehouse.capacity));
    }
  }

  private void validateBusinessUnitCodeIsFree(Warehouse warehouse) {
    if (warehouseStore.findByBusinessUnitCode(warehouse.businessUnitCode) != null) {
      throw new IllegalArgumentException(
          "Warehouse with business unit code " + warehouse.businessUnitCode + " already exists");
    }
  }

  private void validateLocation(Warehouse warehouse) {
    Location location = locationResolver.resolveByIdentifier(warehouse.location);
    if (location == null) {
      throw new IllegalArgumentException("Location " + warehouse.location + " does not exist");
    }

    List<Warehouse> activeAtLocation =
        warehouseStore.getAllActive().stream()
            .filter(w -> location.identification.equals(w.location))
            .toList();
    if (activeAtLocation.size() >= location.maxNumberOfWarehouses) {
      throw new IllegalArgumentException(
          String.format(
              "Location %s already has the maximum of %d warehouses",
              location.identification, location.maxNumberOfWarehouses));
    }

    int usedCapacity = activeAtLocation.stream().mapToInt(w -> w.capacity).sum();
    if (usedCapacity + warehouse.capacity > location.maxCapacity) {
      throw new IllegalArgumentException(
          String.format(
              "Capacity %d exceeds the remaining capacity %d of location %s",
              warehouse.capacity, location.maxCapacity - usedCapacity, location.identification));
    }
  }
}
