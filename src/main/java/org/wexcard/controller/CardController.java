package org.wexcard.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.wexcard.dto.BalanceResponse;
import org.wexcard.dto.BalanceResult;
import org.wexcard.dto.CardResponse;
import org.wexcard.dto.CreateCardRequest;
import org.wexcard.model.Card;
import org.wexcard.service.CardService;
import org.wexcard.service.ExchangeRateService;

import java.util.UUID;

@RestController
@RequestMapping("/api/cards")
public class CardController {

    private final CardService cardService;
    private final ExchangeRateService exchangeRateService;

    public CardController(CardService cardService, ExchangeRateService exchangeRateService) {
        this.cardService = cardService;
        this.exchangeRateService = exchangeRateService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CardResponse createCard(@Valid @RequestBody CreateCardRequest request) {
        Card card = cardService.createCard(request.creditLimitInCents());
        return new CardResponse(card.getId(), card.getCreditLimitInCents());
    }

    @GetMapping("/{cardId}/balance")
    public BalanceResponse getBalance(@PathVariable UUID cardId,
                                      @RequestParam(required = false) String currency) {
        if (currency != null && !currency.isBlank()) {
            exchangeRateService.validateCurrency(currency);
        }
        BalanceResult result = cardService.getBalance(cardId, currency);
        return new BalanceResponse(
            result.cardId(), result.creditLimitInCents(), result.totalSpentInCents(),
            result.availableBalanceInCents(), result.currency(), result.exchangeRate(),
            result.convertedAvailableBalanceInCents()
        );
    }
}
