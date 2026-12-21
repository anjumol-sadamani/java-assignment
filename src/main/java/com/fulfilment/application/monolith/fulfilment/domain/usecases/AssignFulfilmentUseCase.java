package com.fulfilment.application.monolith.fulfilment.domain.usecases;

import com.fulfilment.application.monolith.fulfilment.domain.exceptions.FulfilmentConflictException;
import com.fulfilment.application.monolith.fulfilment.domain.exceptions.FulfilmentNotFoundException;
import com.fulfilment.application.monolith.fulfilment.domain.exceptions.FulfilmentRuleViolationException;
import com.fulfilment.application.monolith.fulfilment.domain.models.FulfilmentAssignment;
import com.fulfilment.application.monolith.fulfilment.domain.ports.AssignFulfilmentOperation;
import com.fulfilment.application.monolith.fulfilment.domain.ports.FulfilmentStore;
import com.fulfilment.application.monolith.fulfilment.domain.ports.StoreProductLookup;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.jboss.logging.Logger;

@ApplicationScoped
public class AssignFulfilmentUseCase implements AssignFulfilmentOperation {

  static final int MAX_WAREHOUSES_PER_PRODUCT_AND_STORE = 2;
  static final int MAX_WAREHOUSES_PER_STORE = 3;
  static final int MAX_PRODUCTS_PER_WAREHOUSE = 5;

  private static final Logger LOGGER = Logger.getLogger(AssignFulfilmentUseCase.class);

  private final FulfilmentStore fulfilmentStore;
  private final WarehouseStore warehouseStore;
  private final StoreProductLookup storeProductLookup;

  public AssignFulfilmentUseCase(
      FulfilmentStore fulfilmentStore,
      WarehouseStore warehouseStore,
      StoreProductLookup storeProductLookup) {
    this.fulfilmentStore = fulfilmentStore;
    this.warehouseStore = warehouseStore;
    this.storeProductLookup = storeProductLookup;
  }

  @Override
  public void assign(FulfilmentAssignment assignment) {
    validateRequest(assignment);
    validateReferencesExist(assignment);
    validateNotDuplicate(assignment);

    // Links to archived warehouses are kept, but they no longer count towards the limits.
    List<FulfilmentAssignment> storeAssignments =
        activeOnly(fulfilmentStore.findByStore(assignment.storeId));
    validateWarehousesPerProductAndStore(assignment, storeAssignments);
    validateWarehousesPerStore(assignment, storeAssignments);
    validateProductsPerWarehouse(assignment);

    fulfilmentStore.create(assignment);
    LOGGER.infof(
        "Warehouse %s now fulfils product %d for store %d",
        assignment.warehouseBusinessUnitCode, assignment.productId, assignment.storeId);
  }

  private void validateRequest(FulfilmentAssignment assignment) {
    if (assignment.storeId == null
        || assignment.productId == null
        || assignment.warehouseBusinessUnitCode == null) {
      throw new FulfilmentRuleViolationException(
          "Store id, product id and warehouse business unit code are required");
    }
  }

  private void validateReferencesExist(FulfilmentAssignment assignment) {
    if (!storeProductLookup.storeExists(assignment.storeId)) {
      throw new FulfilmentNotFoundException(
          "Store with id " + assignment.storeId + " does not exist");
    }
    if (!storeProductLookup.productExists(assignment.productId)) {
      throw new FulfilmentNotFoundException(
          "Product with id " + assignment.productId + " does not exist");
    }
    if (warehouseStore.findByBusinessUnitCode(assignment.warehouseBusinessUnitCode) == null) {
      throw new FulfilmentNotFoundException(
          "Warehouse " + assignment.warehouseBusinessUnitCode + " does not exist or is archived");
    }
  }

  private void validateWarehousesPerProductAndStore(
      FulfilmentAssignment assignment, List<FulfilmentAssignment> storeAssignments) {
    Set<String> warehousesForProduct =
        storeAssignments.stream()
            .filter(a -> assignment.productId.equals(a.productId))
            .map(a -> a.warehouseBusinessUnitCode)
            .collect(Collectors.toSet());
    if (warehousesForProduct.size() >= MAX_WAREHOUSES_PER_PRODUCT_AND_STORE) {
      throw new FulfilmentRuleViolationException(
          String.format(
              "Product %d is already fulfilled by %d warehouses for store %d",
              assignment.productId, MAX_WAREHOUSES_PER_PRODUCT_AND_STORE, assignment.storeId));
    }
  }

  private void validateWarehousesPerStore(
      FulfilmentAssignment assignment, List<FulfilmentAssignment> storeAssignments) {
    Set<String> warehousesForStore =
        storeAssignments.stream().map(a -> a.warehouseBusinessUnitCode).collect(Collectors.toSet());
    // A warehouse that already serves the store is not a new warehouse for it.
    if (!warehousesForStore.contains(assignment.warehouseBusinessUnitCode)
        && warehousesForStore.size() >= MAX_WAREHOUSES_PER_STORE) {
      throw new FulfilmentRuleViolationException(
          String.format(
              "Store %d is already fulfilled by %d warehouses",
              assignment.storeId, MAX_WAREHOUSES_PER_STORE));
    }
  }

  private void validateProductsPerWarehouse(FulfilmentAssignment assignment) {
    // The warehouse itself is active (checked above), so all of its links count, for any store.
    Set<Long> productsInWarehouse =
        fulfilmentStore.findByWarehouse(assignment.warehouseBusinessUnitCode).stream()
            .map(a -> a.productId)
            .collect(Collectors.toSet());
    // A product the warehouse already stores (for another store) is not a new product type.
    if (!productsInWarehouse.contains(assignment.productId)
        && productsInWarehouse.size() >= MAX_PRODUCTS_PER_WAREHOUSE) {
      throw new FulfilmentRuleViolationException(
          String.format(
              "Warehouse %s already stores %d types of products",
              assignment.warehouseBusinessUnitCode, MAX_PRODUCTS_PER_WAREHOUSE));
    }
  }

  private void validateNotDuplicate(FulfilmentAssignment assignment) {
    if (fulfilmentStore.exists(
        assignment.storeId, assignment.productId, assignment.warehouseBusinessUnitCode)) {
      throw new FulfilmentConflictException(
          String.format(
              "Warehouse %s already fulfils product %d for store %d",
              assignment.warehouseBusinessUnitCode, assignment.productId, assignment.storeId));
    }
  }

  private List<FulfilmentAssignment> activeOnly(List<FulfilmentAssignment> assignments) {
    Set<String> activeWarehouses =
        warehouseStore.getAllActive().stream()
            .map(w -> w.businessUnitCode)
            .collect(Collectors.toSet());
    return assignments.stream()
        .filter(a -> activeWarehouses.contains(a.warehouseBusinessUnitCode))
        .toList();
  }
}
