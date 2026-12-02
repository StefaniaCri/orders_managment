package com.example.orders.orders.errors;

import com.example.orders.orders.Orders;
import com.example.orders.orders.Orders.Status;


public class InvalidStatusTransitionException extends RuntimeException {
    public InvalidStatusTransitionException(Status from, Orders.Status to) {
        super("Cannot change order status from " + from + " to " + to);
    }
}