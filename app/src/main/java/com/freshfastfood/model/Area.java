package com.freshfastfood.model;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import java.util.List;

public class Area {

    @SerializedName("data")
    @Expose
    private List<AreaD> data = null;
    @SerializedName("cities")
    @Expose
    private List<AddressCity> cities = null;
    @SerializedName("ResponseCode")
    @Expose
    private String responseCode;
    @SerializedName("Result")
    @Expose
    private String result;
    @SerializedName("ResponseMsg")
    @Expose
    private String responseMsg;

    public List<AreaD> getData() {
        return data;
    }

    public void setData(List<AreaD> data) {
        this.data = data;
    }

    public List<AddressCity> getCities() {
        return cities;
    }

    public void setCities(List<AddressCity> cities) {
        this.cities = cities;
    }

    public String getResponseCode() {
        return responseCode;
    }

    public void setResponseCode(String responseCode) {
        this.responseCode = responseCode;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getResponseMsg() {
        return responseMsg;
    }

    public void setResponseMsg(String responseMsg) {
        this.responseMsg = responseMsg;
    }

}
