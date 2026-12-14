package com.iranvilacas.inventory.exception;

public class InsufficientStockException extends RuntimeException {

    public InsufficientStockException(int currentStock, int delta) {
        super("Estoque insuficiente: saldo atual " + currentStock
                + ", movimentação solicitada " + delta + ".");
    }
}
