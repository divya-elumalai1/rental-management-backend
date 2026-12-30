package com.rentalmanagement.service;

import com.rentalmanagement.dto.HouseRequest;
import com.rentalmanagement.entity.House;
import com.rentalmanagement.exception.HouseAlreadyExistsException;
import com.rentalmanagement.exception.HouseNotFoundException;
import com.rentalmanagement.mapper.HouseMapper;
import com.rentalmanagement.repository.HouseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HouseServiceTest {

    @Mock
    private HouseRepository houseRepository;

    @Mock
    private HouseMapper houseMapper;

    @InjectMocks
    private HouseService houseService;

    @Test
    void findByIdThrowsWhenHouseDoesNotExist() {
        UUID houseId = UUID.randomUUID();
        when(houseRepository.findById(houseId)).thenReturn(Optional.empty());

        assertThrows(HouseNotFoundException.class,
                () -> houseService.findById(houseId));
        verify(houseRepository).findById(houseId);
    }

    @Test
    void createSavesHouse() {
        HouseRequest request = request();
        House house = new House();

        when(houseMapper.toEntity(request)).thenReturn(house);
        when(houseRepository.save(house)).thenReturn(house);

        houseService.create(request);

        verify(houseMapper).toEntity(request);
        verify(houseRepository).save(house);
    }

    @Test
    void createRejectsDuplicateHouseNumber() {
        HouseRequest request = request();
        when(houseRepository.existsByHouseNumber(request.houseNumber())).thenReturn(true);

        assertThrows(HouseAlreadyExistsException.class,
                () -> houseService.create(request));
    }

    @Test
    void updateSavesExistingHouse() {
        UUID houseId = UUID.randomUUID();
        House house = new House();
        HouseRequest request = request();

        when(houseRepository.findById(houseId)).thenReturn(Optional.of(house));
        when(houseRepository.save(house)).thenReturn(house);

        houseService.update(houseId, request);

        verify(houseRepository).findById(houseId);
        verify(houseMapper).updateEntity(house, request);
        verify(houseRepository).save(house);
    }

    @Test
    void updateRejectsDuplicateHouseNumber() {
        UUID houseId = UUID.randomUUID();
        House house = new House("G-1", "1BHK", (short) 0);
        HouseRequest request = new HouseRequest("G-2", "1BHK", (short) 0);
        when(houseRepository.findById(houseId)).thenReturn(Optional.of(house));
        when(houseRepository.existsByHouseNumberAndUuidNot("G-2", houseId)).thenReturn(true);

        assertThrows(HouseAlreadyExistsException.class,
                () -> houseService.update(houseId, request));
    }

    @Test
    void deleteRemovesExistingHouse() {
        UUID houseId = UUID.randomUUID();
        House house = new House();
        when(houseRepository.findById(houseId)).thenReturn(Optional.of(house));

        houseService.delete(houseId);

        verify(houseRepository).delete(house);
    }

    private HouseRequest request() {
        return new HouseRequest("G-1", "1BHK", (short) 0);
    }
}
