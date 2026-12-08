package com.tola.rupp.kh.store.SkinCareStore.controllerTest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tola.rupp.kh.store.SkinCareStore.Mapper.AddressMapper;
import com.tola.rupp.kh.store.SkinCareStore.common.entity.Addresses;
import com.tola.rupp.kh.store.SkinCareStore.controller.AddressController;
import com.tola.rupp.kh.store.SkinCareStore.dto.AddressDto;
import com.tola.rupp.kh.store.SkinCareStore.service.AddressService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AddressControllerTest {

    @Mock
    private AddressService addressService;

    @Mock
    private AddressMapper addressMapper;

    @InjectMocks
    private AddressController addressController;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    private UUID addressId;
    private Addresses mockAddress;
    private AddressDto mockDto;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(addressController).build();
        objectMapper = new ObjectMapper();

        addressId = UUID.randomUUID();
        mockAddress = Addresses.builder()
                .id(addressId)
                .recipientName("Tola")
                .phoneNumber("012345678")
                .address("Russian Federation Blvd, Phnom Penh")
                .isDefault(true)
                .build();

        mockDto = AddressDto.builder()
                .id(addressId)
                .recipientName("Tola")
                .phoneNumber("012345678")
                .address("Russian Federation Blvd, Phnom Penh")
                .isDefault(true)
                .build();
    }

    @Test
    @DisplayName("POST /address - Successfully creates address from JSON body")
    void createAddress_success() throws Exception {
        when(addressService.created(any(AddressDto.class))).thenReturn(mockAddress);
        when(addressMapper.toresponse(any(Addresses.class))).thenReturn(mockDto);

        mockMvc.perform(post("/address")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mockDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.address").value("Russian Federation Blvd, Phnom Penh"))
                .andExpect(jsonPath("$.data.recipientName").value("Tola"));

        verify(addressService).created(any(AddressDto.class));
    }

    @Test
    @DisplayName("GET /address - Retrieves current user address list")
    void getAddressList_success() throws Exception {
        when(addressService.addressList()).thenReturn(List.of(mockAddress));
        when(addressMapper.toresponse(any(Addresses.class))).thenReturn(mockDto);

        mockMvc.perform(get("/address"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].address").value("Russian Federation Blvd, Phnom Penh"));

        verify(addressService).addressList();
    }

    @Test
    @DisplayName("GET /address/{id} - Retrieves single address by ID")
    void getById_success() throws Exception {
        when(addressService.getById(addressId)).thenReturn(mockAddress);
        when(addressMapper.toresponse(any(Addresses.class))).thenReturn(mockDto);

        mockMvc.perform(get("/address/{id}", addressId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(addressId.toString()));

        verify(addressService).getById(addressId);
    }

    @Test
    @DisplayName("PUT /address/{id} - Updates address by ID")
    void update_success() throws Exception {
        when(addressService.updated(eq(addressId), any(AddressDto.class))).thenReturn(mockAddress);
        when(addressMapper.toresponse(any(Addresses.class))).thenReturn(mockDto);

        mockMvc.perform(put("/address/{id}", addressId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(mockDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(addressService).updated(eq(addressId), any(AddressDto.class));
    }

    @Test
    @DisplayName("PATCH /address/{id}/default - Sets default address")
    void setDefault_success() throws Exception {
        when(addressService.setDefault(addressId)).thenReturn(mockAddress);
        when(addressMapper.toresponse(any(Addresses.class))).thenReturn(mockDto);

        mockMvc.perform(patch("/address/{id}/default", addressId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.isDefault").value(true));

        verify(addressService).setDefault(addressId);
    }

    @Test
    @DisplayName("DELETE /address/{id} - Deletes address")
    void delete_success() throws Exception {
        doNothing().when(addressService).delete(addressId);

        mockMvc.perform(delete("/address/{id}", addressId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("លុបទីតាំងបានជោគជ័យ"));

        verify(addressService).delete(addressId);
    }
}
