package org.wex.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.wex.dto.CreateTransactionRequest;
import org.wex.dto.TransactionResponse;
import org.wex.service.ExchangeRateService;
import org.wex.service.TransactionService;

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
            txn.getAmountInCents(), null, null
        );
    }

    @GetMapping("/transactions/{id}")
    public TransactionResponse getTransaction(@PathVariable UUID id,
                                               @RequestParam(required = false) String currency) {
        if (currency != null && !currency.isBlank()) {
            exchangeRateService.validateCurrency(currency);
        }
        return transactionService.getTransaction(id, currency);
    }
}
