package com.rentalmanagement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Input contract for creating and updating a house.
 */
public record HouseRequest(
        @NotBlank @Size(max = 50) String houseNumber,
        @NotBlank
        @Size(max = 20)
        @Pattern(regexp = "[1-9][0-9]*BHK", message = "must use the nBHK format")
        String configuration,
        @NotNull @PositiveOrZero Short floorNumber
) {
}
