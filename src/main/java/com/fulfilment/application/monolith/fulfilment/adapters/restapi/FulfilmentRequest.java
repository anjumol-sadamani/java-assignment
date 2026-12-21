package com.fulfilment.application.monolith.fulfilment.adapters.restapi;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record FulfilmentRequest(
    @NotNull Long storeId, @NotNull Long productId, @NotBlank String warehouseBusinessUnitCode) {}
