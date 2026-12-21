package com.freshfastfood.model;

import com.google.gson.annotations.SerializedName;

public class CurrencyConfig {

    @SerializedName("id")
    private String id;
    @SerializedName("currency_name")
    private String currencyName;
    @SerializedName("currency_code")
    private String currencyCode;
    @SerializedName("currency_symbol")
    private String currencySymbol;
    @SerializedName("currency_position")
    private String currencyPosition;
    @SerializedName("no_of_decimal")
    private String noOfDecimal;
    @SerializedName("thousand_separator")
    private String thousandSeparator;
    @SerializedName("decimal_separator")
    private String decimalSeparator;
    @SerializedName("exchange_rate")
    private String exchangeRate;
    @SerializedName("usd_price")
    private String usdPrice;
    @SerializedName("is_cryptocurrency")
    private String isCryptocurrency;

    public String getId() {
        return id;
    }

    public String getCurrencyName() {
        return currencyName;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public String getCurrencySymbol() {
        return currencySymbol;
    }

    public String getCurrencyPosition() {
        return currencyPosition;
    }

    public String getNoOfDecimal() {
        return noOfDecimal;
    }

    public String getThousandSeparator() {
        return thousandSeparator;
    }

    public String getDecimalSeparator() {
        return decimalSeparator;
    }

    public String getExchangeRate() {
        return exchangeRate;
    }

    public String getUsdPrice() {
        return usdPrice;
    }

    public String getIsCryptocurrency() {
        return isCryptocurrency;
    }
}
