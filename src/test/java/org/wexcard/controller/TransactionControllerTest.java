package org.wexcard.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.wexcard.dto.CreateTransactionRequest;
import org.wexcard.dto.TransactionResult;
import org.wexcard.exception.CardNotFoundException;
import org.wexcard.exception.ExchangeRateNotFoundException;
import org.wexcard.exception.TransactionNotFoundException;
import org.wexcard.model.Card;
import org.wexcard.model.Transaction;
import org.wexcard.exception.InvalidCurrencyException;
import org.wexcard.service.ExchangeRateService;
import org.wexcard.service.TransactionService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TransactionController.class)
class TransactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private TransactionService transactionService;

    @MockitoBean
    private ExchangeRateService exchangeRateService;

    @Test
    void createTransaction_returnsCreated() throws Exception {
        UUID cardId = UUID.randomUUID();
        UUID txnId = UUID.randomUUID();

        Card card = new Card();
        card.setId(cardId);

        Transaction txn = new Transaction();
        txn.setId(txnId);
        txn.setCard(card);
        txn.setDescription("Groceries");
        txn.setTransactionDate(LocalDate.of(2025, 3, 15));
        txn.setAmountInCents(5000);

        when(transactionService.createTransaction(eq(cardId), eq("Groceries"), eq(LocalDate.of(2025, 3, 15)), eq(5000L)))
            .thenReturn(txn);

        mockMvc.perform(post("/api/cards/" + cardId + "/transactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateTransactionRequest("Groceries", LocalDate.of(2025, 3, 15), 5000L))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").value(txnId.toString()))
            .andExpect(jsonPath("$.description").value("Groceries"))
            .andExpect(jsonPath("$.originalAmountInCents").value(5000));
    }

    @Test
    void createTransaction_cardNotFound_returns404() throws Exception {
        UUID cardId = UUID.randomUUID();

        when(transactionService.createTransaction(eq(cardId), eq("Groceries"), eq(LocalDate.of(2025, 3, 15)), eq(5000L)))
            .thenThrow(new CardNotFoundException("Card not found: " + cardId));

        mockMvc.perform(post("/api/cards/" + cardId + "/transactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new CreateTransactionRequest("Groceries", LocalDate.of(2025, 3, 15), 5000L))))
            .andExpect(status().isNotFound());
    }

    @Test
    void getTransaction_withCurrencyConversion() throws Exception {
        UUID txnId = UUID.randomUUID();

        when(transactionService.getTransaction(eq(txnId), eq("Canada-Dollar")))
            .thenReturn(new TransactionResult(txnId, "Groceries", LocalDate.of(2025, 3, 15), 5000, "Canada-Dollar", new BigDecimal("1.35"), 6750L));

        mockMvc.perform(get("/api/transactions/" + txnId)
                .param("currency", "Canada-Dollar"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.exchangeRate").value(1.35))
            .andExpect(jsonPath("$.convertedAmountInCents").value(6750));
    }

    @Test
    void getTransaction_noExchangeRate_returnsBadRequest() throws Exception {
        UUID txnId = UUID.randomUUID();

        when(transactionService.getTransaction(eq(txnId), eq("Fake-Currency")))
            .thenThrow(new ExchangeRateNotFoundException("No rate"));

        mockMvc.perform(get("/api/transactions/" + txnId)
                .param("currency", "Fake-Currency"))
            .andExpect(status().isBadRequest());
    }

    @Test
    void getTransaction_notFound_returns404() throws Exception {
        UUID txnId = UUID.randomUUID();

        when(transactionService.getTransaction(eq(txnId), eq(null)))
            .thenThrow(new TransactionNotFoundException("Transaction not found: " + txnId));

        mockMvc.perform(get("/api/transactions/" + txnId))
            .andExpect(status().isNotFound());
    }

    @Test
    void getTransaction_invalidCurrency_returnsBadRequest() throws Exception {
        UUID txnId = UUID.randomUUID();
        doThrow(new InvalidCurrencyException("Invalid currency: Fake-Currency"))
            .when(exchangeRateService).validateCurrency("Fake-Currency");

        mockMvc.perform(get("/api/transactions/" + txnId)
                .param("currency", "Fake-Currency"))
            .andExpect(status().isBadRequest());
    }
}
