package com.fulfilment.application.monolith.fulfilment.domain.ports;

public interface StoreProductLookup {

  boolean storeExists(Long storeId);

  boolean productExists(Long productId);
}
