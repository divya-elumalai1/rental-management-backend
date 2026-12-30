package com.rentalmanagement.exception;

/**
 * Indicates that a house number is already in use.
 */
public class HouseAlreadyExistsException extends RuntimeException {

    public HouseAlreadyExistsException(String houseNumber) {
        super("House already exists: " + houseNumber);
    }
}
