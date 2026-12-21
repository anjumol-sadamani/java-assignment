package com.fulfilment.application.monolith.fulfilment.domain.models;

/** A warehouse fulfilling a product for a store. */
public class FulfilmentAssignment {

  public Long id;

  public Long storeId;

  public Long productId;

  public String warehouseBusinessUnitCode;

  public FulfilmentAssignment() {}

  public FulfilmentAssignment(Long storeId, Long productId, String warehouseBusinessUnitCode) {
    this.storeId = storeId;
    this.productId = productId;
    this.warehouseBusinessUnitCode = warehouseBusinessUnitCode;
  }
}
