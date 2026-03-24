package org.wexcard.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.wexcard.dto.CreateTransactionRequest;
import org.wexcard.dto.TransactionResponse;
import org.wexcard.dto.TransactionResult;
import org.wexcard.service.ExchangeRateService;
import org.wexcard.service.TransactionService;

import java.util.UUID;

@RestController
@RequestMapping("/api")
public class TransactionController {

    private final TransactionService transactionService;
    private final ExchangeRateService exchangeRateService;

    public TransactionController(TransactionService transactionService, ExchangeRateService exchangeRateService) {
        this.transactionService = transactionService;
        this.exchangeRateService = exchangeRateService;
    }

    @PostMapping("/cards/{cardId}/transactions")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse createTransaction(@PathVariable UUID cardId,
                                                  @Valid @RequestBody CreateTransactionRequest request) {
        var txn = transactionService.createTransaction(
            cardId, request.description(), request.transactionDate(), request.amountInCents()
        );
        return new TransactionResponse(
            txn.getId(), txn.getDescription(), txn.getTransactionDate(),
            txn.getAmountInCents(), null, null, null
        );
    }

    @GetMapping("/transactions/{id}")
    public TransactionResponse getTransaction(@PathVariable UUID id,
                                               @RequestParam(required = false) String currency) {
        if (currency != null && !currency.isBlank()) {
            exchangeRateService.validateCurrency(currency);
        }
        TransactionResult result = transactionService.getTransaction(id, currency);
        return new TransactionResponse(
            result.id(), result.description(), result.transactionDate(),
            result.amountInCents(), result.currency(), result.exchangeRate(),
            result.convertedAmountInCents()
        );
    }
}
