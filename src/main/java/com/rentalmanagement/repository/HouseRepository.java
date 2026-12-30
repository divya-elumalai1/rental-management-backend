package com.rentalmanagement.repository;

import com.rentalmanagement.entity.House;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Persistence access for rental houses.
 */
public interface HouseRepository extends JpaRepository<House, UUID> {

    List<House> findAllByOrderByFloorNumberAscHouseNumberAsc();

    boolean existsByHouseNumber(String houseNumber);

    boolean existsByHouseNumberAndUuidNot(String houseNumber, UUID uuid);
}
