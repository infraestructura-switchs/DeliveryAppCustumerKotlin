package com.freshfastfood.model;

import com.google.gson.annotations.JsonAdapter;
import com.google.gson.annotations.SerializedName;

public class AddressCity {

    @SerializedName("city_id")
    @JsonAdapter(FlexibleIdAdapter.class)
    private String cityId;
    @SerializedName("city_name")
    private String cityName;

    public String getCityId() {
        return cityId;
    }

    public void setCityId(String cityId) {
        this.cityId = cityId;
    }

    public String getCityName() {
        return cityName;
    }

    public void setCityName(String cityName) {
        this.cityName = cityName;
    }
}
