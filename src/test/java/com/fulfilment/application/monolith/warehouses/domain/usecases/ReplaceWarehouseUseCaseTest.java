package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.ArchiveWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.CreateWarehouseOperation;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

public class ReplaceWarehouseUseCaseTest {

  private WarehouseStore warehouseStore;
  private ArchiveWarehouseOperation archiveOperation;
  private CreateWarehouseOperation createOperation;
  private ReplaceWarehouseUseCase useCase;
  private Warehouse current;

  @BeforeEach
  public void setUp() {
    warehouseStore = mock(WarehouseStore.class);
    archiveOperation = mock(ArchiveWarehouseOperation.class);
    createOperation = mock(CreateWarehouseOperation.class);
    useCase = new ReplaceWarehouseUseCase(warehouseStore, archiveOperation, createOperation);

    current = warehouse(100, 10);
    when(warehouseStore.findByBusinessUnitCode("MWH.001")).thenReturn(current);
  }

  @Test
  public void testArchivesCurrentThenCreatesNewWarehouse() {
    Warehouse replacement = warehouse(30, 10);

    useCase.replace(replacement);

    InOrder order = inOrder(archiveOperation, createOperation);
    order.verify(archiveOperation).archive(current);
    order.verify(createOperation).create(replacement);
  }

  @Test
  public void testRejectsUnknownBusinessUnitCode() {
    Warehouse replacement = warehouse(30, 10);
    replacement.businessUnitCode = "MWH.UNKNOWN";

    NoSuchElementException exception =
        assertThrows(NoSuchElementException.class, () -> useCase.replace(replacement));

    assertEquals(
        "Warehouse with business unit code MWH.UNKNOWN does not exist", exception.getMessage());
    verifyNoInteractions(archiveOperation, createOperation);
  }

  @Test
  public void testRejectsCapacityBelowCurrentStock() {
    assertRejected(
        warehouse(5, 10), "Capacity 5 cannot accommodate the stock 10 of the replaced warehouse");
  }

  @Test
  public void testRejectsStockMismatch() {
    assertRejected(
        warehouse(30, 8), "Stock 8 must match the stock 10 of the replaced warehouse");
  }

  @Test
  public void testPropagatesCreateRuleFailure() {
    Warehouse replacement = warehouse(30, 10);
    doThrow(new IllegalArgumentException("Location PARIS-001 does not exist"))
        .when(createOperation)
        .create(any());

    assertThrows(IllegalArgumentException.class, () -> useCase.replace(replacement));
  }

  private void assertRejected(Warehouse replacement, String expectedMessage) {
    IllegalArgumentException exception =
        assertThrows(IllegalArgumentException.class, () -> useCase.replace(replacement));

    assertEquals(expectedMessage, exception.getMessage());
    verifyNoInteractions(archiveOperation, createOperation);
  }

  private Warehouse warehouse(Integer capacity, Integer stock) {
    Warehouse warehouse = new Warehouse();
    warehouse.businessUnitCode = "MWH.001";
    warehouse.location = "ZWOLLE-001";
    warehouse.capacity = capacity;
    warehouse.stock = stock;
    return warehouse;
  }
}
