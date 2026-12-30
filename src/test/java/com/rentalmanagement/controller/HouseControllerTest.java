package com.rentalmanagement.controller;

import com.rentalmanagement.dto.HouseRequest;
import com.rentalmanagement.dto.HouseResponse;
import com.rentalmanagement.exception.GlobalExceptionHandler;
import com.rentalmanagement.exception.HouseAlreadyExistsException;
import com.rentalmanagement.exception.HouseNotFoundException;
import com.rentalmanagement.service.HouseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = HouseController.class)
@Import(GlobalExceptionHandler.class)
class HouseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HouseService houseService;

    @Test
    void findAllReturnsHouseSummaries() throws Exception {
        UUID houseId = UUID.randomUUID();
        when(houseService.findAll()).thenReturn(List.of(response(houseId)));

        mockMvc.perform(get("/api/houses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(houseId.toString()))
                .andExpect(jsonPath("$[0].houseNumber").value("G-1"))
                .andExpect(jsonPath("$[0].configuration").value("1BHK"));
    }

    @Test
    void findByIdReturnsHouse() throws Exception {
        UUID houseId = UUID.randomUUID();
        when(houseService.findById(houseId)).thenReturn(response(houseId));

        mockMvc.perform(get("/api/houses/{uuid}", houseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(houseId.toString()))
                .andExpect(jsonPath("$.houseNumber").value("G-1"));
    }

    @Test
    void findByIdReturnsNotFoundWhenHouseDoesNotExist() throws Exception {
        UUID houseId = UUID.randomUUID();
        when(houseService.findById(houseId))
                .thenThrow(new HouseNotFoundException(houseId));

        mockMvc.perform(get("/api/houses/{uuid}", houseId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("House not found"));
    }

    @Test
    void createReturnsCreatedHouse() throws Exception {
        UUID houseId = UUID.randomUUID();
        HouseRequest request = request();
        when(houseService.create(request)).thenReturn(response(houseId));

        mockMvc.perform(post("/api/houses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(houseId.toString()));
    }

    @Test
    void updateReturnsUpdatedHouse() throws Exception {
        UUID houseId = UUID.randomUUID();
        HouseRequest request = request();
        when(houseService.update(houseId, request)).thenReturn(response(houseId));

        mockMvc.perform(put("/api/houses/{uuid}", houseId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(houseId.toString()));
    }

    @Test
    void deleteReturnsNoContent() throws Exception {
        UUID houseId = UUID.randomUUID();

        mockMvc.perform(delete("/api/houses/{uuid}", houseId))
                .andExpect(status().isNoContent());

        verify(houseService).delete(houseId);
    }

    @Test
    void createRejectsInvalidRequest() throws Exception {
        mockMvc.perform(post("/api/houses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createRejectsInvalidConfiguration() throws Exception {
        mockMvc.perform(post("/api/houses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "houseNumber": "G-1",
                                  "configuration": "studio",
                                  "floorNumber": 0
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createReturnsValidationDetails() throws Exception {
        mockMvc.perform(post("/api/houses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "houseNumber": "",
                                  "configuration": "1BHK",
                                  "floorNumber": 0
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.errors.houseNumber").exists());
    }

    @Test
    void createRejectsNegativeFloor() throws Exception {
        mockMvc.perform(post("/api/houses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "houseNumber": "G-1",
                                  "configuration": "1BHK",
                                  "floorNumber": -1
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createReturnsConflictWhenHouseNumberExists() throws Exception {
        UUID houseId = UUID.randomUUID();
        when(houseService.create(request()))
                .thenThrow(new HouseAlreadyExistsException("G-1"));

        mockMvc.perform(post("/api/houses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("House number already exists"));
    }

    private HouseRequest request() {
        return new HouseRequest("G-1", "1BHK", (short) 0);
    }

    private String requestJson() {
        return """
                {
                  "houseNumber": "G-1",
                  "configuration": "1BHK",
                  "floorNumber": 0
                }
                """;
    }

    private HouseResponse response(UUID houseId) {
        return new HouseResponse(houseId, "G-1", "1BHK", (short) 0);
    }
}
