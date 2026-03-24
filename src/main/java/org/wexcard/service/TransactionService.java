package org.wexcard.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.wexcard.dto.TransactionResult;
import org.wexcard.exception.TransactionNotFoundException;
import org.wexcard.model.Card;
import org.wexcard.model.Transaction;
import org.wexcard.repository.TransactionRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.UUID;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final CardService cardService;
    private final ExchangeRateService exchangeRateService;

    public TransactionService(TransactionRepository transactionRepository, CardService cardService, ExchangeRateService exchangeRateService) {
        this.transactionRepository = transactionRepository;
        this.cardService = cardService;
        this.exchangeRateService = exchangeRateService;
    }

    @Transactional
    public Transaction createTransaction(UUID cardId, String description, LocalDate transactionDate, long amountInCents) {
        Card card = cardService.getCard(cardId);
        Transaction txn = new Transaction();
        txn.setCard(card);
        txn.setDescription(description);
        txn.setTransactionDate(transactionDate);
        txn.setAmountInCents(amountInCents);
        return transactionRepository.save(txn);
    }

    @Transactional(readOnly = true)
    public TransactionResult getTransaction(UUID transactionId, String currency) {
        Transaction txn = transactionRepository.findById(transactionId)
            .orElseThrow(() -> new TransactionNotFoundException("Transaction not found: " + transactionId));

        if (currency == null || currency.isBlank()) {
            return new TransactionResult(
                txn.getId(), txn.getDescription(), txn.getTransactionDate(),
                txn.getAmountInCents(), null, null, null
            );
        }

        BigDecimal rate = exchangeRateService.getExchangeRate(currency, txn.getTransactionDate());
        long convertedCents = BigDecimal.valueOf(txn.getAmountInCents())
            .multiply(rate)
            .setScale(0, RoundingMode.HALF_UP)
            .longValueExact();

        return new TransactionResult(
            txn.getId(), txn.getDescription(), txn.getTransactionDate(),
            txn.getAmountInCents(), currency, rate, convertedCents
        );
    }
}
