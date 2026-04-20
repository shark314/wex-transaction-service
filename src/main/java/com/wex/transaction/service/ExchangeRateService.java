package com.wex.transaction.service;

import com.wex.transaction.dto.TreasuryApiResponse;
import com.wex.transaction.exception.CurrencyConversionException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class ExchangeRateService {

    private final RestTemplate restTemplate;
    private final String treasuryApiUrl;

    public ExchangeRateService(RestTemplate restTemplate, @Value("${treasury.api.url}") String treasuryApiUrl) {
        this.restTemplate = restTemplate;
        this.treasuryApiUrl = treasuryApiUrl;
    }

    public BigDecimal getExchangeRate(LocalDate purchaseDate, String targetCurrency) {
        LocalDate sixMonthsAgo = purchaseDate.minusMonths(6);

        String filterParam = String.format("country_currency_desc:eq:%s,record_date:lte:%s,record_date:gte:%s",
                targetCurrency, purchaseDate.toString(), sixMonthsAgo.toString());

        String url = UriComponentsBuilder.fromUriString(treasuryApiUrl)
                .queryParam("filter", filterParam)
                .queryParam("sort", "-record_date") 
                .queryParam("page[size]", 1) 
                .build()
                .toUriString();

        TreasuryApiResponse response;
        try {
            response = restTemplate.getForObject(url, TreasuryApiResponse.class);
        } catch (Exception e) {
            throw new CurrencyConversionException("Failed to reach the Treasury Exchange API.", e);
        }

        if (response == null || response.data() == null || response.data().isEmpty()) {
            throw new CurrencyConversionException(
                    String.format("The purchase cannot be converted to the target currency. No exchange rate available for '%s' within 6 months prior to %s.", targetCurrency, purchaseDate)
            );
        }

        return response.data().get(0).exchangeRate();
    }
}