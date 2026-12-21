package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class ArchiveWarehouseUseCaseTest {

  private WarehouseStore warehouseStore;
  private ArchiveWarehouseUseCase useCase;

  @BeforeEach
  public void setUp() {
    warehouseStore = mock(WarehouseStore.class);
    useCase = new ArchiveWarehouseUseCase(warehouseStore);
  }

  @Test
  public void testArchivesActiveWarehouse() {
    Warehouse warehouse = warehouse();

    useCase.archive(warehouse);

    assertNotNull(warehouse.archivedAt);
    verify(warehouseStore).update(warehouse);
  }

  @Test
  public void testRejectsAlreadyArchivedWarehouse() {
    Warehouse warehouse = warehouse();
    warehouse.archivedAt = LocalDateTime.now();

    IllegalArgumentException exception =
        assertThrows(IllegalArgumentException.class, () -> useCase.archive(warehouse));

    assertEquals("Warehouse MWH.001 is already archived", exception.getMessage());
    verify(warehouseStore, never()).update(any());
  }

  private Warehouse warehouse() {
    Warehouse warehouse = new Warehouse();
    warehouse.id = 1L;
    warehouse.businessUnitCode = "MWH.001";
    return warehouse;
  }
}
