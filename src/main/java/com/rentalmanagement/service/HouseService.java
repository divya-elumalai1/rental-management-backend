package com.rentalmanagement.service;

import com.rentalmanagement.dto.HouseRequest;
import com.rentalmanagement.dto.HouseResponse;
import com.rentalmanagement.entity.House;
import com.rentalmanagement.exception.HouseAlreadyExistsException;
import com.rentalmanagement.exception.HouseNotFoundException;
import com.rentalmanagement.mapper.HouseMapper;
import com.rentalmanagement.repository.HouseRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Application service for house use cases.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class HouseService {

    private final HouseRepository houseRepository;
    private final HouseMapper houseMapper;

    /**
     * Returns all houses ordered by floor and house number.
     *
     * @return house response DTOs
     */
    @Transactional(readOnly = true)
    public List<HouseResponse> findAll() {
        log.debug("Loading all houses");
        return houseRepository.findAllByOrderByFloorNumberAscHouseNumberAsc().stream()
                .map(houseMapper::toResponse)
                .toList();
    }

    /**
     * Returns one house by identifier.
     *
     * @param id house identifier
     * @return house response DTO
     * @throws HouseNotFoundException when no house exists
     */
    @Transactional(readOnly = true)
    public HouseResponse findById(UUID id) {
        log.debug("Loading house with id={}", id);
        House house = houseRepository.findById(id)
                .orElseThrow(() -> new HouseNotFoundException(id));
        return houseMapper.toResponse(house);
    }

    /**
     * Creates a house for an existing owner.
     */
    @Transactional
    public HouseResponse create(HouseRequest request) {
        if (houseRepository.existsByHouseNumber(request.houseNumber())) {
            throw new HouseAlreadyExistsException(request.houseNumber());
        }
        House house = houseMapper.toEntity(request);
        return houseMapper.toResponse(houseRepository.save(house));
    }

    /**
     * Updates an existing house.
     */
    @Transactional
    public HouseResponse update(UUID id, HouseRequest request) {
        House house = findHouse(id);
        if (!request.houseNumber().equals(house.getHouseNumber())
                && houseRepository.existsByHouseNumberAndUuidNot(request.houseNumber(), id)) {
            throw new HouseAlreadyExistsException(request.houseNumber());
        }
        houseMapper.updateEntity(house, request);
        return houseMapper.toResponse(houseRepository.save(house));
    }

    /**
     * Deletes an existing house.
     */
    @Transactional
    public void delete(UUID id) {
        houseRepository.delete(findHouse(id));
    }

    private House findHouse(UUID id) {
        return houseRepository.findById(id)
                .orElseThrow(() -> new HouseNotFoundException(id));
    }

}
