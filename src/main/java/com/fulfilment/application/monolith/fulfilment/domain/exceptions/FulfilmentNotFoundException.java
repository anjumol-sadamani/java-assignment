package com.fulfilment.application.monolith.fulfilment.domain.exceptions;

public class FulfilmentNotFoundException extends RuntimeException {
  public FulfilmentNotFoundException(String message) {
    super(message);
  }
}
