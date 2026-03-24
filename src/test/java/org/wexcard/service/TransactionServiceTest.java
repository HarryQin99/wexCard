package org.wexcard.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.wexcard.dto.TransactionResult;
import org.wexcard.exception.ExchangeRateNotFoundException;
import org.wexcard.exception.TransactionNotFoundException;
import org.wexcard.model.Card;
import org.wexcard.model.Transaction;
import org.wexcard.repository.TransactionRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private CardService cardService;

    @Mock
    private ExchangeRateService exchangeRateService;

    @InjectMocks
    private TransactionService transactionService;

    @Test
    void createTransaction_savesAndReturns() {
        UUID cardId = UUID.randomUUID();
        Card card = new Card();
        card.setId(cardId);

        Transaction saved = new Transaction();
        saved.setId(UUID.randomUUID());
        saved.setCard(card);
        saved.setDescription("Groceries");
        saved.setTransactionDate(LocalDate.of(2025, 3, 15));
        saved.setAmountInCents(5000);

        when(cardService.getCard(cardId)).thenReturn(card);
        when(transactionRepository.save(any(Transaction.class))).thenReturn(saved);

        Transaction result = transactionService.createTransaction(cardId, "Groceries", LocalDate.of(2025, 3, 15), 5000);

        assertEquals("Groceries", result.getDescription());
        assertEquals(5000, result.getAmountInCents());
    }

    @Test
    void getTransaction_noCurrency_returnsWithoutConversion() {
        UUID txnId = UUID.randomUUID();
        Transaction txn = new Transaction();
        txn.setId(txnId);
        txn.setDescription("Groceries");
        txn.setTransactionDate(LocalDate.of(2025, 3, 15));
        txn.setAmountInCents(5000);

        when(transactionRepository.findById(txnId)).thenReturn(Optional.of(txn));

        TransactionResult response = transactionService.getTransaction(txnId, null);

        assertEquals(txnId, response.id());
        assertEquals(5000, response.amountInCents());
        assertNull(response.exchangeRate());
        assertNull(response.currency());
        assertNull(response.convertedAmountInCents());
    }

    @Test
    void getTransaction_withCurrency_convertsAmount() {
        UUID txnId = UUID.randomUUID();
        Transaction txn = new Transaction();
        txn.setId(txnId);
        txn.setDescription("Groceries");
        txn.setTransactionDate(LocalDate.of(2025, 3, 15));
        txn.setAmountInCents(5000);

        when(transactionRepository.findById(txnId)).thenReturn(Optional.of(txn));
        when(exchangeRateService.getExchangeRate("Canada-Dollar", LocalDate.of(2025, 3, 15)))
            .thenReturn(new BigDecimal("1.35"));

        TransactionResult response = transactionService.getTransaction(txnId, "Canada-Dollar");

        assertEquals("Canada-Dollar", response.currency());
        assertEquals(new BigDecimal("1.35"), response.exchangeRate());
        assertEquals(6750L, response.convertedAmountInCents());
    }

    @Test
    void getTransaction_notFound_throwsException() {
        UUID txnId = UUID.randomUUID();
        when(transactionRepository.findById(txnId)).thenReturn(Optional.empty());

        assertThrows(TransactionNotFoundException.class,
            () -> transactionService.getTransaction(txnId, null));
    }

    @Test
    void getTransaction_noExchangeRate_throwsException() {
        UUID txnId = UUID.randomUUID();
        Transaction txn = new Transaction();
        txn.setId(txnId);
        txn.setDescription("Groceries");
        txn.setTransactionDate(LocalDate.of(2025, 3, 15));
        txn.setAmountInCents(5000);

        when(transactionRepository.findById(txnId)).thenReturn(Optional.of(txn));
        when(exchangeRateService.getExchangeRate("Fake-Currency", LocalDate.of(2025, 3, 15)))
            .thenThrow(new ExchangeRateNotFoundException("No rate"));

        assertThrows(ExchangeRateNotFoundException.class,
            () -> transactionService.getTransaction(txnId, "Fake-Currency"));
    }
}
