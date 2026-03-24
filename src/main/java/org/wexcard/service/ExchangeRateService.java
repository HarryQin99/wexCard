package org.wexcard.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.wexcard.exception.ExchangeRateNotFoundException;
import org.wexcard.exception.InvalidCurrencyException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExchangeRateService {

    private final RestClient restClient;

    public ExchangeRateService(@Value("${treasury.api.base-url}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    public void validateCurrency(String currency) {
        List<String> available = getAvailableCurrencies();
        if (!available.contains(currency)) {
            throw new InvalidCurrencyException(
                "Invalid currency: " + currency + ". Use GET /api/currencies for available options."
            );
        }
    }

    public BigDecimal getExchangeRate(String currency, LocalDate transactionDate) {
        LocalDate sixMonthsBefore = transactionDate.minusMonths(6);

        String filter = String.format(
            "country_currency_desc:eq:%s,record_date:lte:%s,record_date:gte:%s",
            currency, transactionDate, sixMonthsBefore
        );

        JsonNode data = fetchRates(filter, "-record_date", 1);

        if (data == null || data.isEmpty()) {
            throw new ExchangeRateNotFoundException(
                "Cannot convert to " + currency + " — no exchange rate available within 6 months of " + transactionDate
            );
        }

        return new BigDecimal(data.get(0).get("exchange_rate").asText());
    }

    public List<String> getAvailableCurrencies() {
        JsonNode body = restClient.get()
            .uri(uri -> uri
                .queryParam("fields", "country_currency_desc")
                .queryParam("sort", "country_currency_desc")
                .queryParam("page[size]", 10000)
                .build())
            .retrieve()
            .body(JsonNode.class);

        JsonNode data = body != null ? body.get("data") : null;
        if (data == null || data.isEmpty()) {
            return List.of();
        }

        List<String> currencies = new ArrayList<>();
        for (JsonNode node : data) {
            String name = node.get("country_currency_desc").asText();
            if (!currencies.contains(name)) {
                currencies.add(name);
            }
        }
        return currencies;
    }

    public BigDecimal getLatestExchangeRate(String currency) {
        String filter = String.format("country_currency_desc:eq:%s", currency);

        JsonNode data = fetchRates(filter, "-record_date", 1);

        if (data == null || data.isEmpty()) {
            throw new ExchangeRateNotFoundException(
                "Cannot find exchange rate for " + currency
            );
        }

        return new BigDecimal(data.get(0).get("exchange_rate").asText());
    }

    private JsonNode fetchRates(String filter, String sort, int pageSize) {
        JsonNode body = restClient.get()
            .uri(uri -> uri
                .queryParam("fields", "country_currency_desc,exchange_rate,record_date")
                .queryParam("filter", filter)
                .queryParam("sort", sort)
                .queryParam("page[size]", pageSize)
                .build())
            .retrieve()
            .body(JsonNode.class);

        return body != null ? body.get("data") : null;
    }
}
