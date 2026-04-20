package com.wex.transaction.service;

import com.wex.transaction.dto.TreasuryApiResponse;
import com.wex.transaction.exception.CurrencyConversionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExchangeRateServiceTest {

    @Mock
    private RestTemplate restTemplate;

    private ExchangeRateService exchangeRateService;

    @BeforeEach
    void setUp() {
        exchangeRateService = new ExchangeRateService(restTemplate, "https://treasury.example/rates");
    }

    @Test
    void getExchangeRateReturnsTheMostRecentMatchingRate() {
        LocalDate purchaseDate = LocalDate.of(2023, 10, 15);
        TreasuryApiResponse response = new TreasuryApiResponse(List.of(
                new TreasuryApiResponse.ExchangeRateData("2023-09-30", new BigDecimal("1.352"), "Canada-Dollar")
        ));

        when(restTemplate.getForObject(org.mockito.ArgumentMatchers.anyString(), eq(TreasuryApiResponse.class)))
                .thenReturn(response);

        BigDecimal rate = exchangeRateService.getExchangeRate(purchaseDate, "Canada-Dollar");

        assertEquals(new BigDecimal("1.352"), rate);

        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        verify(restTemplate).getForObject(urlCaptor.capture(), eq(TreasuryApiResponse.class));
        String requestedUrl = urlCaptor.getValue();

        org.junit.jupiter.api.Assertions.assertAll(
                () -> org.junit.jupiter.api.Assertions.assertTrue(requestedUrl.startsWith("https://treasury.example/rates")),
                () -> org.junit.jupiter.api.Assertions.assertTrue(requestedUrl.contains("filter=country_currency_desc:eq:Canada-Dollar")),
                () -> org.junit.jupiter.api.Assertions.assertTrue(requestedUrl.contains("record_date:lte:2023-10-15")),
                () -> org.junit.jupiter.api.Assertions.assertTrue(requestedUrl.contains("record_date:gte:2023-04-15")),
                () -> org.junit.jupiter.api.Assertions.assertTrue(requestedUrl.contains("sort=-record_date")),
                () -> org.junit.jupiter.api.Assertions.assertTrue(
                        requestedUrl.contains("page%5Bsize%5D=1") || requestedUrl.contains("page[size]=1")
                )
        );
    }

    @Test
    void getExchangeRateThrowsWhenNoRateExistsWithinSixMonths() {
        LocalDate purchaseDate = LocalDate.of(2023, 10, 15);

        when(restTemplate.getForObject(org.mockito.ArgumentMatchers.anyString(), eq(TreasuryApiResponse.class)))
                .thenReturn(new TreasuryApiResponse(List.of()));

        CurrencyConversionException ex = assertThrows(
                CurrencyConversionException.class,
                () -> exchangeRateService.getExchangeRate(purchaseDate, "Canada-Dollar")
        );

        assertEquals("The purchase cannot be converted to the target currency. No exchange rate available for 'Canada-Dollar' within 6 months prior to 2023-10-15.", ex.getMessage());
    }

    @Test
    void getExchangeRateThrowsWhenResponseIsNull() {
        when(restTemplate.getForObject(org.mockito.ArgumentMatchers.anyString(), eq(TreasuryApiResponse.class)))
                .thenReturn(null);

        CurrencyConversionException ex = assertThrows(
                CurrencyConversionException.class,
                () -> exchangeRateService.getExchangeRate(LocalDate.of(2023, 10, 15), "Canada-Dollar")
        );

        assertEquals("The purchase cannot be converted to the target currency. No exchange rate available for 'Canada-Dollar' within 6 months prior to 2023-10-15.", ex.getMessage());
    }

    @Test
    void getExchangeRateWrapsUnexpectedRestClientFailures() {
        RuntimeException cause = new RuntimeException("timeout");

        when(restTemplate.getForObject(org.mockito.ArgumentMatchers.anyString(), eq(TreasuryApiResponse.class)))
                .thenThrow(cause);

        CurrencyConversionException ex = assertThrows(
                CurrencyConversionException.class,
                () -> exchangeRateService.getExchangeRate(LocalDate.of(2023, 10, 15), "Canada-Dollar")
        );

        assertEquals("Failed to reach the Treasury Exchange API.", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex.getCause());
    }
}
