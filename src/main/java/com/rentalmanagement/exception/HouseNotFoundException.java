package com.rentalmanagement.exception;

import java.util.UUID;

/**
 * Indicates that a requested house does not exist.
 */
public class HouseNotFoundException extends RuntimeException {

    public HouseNotFoundException(UUID id) {
        super("House not found: " + id);
    }
}
