package org.wexcard.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.wexcard.dto.BalanceResult;
import org.wexcard.exception.CardNotFoundException;
import org.wexcard.model.Card;
import org.wexcard.repository.CardRepository;
import org.wexcard.repository.TransactionRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;

@Service
public class CardService {

    private final CardRepository cardRepository;
    private final TransactionRepository transactionRepository;
    private final ExchangeRateService exchangeRateService;

    public CardService(CardRepository cardRepository, TransactionRepository transactionRepository, ExchangeRateService exchangeRateService) {
        this.cardRepository = cardRepository;
        this.transactionRepository = transactionRepository;
        this.exchangeRateService = exchangeRateService;
    }

    @Transactional
    public Card createCard(long creditLimitInCents) {
        Card card = new Card();
        card.setCreditLimitInCents(creditLimitInCents);
        return cardRepository.save(card);
    }

    public Card getCard(UUID id) {
        return cardRepository.findById(id)
            .orElseThrow(() -> new CardNotFoundException("Card not found: " + id));
    }

    @Transactional(readOnly = true)
    public BalanceResult getBalance(UUID cardId, String currency) {
        Card card = getCard(cardId);
        long totalSpent = transactionRepository.sumAmountByCardId(cardId);
        long availableBalance = card.getCreditLimitInCents() - totalSpent;

        if (currency == null || currency.isBlank()) {
            return new BalanceResult(cardId, card.getCreditLimitInCents(), totalSpent, availableBalance, null, null, null);
        }

        BigDecimal rate = exchangeRateService.getLatestExchangeRate(currency);
        long convertedCents = BigDecimal.valueOf(availableBalance)
            .multiply(rate)
            .setScale(0, RoundingMode.HALF_UP)
            .longValueExact();

        return new BalanceResult(cardId, card.getCreditLimitInCents(), totalSpent, availableBalance, currency, rate, convertedCents);
    }
}
