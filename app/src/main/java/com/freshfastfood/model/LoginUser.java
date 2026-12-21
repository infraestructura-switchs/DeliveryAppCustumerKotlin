
package com.freshfastfood.model;

import com.google.gson.annotations.SerializedName;

@SuppressWarnings("unused")
public class LoginUser {

    @SerializedName("ResponseCode")
    private String mResponseCode;
    @SerializedName("ResponseMsg")
    private String mResponseMsg;
    @SerializedName("Result")
    private String mResult;
    @SerializedName("user")
    private User mUser;
    @SerializedName("id_docs")
    private java.util.List<IdDocument> idDocs;
    @SerializedName("addresses")
    private java.util.List<Address> addresses;
    @SerializedName("d_charge")
    private int dCharge;
    @SerializedName("currency")
    private String currency;
    @SerializedName("token")
    private String token;
    @SerializedName("currency_config")
    private CurrencyConfig currencyConfig;

    public int getdCharge() {
        return dCharge;
    }

    public void setdCharge(int dCharge) {
        this.dCharge = dCharge;
    }

    public String getResponseCode() {
        return mResponseCode;
    }

    public void setResponseCode(String responseCode) {
        mResponseCode = responseCode;
    }

    public String getResponseMsg() {
        return mResponseMsg;
    }

    public void setResponseMsg(String responseMsg) {
        mResponseMsg = responseMsg;
    }

    public String getResult() {
        return mResult;
    }

    public void setResult(String result) {
        mResult = result;
    }

    public User getUser() {
        return mUser;
    }

    public void setUser(User user) {
        mUser = user;
    }

    public java.util.List<IdDocument> getIdDocs() {
        return idDocs;
    }

    public void setIdDocs(java.util.List<IdDocument> idDocs) {
        this.idDocs = idDocs;
    }

    public java.util.List<Address> getAddresses() {
        return addresses;
    }

    public void setAddresses(java.util.List<Address> addresses) {
        this.addresses = addresses;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public CurrencyConfig getCurrencyConfig() {
        return currencyConfig;
    }

    public void setCurrencyConfig(CurrencyConfig currencyConfig) {
        this.currencyConfig = currencyConfig;
    }

}
