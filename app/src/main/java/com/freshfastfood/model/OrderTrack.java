package com.freshfastfood.model;

import com.google.gson.annotations.SerializedName;

public class OrderTrack {

    @SerializedName("Result")
    private String result;
    @SerializedName("live")
    private String live;
    @SerializedName("status")
    private String status;
    @SerializedName("dest_lat")
    private Double destLat;
    @SerializedName("dest_lng")
    private Double destLng;
    @SerializedName("rider_lat")
    private Double riderLat;
    @SerializedName("rider_lng")
    private Double riderLng;
    @SerializedName("location_updated_at")
    private String locationUpdatedAt;

    public boolean isOk() {
        return "true".equalsIgnoreCase(result);
    }

    public boolean isLive() {
        return "1".equals(live) || "true".equalsIgnoreCase(live);
    }

    public String getStatus() {
        return status == null ? "" : status;
    }

    public Double getDestLat() {
        return destLat;
    }

    public Double getDestLng() {
        return destLng;
    }

    public Double getRiderLat() {
        return riderLat;
    }

    public Double getRiderLng() {
        return riderLng;
    }

    public String getLocationUpdatedAt() {
        return locationUpdatedAt == null ? "" : locationUpdatedAt;
    }
}
