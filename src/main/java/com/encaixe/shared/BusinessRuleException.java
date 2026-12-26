package com.encaixe.shared;

// Vira 400 no ApiExceptionHandler.
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
