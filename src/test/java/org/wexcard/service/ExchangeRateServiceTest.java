package org.wexcard.service;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import org.junit.jupiter.api.*;
import org.wexcard.exception.ExchangeRateNotFoundException;
import org.wexcard.exception.InvalidCurrencyException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.*;

class ExchangeRateServiceTest {

    private static WireMockServer wireMock;
    private ExchangeRateService service;

    @BeforeAll
    static void startWireMock() {
        wireMock = new WireMockServer(WireMockConfiguration.wireMockConfig().dynamicPort());
        wireMock.start();
    }

    @AfterAll
    static void stopWireMock() {
        wireMock.stop();
    }

    @BeforeEach
    void setUp() {
        wireMock.resetAll();
        service = new ExchangeRateService(wireMock.baseUrl());
    }

    @Test
    void getExchangeRate_returnsRate() {
        wireMock.stubFor(get(urlPathEqualTo("/"))
            .willReturn(okJson("{\"data\":[{\"exchange_rate\":\"1.35\",\"record_date\":\"2025-03-10\",\"country_currency_desc\":\"Canada-Dollar\"}]}")));

        BigDecimal rate = service.getExchangeRate("Canada-Dollar", LocalDate.of(2025, 3, 15));
        assertEquals(new BigDecimal("1.35"), rate);
    }

    @Test
    void getExchangeRate_noData_throwsException() {
        wireMock.stubFor(get(urlPathEqualTo("/"))
            .willReturn(okJson("{\"data\":[]}")));

        assertThrows(ExchangeRateNotFoundException.class,
            () -> service.getExchangeRate("Fake-Currency", LocalDate.of(2025, 3, 15)));
    }

    @Test
    void getAvailableCurrencies_returnsList() {
        wireMock.stubFor(get(urlPathEqualTo("/"))
            .withQueryParam("fields", equalTo("country_currency_desc"))
            .willReturn(okJson("{\"data\":[" +
                "{\"country_currency_desc\":\"Canada-Dollar\"}," +
                "{\"country_currency_desc\":\"Canada-Dollar\"}," +
                "{\"country_currency_desc\":\"Euro Zone-Euro\"}" +
                "]}")));

        List<String> currencies = service.getAvailableCurrencies();
        assertEquals(2, currencies.size());
        assertEquals("Canada-Dollar", currencies.get(0));
        assertEquals("Euro Zone-Euro", currencies.get(1));
    }

    @Test
    void getAvailableCurrencies_emptyData_returnsEmptyList() {
        wireMock.stubFor(get(urlPathEqualTo("/"))
            .withQueryParam("fields", equalTo("country_currency_desc"))
            .willReturn(okJson("{\"data\":[]}")));

        List<String> currencies = service.getAvailableCurrencies();
        assertTrue(currencies.isEmpty());
    }

    @Test
    void validateCurrency_validCurrency_doesNotThrow() {
        wireMock.stubFor(get(urlPathEqualTo("/"))
            .withQueryParam("fields", equalTo("country_currency_desc"))
            .willReturn(okJson("{\"data\":[{\"country_currency_desc\":\"Canada-Dollar\"}]}")));

        assertDoesNotThrow(() -> service.validateCurrency("Canada-Dollar"));
    }

    @Test
    void validateCurrency_invalidCurrency_throwsException() {
        wireMock.stubFor(get(urlPathEqualTo("/"))
            .withQueryParam("fields", equalTo("country_currency_desc"))
            .willReturn(okJson("{\"data\":[{\"country_currency_desc\":\"Canada-Dollar\"}]}")));

        assertThrows(InvalidCurrencyException.class,
            () -> service.validateCurrency("Fake-Currency"));
    }

    @Test
    void getLatestExchangeRate_returnsRate() {
        wireMock.stubFor(get(urlPathEqualTo("/"))
            .willReturn(okJson("{\"data\":[{\"exchange_rate\":\"0.92\",\"record_date\":\"2025-12-31\",\"country_currency_desc\":\"Euro Zone-Euro\"}]}")));

        BigDecimal rate = service.getLatestExchangeRate("Euro Zone-Euro");
        assertEquals(new BigDecimal("0.92"), rate);
    }
}
