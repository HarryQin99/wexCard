package org.wexcard.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.wexcard.dto.BalanceResult;
import org.wexcard.dto.CreateCardRequest;
import org.wexcard.exception.CardNotFoundException;
import org.wexcard.model.Card;
import org.wexcard.exception.InvalidCurrencyException;
import org.wexcard.service.CardService;
import org.wexcard.service.ExchangeRateService;

import java.math.BigDecimal;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CardController.class)
class CardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CardService cardService;

    @MockitoBean
    private ExchangeRateService exchangeRateService;

    @Test
    void createCard_returnsCreatedWithId() throws Exception {
        UUID id = UUID.randomUUID();
        Card card = new Card();
        card.setId(id);
        card.setCreditLimitInCents(100000);

        when(cardService.createCard(100000L)).thenReturn(card);

        mockMvc.perform(post("/api/cards")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateCardRequest(100000L))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(id.toString()))
            .andExpect(jsonPath("$.creditLimitInCents").value(100000));
    }

    @Test
    void createCard_invalidLimit_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/cards")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateCardRequest(-100L))))
            .andExpect(status().isBadRequest());
    }

    @Test
    void createCard_nullLimit_returnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/cards")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void getBalance_noTransactions_returnsFullLimit() throws Exception {
        UUID cardId = UUID.randomUUID();
        when(cardService.getBalance(eq(cardId), eq(null)))
            .thenReturn(new BalanceResult(cardId, 100000, 0, 100000, null, null, null));

        mockMvc.perform(get("/api/cards/" + cardId + "/balance"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.availableBalanceInCents").value(100000))
            .andExpect(jsonPath("$.totalSpentInCents").value(0));
    }

    @Test
    void getBalance_withCurrencyConversion() throws Exception {
        UUID cardId = UUID.randomUUID();
        when(cardService.getBalance(eq(cardId), eq("Canada-Dollar")))
            .thenReturn(new BalanceResult(cardId, 100000, 0, 100000, "Canada-Dollar", new BigDecimal("1.35"), 135000L));

        mockMvc.perform(get("/api/cards/" + cardId + "/balance")
                .param("currency", "Canada-Dollar"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.exchangeRate").value(1.35))
            .andExpect(jsonPath("$.convertedAvailableBalanceInCents").value(135000));
    }

    @Test
    void getBalance_cardNotFound_returns404() throws Exception {
        UUID cardId = UUID.randomUUID();
        when(cardService.getBalance(eq(cardId), eq(null)))
            .thenThrow(new CardNotFoundException("Card not found: " + cardId));

        mockMvc.perform(get("/api/cards/" + cardId + "/balance"))
            .andExpect(status().isNotFound());
    }

    @Test
    void getBalance_invalidCurrency_returnsBadRequest() throws Exception {
        UUID cardId = UUID.randomUUID();
        doThrow(new InvalidCurrencyException("Invalid currency: Fake-Currency"))
            .when(exchangeRateService).validateCurrency("Fake-Currency");

        mockMvc.perform(get("/api/cards/" + cardId + "/balance")
                .param("currency", "Fake-Currency"))
            .andExpect(status().isBadRequest());
    }
}
