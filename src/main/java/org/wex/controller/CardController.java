package org.wex.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.wex.dto.BalanceResponse;
import org.wex.dto.CardResponse;
import org.wex.dto.CreateCardRequest;
import org.wex.model.Card;
import org.wex.service.CardService;
import org.wex.service.ExchangeRateService;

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
        return cardService.getBalance(cardId, currency);
    }
}
