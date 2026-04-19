package com.wex.transaction.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;

public record TreasuryApiResponse(List<ExchangeRateData> data) {
    
    public record ExchangeRateData(
        @JsonProperty("record_date") 
        String recordDate,
        
        @JsonProperty("exchange_rate") 
        BigDecimal exchangeRate,
        
        @JsonProperty("country_currency_desc") 
        String countryCurrencyDesc
    ) {}
}