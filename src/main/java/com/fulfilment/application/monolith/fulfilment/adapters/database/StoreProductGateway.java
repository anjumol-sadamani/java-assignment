package com.fulfilment.application.monolith.fulfilment.adapters.database;

import com.fulfilment.application.monolith.fulfilment.domain.ports.StoreProductLookup;
import com.fulfilment.application.monolith.products.ProductRepository;
import com.fulfilment.application.monolith.stores.Store;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class StoreProductGateway implements StoreProductLookup {

  private final ProductRepository productRepository;

  public StoreProductGateway(ProductRepository productRepository) {
    this.productRepository = productRepository;
  }

  @Override
  public boolean storeExists(Long storeId) {
    return Store.findByIdOptional(storeId).isPresent();
  }

  @Override
  public boolean productExists(Long productId) {
    return productRepository.findByIdOptional(productId).isPresent();
  }
}
