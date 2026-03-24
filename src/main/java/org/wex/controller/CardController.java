package org.wex.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.wex.dto.BalanceResponse;
import org.wex.dto.CardResponse;
import org.wex.dto.CreateCardRequest;
import org.wex.model.Card;
import org.wex.service.CardService;

import java.util.UUID;

@RestController
@RequestMapping("/api/cards")
public class CardController {

    private final CardService cardService;

    public CardController(CardService cardService) {
        this.cardService = cardService;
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
        return cardService.getBalance(cardId, currency);
    }
}
