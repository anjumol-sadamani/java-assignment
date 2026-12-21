package com.fulfilment.application.monolith.warehouses.domain.usecases;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fulfilment.application.monolith.warehouses.domain.models.Location;
import com.fulfilment.application.monolith.warehouses.domain.models.Warehouse;
import com.fulfilment.application.monolith.warehouses.domain.ports.LocationResolver;
import com.fulfilment.application.monolith.warehouses.domain.ports.WarehouseStore;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class CreateWarehouseUseCaseTest {

  private WarehouseStore warehouseStore;
  private LocationResolver locationResolver;
  private CreateWarehouseUseCase useCase;

  @BeforeEach
  public void setUp() {
    warehouseStore = mock(WarehouseStore.class);
    locationResolver = mock(LocationResolver.class);
    useCase = new CreateWarehouseUseCase(warehouseStore, locationResolver);

    when(locationResolver.resolveByIdentifier("AMSTERDAM-001"))
        .thenReturn(new Location("AMSTERDAM-001", 2, 100));
    when(warehouseStore.getAllActive())
        .thenReturn(List.of(warehouse("MWH.012", "AMSTERDAM-001", 50, 5)));
  }

  @Test
  public void testCreatesValidWarehouse() {
    Warehouse warehouse = warehouse("MWH.100", "AMSTERDAM-001", 50, 10);

    useCase.create(warehouse);

    assertNotNull(warehouse.createdAt);
    verify(warehouseStore).create(warehouse);
  }

  @Test
  public void testRejectsMissingFields() {
    assertRejected(warehouse("MWH.100", "AMSTERDAM-001", null, 10),
        "Business unit code, location, capacity and stock are required");
  }

  @Test
  public void testRejectsNegativeValues() {
    assertRejected(warehouse("MWH.100", "AMSTERDAM-001", 10, -1),
        "Capacity and stock must not be negative");
  }

  @Test
  public void testRejectsStockAboveCapacity() {
    assertRejected(warehouse("MWH.100", "AMSTERDAM-001", 10, 11),
        "Stock 11 exceeds warehouse capacity 10");
  }

  @Test
  public void testRejectsDuplicateBusinessUnitCode() {
    when(warehouseStore.findByBusinessUnitCode("MWH.012"))
        .thenReturn(warehouse("MWH.012", "AMSTERDAM-001", 50, 5));

    assertRejected(warehouse("MWH.012", "AMSTERDAM-001", 10, 1),
        "Warehouse with business unit code MWH.012 already exists");
  }

  @Test
  public void testRejectsUnknownLocation() {
    assertRejected(warehouse("MWH.100", "PARIS-001", 10, 1), "Location PARIS-001 does not exist");
  }

  @Test
  public void testRejectsWhenMaxNumberOfWarehousesReached() {
    when(warehouseStore.getAllActive())
        .thenReturn(List.of(
            warehouse("MWH.012", "AMSTERDAM-001", 10, 5),
            warehouse("MWH.013", "AMSTERDAM-001", 10, 5)));

    assertRejected(warehouse("MWH.100", "AMSTERDAM-001", 10, 1),
        "Location AMSTERDAM-001 already has the maximum of 2 warehouses");
  }

  @Test
  public void testRejectsWhenLocationCapacityExceeded() {
    assertRejected(warehouse("MWH.100", "AMSTERDAM-001", 60, 10),
        "Capacity 60 exceeds the remaining capacity 50 of location AMSTERDAM-001");
  }

  private void assertRejected(Warehouse warehouse, String expectedMessage) {
    IllegalArgumentException exception =
        assertThrows(IllegalArgumentException.class, () -> useCase.create(warehouse));

    assertEquals(expectedMessage, exception.getMessage());
    verify(warehouseStore, never()).create(any());
  }

  private Warehouse warehouse(String code, String location, Integer capacity, Integer stock) {
    Warehouse warehouse = new Warehouse();
    warehouse.businessUnitCode = code;
    warehouse.location = location;
    warehouse.capacity = capacity;
    warehouse.stock = stock;
    return warehouse;
  }
}
