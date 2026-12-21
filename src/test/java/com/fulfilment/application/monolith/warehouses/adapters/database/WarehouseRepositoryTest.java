package com.fulfilment.application.monolith.warehouses.adapters.database;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

@QuarkusTest
@TestTransaction
public class WarehouseRepositoryTest {

  @Inject WarehouseRepository warehouseRepository;

  @Test
  public void testCreateThenFindByBusinessUnitCode() {
    Warehouse warehouse = warehouse("MWH.REPO-1", null);
    warehouseRepository.create(warehouse);

    Warehouse found = warehouseRepository.findByBusinessUnitCode("MWH.REPO-1");

    assertEquals(warehouse.id, found.id);
    assertEquals("AMSTERDAM-001", found.location);
    assertEquals(20, found.capacity);
    assertEquals(5, found.stock);
  }

  @Test
  public void testFindUnknownBusinessUnitCodeReturnsNull() {
    assertNull(warehouseRepository.findByBusinessUnitCode("MWH.UNKNOWN"));
  }

  @Test
  public void testFindIgnoresArchivedWarehouse() {
    warehouseRepository.create(warehouse("MWH.REPO-2", LocalDateTime.now()));

    assertNull(warehouseRepository.findByBusinessUnitCode("MWH.REPO-2"));
  }

  @Test
  public void testGetAllActiveExcludesArchivedWarehouses() {
    warehouseRepository.create(warehouse("MWH.REPO-5", null));
    warehouseRepository.create(warehouse("MWH.REPO-6", LocalDateTime.now()));

    List<String> codes =
        warehouseRepository.getAllActive().stream().map(w -> w.businessUnitCode).toList();

    assertTrue(codes.contains("MWH.REPO-5"));
    assertFalse(codes.contains("MWH.REPO-6"));
  }

  @Test
  public void testFindActiveById() {
    Warehouse found = warehouseRepository.findActiveById(2L);

    assertEquals("MWH.012", found.businessUnitCode);
    assertNull(warehouseRepository.findActiveById(999_999L));
  }

  @Test
  public void testFindActiveByIdIgnoresArchivedWarehouse() {
    Warehouse archived = warehouse("MWH.REPO-7", LocalDateTime.now());
    warehouseRepository.create(archived);

    assertNull(warehouseRepository.findActiveById(archived.id));
  }

  @Test
  public void testUpdateArchivesWarehouse() {
    Warehouse warehouse = warehouse("MWH.REPO-3", null);
    warehouseRepository.create(warehouse);

    warehouse.archivedAt = LocalDateTime.now();
    warehouseRepository.update(warehouse);

    assertNull(warehouseRepository.findByBusinessUnitCode("MWH.REPO-3"));
  }

  @Test
  public void testUpdateUnknownWarehouseThrows() {
    Warehouse warehouse = warehouse("MWH.REPO-4", null);
    warehouse.id = 999_999L;

    assertThrows(IllegalStateException.class, () -> warehouseRepository.update(warehouse));
  }

  private Warehouse warehouse(String businessUnitCode, LocalDateTime archivedAt) {
    Warehouse warehouse = new Warehouse();
    warehouse.businessUnitCode = businessUnitCode;
    warehouse.location = "AMSTERDAM-001";
    warehouse.capacity = 20;
    warehouse.stock = 5;
    warehouse.createdAt = LocalDateTime.now();
    warehouse.archivedAt = archivedAt;
    return warehouse;
  }
}
