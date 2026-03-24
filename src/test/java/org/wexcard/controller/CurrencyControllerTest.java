package org.wexcard.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.wexcard.service.ExchangeRateService;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CurrencyController.class)
class CurrencyControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExchangeRateService exchangeRateService;

    @Test
    void getAvailableCurrencies_returnsList() throws Exception {
        when(exchangeRateService.getAvailableCurrencies())
            .thenReturn(List.of("Canada-Dollar", "Euro Zone-Euro", "Japan-Yen"));

        mockMvc.perform(get("/api/currencies"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(3))
            .andExpect(jsonPath("$[0]").value("Canada-Dollar"))
            .andExpect(jsonPath("$[1]").value("Euro Zone-Euro"))
            .andExpect(jsonPath("$[2]").value("Japan-Yen"));
    }

    @Test
    void getAvailableCurrencies_empty_returnsEmptyList() throws Exception {
        when(exchangeRateService.getAvailableCurrencies())
            .thenReturn(List.of());

        mockMvc.perform(get("/api/currencies"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));
    }
}
