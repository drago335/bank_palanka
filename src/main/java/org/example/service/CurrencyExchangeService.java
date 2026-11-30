package org.example.service;

import org.example.model.Currency;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.Map;


@Service
public class CurrencyExchangeService {

    private static final Logger log = LoggerFactory.getLogger(CurrencyExchangeService.class);
    private static final String EXCHANGE_API_URL = "https://api.frankfurter.app/latest?from=BGN&to=EUR,USD";

    private static final Map<Currency, BigDecimal> FALLBACK_RATES_FROM_BGN = Map.of(
            Currency.BGN, BigDecimal.ONE,
            Currency.EUR, new BigDecimal("0.511292"),
            Currency.USD, new BigDecimal("0.554017")
    );

    private final RestClient restClient;
    private Map<Currency, BigDecimal> cachedRatesFromBGN = new EnumMap<>(FALLBACK_RATES_FROM_BGN);
    private Instant lastUpdate = Instant.EPOCH;

    public CurrencyExchangeService() {
        this.restClient = RestClient.create();
    }

    public BigDecimal convert(BigDecimal amount, Currency from, Currency to){
        if(from == to) {
            return amount;
        }
        Map<Currency, BigDecimal> rates = getCurrentRates();

        BigDecimal amountInBgn = amount.divide(rates.get(from), 6, RoundingMode.HALF_UP);
        return amountInBgn.multiply(rates.get(to)).setScale(4, RoundingMode.HALF_UP);
    }

    private synchronized Map<Currency, BigDecimal> getCurrentRates(){
        if(Instant.now().isBefore(lastUpdate.plus (1, ChronoUnit.HOURS))){
            return cachedRatesFromBGN;
        }

        try{
            FrankfurterResponse response = restClient.get()
                    .uri(EXCHANGE_API_URL)
                    .retrieve()
                    .body(FrankfurterResponse.class);

            if(response != null && response.rates() != null){
                Map<Currency, BigDecimal> freshRates = new EnumMap<>(Currency.class);
                freshRates.put(Currency.BGN, BigDecimal.ONE);
                freshRates.put(Currency.EUR, response.rates().getOrDefault("EUR", FALLBACK_RATES_FROM_BGN.get(Currency.EUR)));
                freshRates.put(Currency.USD, response.rates().getOrDefault("USD", FALLBACK_RATES_FROM_BGN.get(Currency.USD)));

                this.cachedRatesFromBGN = freshRates;
                this.lastUpdate = Instant.now();
                log.info("Успешно обновени валутни курсове от ЕЦБ: {}",freshRates);
            }
        }catch (Exception ex){
            log.warn("Неуспешно извличане на валутни курсове от API ({}). Използват се кешираните/резервни стойности.",ex.getMessage());
        }

        return cachedRatesFromBGN;
    }

    private record FrankfurterResponse(String base, String date, Map<String, BigDecimal> rates){

    }

}
