package com.fulfilment.application.monolith.fulfilment.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.fulfilment.domain.exceptions.FulfilmentConflictException;
import com.fulfilment.application.monolith.fulfilment.domain.exceptions.FulfilmentNotFoundException;
import com.fulfilment.application.monolith.fulfilment.domain.exceptions.FulfilmentRuleViolationException;
import com.fulfilment.application.monolith.fulfilment.domain.models.FulfilmentAssignment;
import com.fulfilment.application.monolith.fulfilment.domain.ports.FulfilmentStore;
import com.fulfilment.application.monolith.fulfilment.domain.ports.StoreProductLookup;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class AssignFulfilmentUseCaseTest {

  private static final Long STORE = 1L;
  private static final Long PRODUCT = 10L;

  private FulfilmentStore fulfilmentStore;
  private WarehouseStore warehouseStore;
  private StoreProductLookup storeProductLookup;
  private AssignFulfilmentUseCase useCase;

  private final List<FulfilmentAssignment> existing = new ArrayList<>();

  @BeforeEach
  public void setUp() {
    fulfilmentStore = mock(FulfilmentStore.class);
    warehouseStore = mock(WarehouseStore.class);
    storeProductLookup = mock(StoreProductLookup.class);
    useCase = new AssignFulfilmentUseCase(fulfilmentStore, warehouseStore, storeProductLookup);

    when(storeProductLookup.storeExists(anyLong())).thenReturn(true);
    when(storeProductLookup.productExists(anyLong())).thenReturn(true);
    when(warehouseStore.findByBusinessUnitCode(any()))
        .thenAnswer(inv -> warehouse(inv.getArgument(0)));
    activeWarehouses("W1", "W2", "W3", "W4");

    when(fulfilmentStore.findByStore(anyLong()))
        .thenAnswer(
            inv -> existing.stream().filter(a -> a.storeId.equals(inv.getArgument(0))).toList());
    when(fulfilmentStore.findByWarehouse(any()))
        .thenAnswer(
            inv ->
                existing.stream()
                    .filter(a -> a.warehouseBusinessUnitCode.equals(inv.getArgument(0)))
                    .toList());
  }

  @Test
  public void testAssignsValidLink() {
    var assignment = link(STORE, PRODUCT, "W1");

    useCase.assign(assignment);

    verify(fulfilmentStore).create(assignment);
  }

  @Test
  public void testRejectsMissingFields() {
    assertRejected(
        FulfilmentRuleViolationException.class,
        link(STORE, null, "W1"),
        "Store id, product id and warehouse business unit code are required");
  }

  @Test
  public void testRejectsUnknownStoreProductOrWarehouse() {
    when(storeProductLookup.storeExists(99L)).thenReturn(false);
    when(storeProductLookup.productExists(99L)).thenReturn(false);
    when(warehouseStore.findByBusinessUnitCode("ARCHIVED")).thenReturn(null);

    assertRejected(
        FulfilmentNotFoundException.class,
        link(99L, PRODUCT, "W1"),
        "Store with id 99 does not exist");
    assertRejected(
        FulfilmentNotFoundException.class,
        link(STORE, 99L, "W1"),
        "Product with id 99 does not exist");
    assertRejected(
        FulfilmentNotFoundException.class,
        link(STORE, PRODUCT, "ARCHIVED"),
        "Warehouse ARCHIVED does not exist or is archived");
  }

  @Test
  public void testRejectsDuplicateLink() {
    when(fulfilmentStore.exists(STORE, PRODUCT, "W1")).thenReturn(true);

    assertRejected(
        FulfilmentConflictException.class,
        link(STORE, PRODUCT, "W1"),
        "Warehouse W1 already fulfils product 10 for store 1");
  }

  @Test
  public void testRejectsThirdWarehouseForSameProductAndStore() {
    existing(link(STORE, PRODUCT, "W1"), link(STORE, PRODUCT, "W2"));

    assertRejected(
        FulfilmentRuleViolationException.class,
        link(STORE, PRODUCT, "W3"),
        "Product 10 is already fulfilled by 2 warehouses for store 1");
  }

  @Test
  public void testSameProductCanUseOtherWarehousesForAnotherStore() {
    existing(link(STORE, PRODUCT, "W1"), link(STORE, PRODUCT, "W2"));
    var assignment = link(2L, PRODUCT, "W3");

    useCase.assign(assignment);

    verify(fulfilmentStore).create(assignment);
  }

  @Test
  public void testArchivedWarehousesDoNotCountTowardsProductLimit() {
    existing(link(STORE, PRODUCT, "W1"), link(STORE, PRODUCT, "OLD"));
    var assignment = link(STORE, PRODUCT, "W2");

    useCase.assign(assignment);

    verify(fulfilmentStore).create(assignment);
  }

  @Test
  public void testRejectsFourthWarehouseForStore() {
    existing(link(STORE, 11L, "W1"), link(STORE, 12L, "W2"), link(STORE, 13L, "W3"));

    assertRejected(
        FulfilmentRuleViolationException.class,
        link(STORE, PRODUCT, "W4"),
        "Store 1 is already fulfilled by 3 warehouses");
  }

  @Test
  public void testWarehouseAlreadyServingStoreCanAddAnotherProduct() {
    existing(link(STORE, 11L, "W1"), link(STORE, 12L, "W2"), link(STORE, 13L, "W3"));
    var assignment = link(STORE, PRODUCT, "W1");

    useCase.assign(assignment);

    verify(fulfilmentStore).create(assignment);
  }

  @Test
  public void testArchivedWarehousesDoNotCountTowardsStoreLimit() {
    existing(link(STORE, 11L, "W1"), link(STORE, 12L, "W2"), link(STORE, 13L, "OLD"));
    var assignment = link(STORE, PRODUCT, "W4");

    useCase.assign(assignment);

    verify(fulfilmentStore).create(assignment);
  }

  @Test
  public void testRejectsSixthProductForWarehouse() {
    existing(
        Stream.of(11L, 12L, 13L, 14L, 15L)
            .map(p -> link(2L, p, "W1"))
            .toArray(FulfilmentAssignment[]::new));

    assertRejected(
        FulfilmentRuleViolationException.class,
        link(STORE, PRODUCT, "W1"),
        "Warehouse W1 already stores 5 types of products");
  }

  @Test
  public void testWarehouseCanSupplyAnExistingProductToAnotherStore() {
    existing(
        Stream.of(PRODUCT, 12L, 13L, 14L, 15L)
            .map(p -> link(2L, p, "W1"))
            .toArray(FulfilmentAssignment[]::new));
    var assignment = link(STORE, PRODUCT, "W1");

    useCase.assign(assignment);

    verify(fulfilmentStore).create(assignment);
  }

  private void assertRejected(
      Class<? extends RuntimeException> type, FulfilmentAssignment assignment, String message) {
    var exception = assertThrows(type, () -> useCase.assign(assignment));
    assertEquals(message, exception.getMessage());
    verify(fulfilmentStore, never()).create(assignment);
  }

  private void existing(FulfilmentAssignment... assignments) {
    existing.addAll(List.of(assignments));
  }

  private void activeWarehouses(String... codes) {
    when(warehouseStore.getAllActive())
        .thenReturn(Stream.of(codes).map(AssignFulfilmentUseCaseTest::warehouse).toList());
  }

  private static FulfilmentAssignment link(Long storeId, Long productId, String warehouse) {
    return new FulfilmentAssignment(storeId, productId, warehouse);
  }

  private static Warehouse warehouse(String code) {
    var warehouse = new Warehouse();
    warehouse.businessUnitCode = code;
    return warehouse;
  }
}
