package com.wex.transaction.service;

import com.wex.transaction.exception.CurrencyConversionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

@SpringBootTest
class ExchangeRateServiceTest {

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private ExchangeRateService exchangeRateService;

    private MockRestServiceServer mockServer;

    @BeforeEach
    void setUp() {
        mockServer = MockRestServiceServer.createServer(restTemplate);
    }

    @Test
    void testGetExchangeRate_Success() {
        LocalDate purchaseDate = LocalDate.of(2023, 10, 15);
        String mockResponse = """
            {
                "data": [
                    {
                        "record_date": "2023-09-30",
                        "country_currency_desc": "Canada-Dollar",
                        "exchange_rate": "1.352"
                    }
                ]
            }
            """;

        // Mocks the RestTemplate so it doesn't actually hit the external internet during testing
        mockServer.expect(method(HttpMethod.GET))
                .andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));

        BigDecimal rate = exchangeRateService.getExchangeRate(purchaseDate, "Canada-Dollar");

        assertEquals(new BigDecimal("1.352"), rate);
        mockServer.verify();
    }

    @Test
    void testGetExchangeRate_NoDataWithin6Months_ThrowsException() {
        LocalDate purchaseDate = LocalDate.of(2023, 10, 15);
        
        // Simulating the Treasury API returning an empty data array
        String mockResponse = "{\"data\": []}";

        mockServer.expect(method(HttpMethod.GET))
                .andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));

        // Verifying that the 6-month rule throws the proper custom exception
        CurrencyConversionException ex = assertThrows(CurrencyConversionException.class, 
            () -> exchangeRateService.getExchangeRate(purchaseDate, "Canada-Dollar"));

        assertEquals("The purchase cannot be converted to the target currency. No exchange rate available for 'Canada-Dollar' within 6 months prior to 2023-10-15.", ex.getMessage());
        mockServer.verify();
    }
}