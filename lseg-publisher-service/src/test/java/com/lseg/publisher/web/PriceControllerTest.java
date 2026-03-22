package com.lseg.publisher.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lseg.publisher.domain.BasketPriceMessage;
import com.lseg.publisher.messaging.BasketSequenceDispatcher;
import com.lseg.publisher.service.PriceCacheService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import com.solace.spring.boot.autoconfigure.SolaceJmsAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = PriceController.class, excludeAutoConfiguration = SolaceJmsAutoConfiguration.class)
class PriceControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @MockBean
    PriceCacheService priceCacheService;

    @MockBean
    BasketSequenceDispatcher basketSequenceDispatcher;

    @Test
    void publishDelegatesToDispatcher() throws Exception {
        BasketPriceMessage body = new BasketPriceMessage(
                "B1",
                BigDecimal.ONE,
                BigDecimal.TEN,
                BigDecimal.valueOf(5),
                "USD",
                Instant.parse("2025-06-01T12:00:00Z"));
        mockMvc.perform(post("/api/v1/prices/publish")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isAccepted());
        verify(basketSequenceDispatcher).enqueue(any(BasketPriceMessage.class));
    }

    @Test
    void listReturnsFromCache() throws Exception {
        var p = new BasketPriceMessage(
                "B1",
                BigDecimal.ONE,
                BigDecimal.TEN,
                BigDecimal.valueOf(5),
                "USD",
                Instant.parse("2025-06-01T12:00:00Z"));
        org.mockito.Mockito.when(priceCacheService.all()).thenReturn(java.util.List.of(p));
        mockMvc.perform(get("/api/v1/prices"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].basketName").value("B1"));
    }
}
