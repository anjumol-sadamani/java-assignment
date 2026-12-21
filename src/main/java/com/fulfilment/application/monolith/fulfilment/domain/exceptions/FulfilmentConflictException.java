package com.fulfilment.application.monolith.fulfilment.domain.exceptions;

public class FulfilmentConflictException extends RuntimeException {
  public FulfilmentConflictException(String message) {
    super(message);
  }
}
