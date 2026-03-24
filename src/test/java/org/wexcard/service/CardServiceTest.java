package org.wexcard.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.wexcard.dto.BalanceResult;
import org.wexcard.exception.CardNotFoundException;
import org.wexcard.model.Card;
import org.wexcard.repository.CardRepository;
import org.wexcard.repository.TransactionRepository;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardServiceTest {

    @Mock
    private CardRepository cardRepository;

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private ExchangeRateService exchangeRateService;

    @InjectMocks
    private CardService cardService;

    @Test
    void createCard_savesAndReturnsCard() {
        Card saved = new Card();
        saved.setId(UUID.randomUUID());
        saved.setCreditLimitInCents(100000);

        when(cardRepository.save(any(Card.class))).thenReturn(saved);

        Card result = cardService.createCard(100000);

        assertEquals(100000, result.getCreditLimitInCents());
        assertNotNull(result.getId());
    }

    @Test
    void getCard_found_returnsCard() {
        UUID id = UUID.randomUUID();
        Card card = new Card();
        card.setId(id);

        when(cardRepository.findById(id)).thenReturn(Optional.of(card));

        Card result = cardService.getCard(id);
        assertEquals(id, result.getId());
    }

    @Test
    void getCard_notFound_throwsException() {
        UUID id = UUID.randomUUID();
        when(cardRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(CardNotFoundException.class, () -> cardService.getCard(id));
    }

    @Test
    void getBalance_noCurrency_returnsBalanceInCents() {
        UUID cardId = UUID.randomUUID();
        Card card = new Card();
        card.setId(cardId);
        card.setCreditLimitInCents(100000);

        when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));
        when(transactionRepository.sumAmountByCardId(cardId)).thenReturn(30000L);

        BalanceResult response = cardService.getBalance(cardId, null);

        assertEquals(100000, response.creditLimitInCents());
        assertEquals(30000, response.totalSpentInCents());
        assertEquals(70000, response.availableBalanceInCents());
        assertNull(response.exchangeRate());
        assertNull(response.currency());
        assertNull(response.convertedAvailableBalanceInCents());
    }

    @Test
    void getBalance_withCurrency_convertsBalance() {
        UUID cardId = UUID.randomUUID();
        Card card = new Card();
        card.setId(cardId);
        card.setCreditLimitInCents(100000);

        when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));
        when(transactionRepository.sumAmountByCardId(cardId)).thenReturn(5000L);
        when(exchangeRateService.getLatestExchangeRate("Canada-Dollar"))
            .thenReturn(new BigDecimal("1.35"));

        BalanceResult response = cardService.getBalance(cardId, "Canada-Dollar");

        assertEquals(95000, response.availableBalanceInCents());
        assertEquals("Canada-Dollar", response.currency());
        assertEquals(new BigDecimal("1.35"), response.exchangeRate());
        assertEquals(128250L, response.convertedAvailableBalanceInCents());
    }

    @Test
    void getBalance_noTransactions_returnsFullLimit() {
        UUID cardId = UUID.randomUUID();
        Card card = new Card();
        card.setId(cardId);
        card.setCreditLimitInCents(100000);

        when(cardRepository.findById(cardId)).thenReturn(Optional.of(card));
        when(transactionRepository.sumAmountByCardId(cardId)).thenReturn(0L);

        BalanceResult response = cardService.getBalance(cardId, null);

        assertEquals(100000, response.availableBalanceInCents());
        assertEquals(0, response.totalSpentInCents());
    }
}
