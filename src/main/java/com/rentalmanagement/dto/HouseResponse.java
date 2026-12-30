package com.rentalmanagement.dto;

import java.util.UUID;

/**
 * Public representation of a house.
 */
public record HouseResponse(
        UUID id,
        String houseNumber,
        String configuration,
        Short floorNumber
) {
}
