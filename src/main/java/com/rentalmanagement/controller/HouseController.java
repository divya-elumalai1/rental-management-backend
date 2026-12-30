package com.rentalmanagement.controller;

import com.rentalmanagement.dto.HouseRequest;
import com.rentalmanagement.dto.HouseResponse;
import com.rentalmanagement.service.HouseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * HTTP endpoints for rental houses.
 */
@RestController
@RequestMapping("/api/houses")
@RequiredArgsConstructor
public class HouseController {

    private final HouseService houseService;

    /**
     * Returns all houses ordered by floor and house number.
     *
     * @return house response DTOs
     */
    @GetMapping
    public List<HouseResponse> findAll() {
        return houseService.findAll();
    }

    /**
     * Returns one house by UUID.
     *
     * @param uuid house identifier
     * @return house response DTO
     */
    @GetMapping("/{uuid}")
    public HouseResponse findById(@PathVariable UUID uuid) {
        return houseService.findById(uuid);
    }

    /**
     * Creates a house.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public HouseResponse create(@Valid @RequestBody HouseRequest request) {
        return houseService.create(request);
    }

    /**
     * Updates a house.
     */
    @PutMapping("/{uuid}")
    public HouseResponse update(
            @PathVariable UUID uuid,
            @Valid @RequestBody HouseRequest request
    ) {
        return houseService.update(uuid, request);
    }

    /**
     * Deletes a house.
     */
    @DeleteMapping("/{uuid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID uuid) {
        houseService.delete(uuid);
    }
}
