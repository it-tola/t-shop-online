package com.it_tola.tola_store.controllerTest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.it_tola.tola_store.controller.BaKongController;
import com.it_tola.tola_store.dto.BaKongDto;
import com.it_tola.tola_store.service.BaKongService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.Serializable;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Unit tests for BaKongController using a standalone MockMvc setup.
 * The RateLimit AOP aspect is not loaded here (no full Spring context),
 * so these tests focus purely on controller <-> service wiring and HTTP behavior.
 * <p>
 * NOTE: BaKongDto's exact fields weren't visible in the provided code, so the
 * request body below is sent as raw JSON. Adjust the JSON payload to match
 * your actual BaKongDto fields (e.g. amount, currency, etc.) if needed.
 */
@ExtendWith(MockitoExtension.class)
class BaKongControllerTest {

    @Mock
    private BaKongService baKongService;

    @InjectMocks
    private BaKongController baKongController;

    private MockMvc mockMvc;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(baKongController).build();
    }

    @Test
    void generateQrcode_returnsOkWithServiceResult() throws Exception {
        // TODO: replace with real BaKongDto fields if different
        String requestJson = "{\"amount\":10.5,\"currency\":\"USD\"}";
        // Declared with the exact target generic type, so no cast (and no unchecked-cast warning) is needed.
        Map<String, Serializable> mockResponse = Map.of("qr", "sample-qr-string", "md5", "abc123");

        when(baKongService.generateQrCode(any(BaKongDto.class))).thenReturn(mockResponse);

        mockMvc.perform(post("/krqr/generateQrcode")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isOk());

        verify(baKongService).generateQrCode(any(BaKongDto.class));
    }

    @Test
    void checkPayment_returnsOkWithServiceResult() throws Exception {
        Map<String, String> requestBody = Map.of("md5", "abc123");
        Map<String, Object> mockResponse = Map.of("status", "PAID");

        when(baKongService.checkPayment(eq("abc123"))).thenReturn(mockResponse);

        mockMvc.perform(post("/krqr/checkPayment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestBody)))
                .andExpect(status().isOk());

        verify(baKongService).checkPayment("abc123");
    }

    @Test
    void checkPayment_withMissingMd5_stillCallsServiceWithNull() throws Exception {
        Map<String, String> requestBody = Map.of();
        Map<String, Object> mockResponse = Map.of("status", "UNKNOWN");

        when(baKongService.checkPayment(eq(null))).thenReturn(mockResponse);

        mockMvc.perform(post("/krqr/checkPayment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestBody)))
                .andExpect(status().isOk());

        verify(baKongService).checkPayment(null);
    }
}