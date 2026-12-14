package com.iranvilacas.inventory.exception;

public class InvalidStockMovementException extends RuntimeException {

    public InvalidStockMovementException() {
        super("O delta de estoque não pode ser zero.");
    }
}
