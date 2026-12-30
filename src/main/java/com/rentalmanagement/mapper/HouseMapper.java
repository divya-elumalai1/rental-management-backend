package com.rentalmanagement.mapper;

import com.rentalmanagement.dto.HouseRequest;
import com.rentalmanagement.dto.HouseResponse;
import com.rentalmanagement.entity.House;
import org.springframework.stereotype.Component;

/**
 * Maps house persistence objects to API DTOs.
 */
@Component
public class HouseMapper {

    /**
     * Converts a house entity without exposing the JPA object through the API.
     *
     * @param house source entity
     * @return house response DTO
     */
    public HouseResponse toResponse(House house) {
        return new HouseResponse(
                house.getUuid(),
                house.getHouseNumber(),
                house.getConfiguration(),
                house.getFloorNumber()
        );
    }

    public House toEntity(HouseRequest request) {
        return new House(
                request.houseNumber(),
                request.configuration(),
                request.floorNumber()
        );
    }

    public void updateEntity(House house, HouseRequest request) {
        house.update(
                request.houseNumber(),
                request.configuration(),
                request.floorNumber()
        );
    }
}
