package com.fulfilment.application.monolith.fulfilment.domain.exceptions;

public class FulfilmentRuleViolationException extends RuntimeException {
  public FulfilmentRuleViolationException(String message) {
    super(message);
  }
}
