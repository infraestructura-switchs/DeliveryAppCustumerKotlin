
package com.freshfastfood.model;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

@SuppressWarnings("unused")
public class Address implements Serializable {


    @SerializedName("area")
    private String area;
    @SerializedName("hno")
    private String hno;
    @SerializedName("id")
    @com.google.gson.annotations.JsonAdapter(FlexibleIdAdapter.class)
    private String id;
    @SerializedName("landmark")
    private String landmark;
    @SerializedName("name")
    private String name;
    @SerializedName("pincode")
    private String pincode;
    @SerializedName("society")
    private String society;
    @SerializedName("status")
    private String status;
    @SerializedName("type")
    private String type;
    @SerializedName("uid")
    @com.google.gson.annotations.JsonAdapter(FlexibleIdAdapter.class)
    private String uid;
    @SerializedName("delivery_charge")
    private Float deliveryCharge;
    @SerializedName("line")
    private String line;
    @SerializedName("city_id")
    @com.google.gson.annotations.JsonAdapter(FlexibleIdAdapter.class)
    private String cityId;
    @SerializedName("city_name")
    private String cityName;
    @SerializedName("IS_UPDATE_NEED")
    private boolean isUpdateNeed;

    public boolean isUpdateNeed() {
        return isUpdateNeed;
    }

    public void setUpdateNeed(boolean updateNeed) {
        this.isUpdateNeed = updateNeed;
    }

    public float getDeliveryCharge() {
        return deliveryCharge == null ? 0f : deliveryCharge;
    }

    public void setDeliveryCharge(float deliveryCharge) {
        this.deliveryCharge = deliveryCharge;
    }

    public String getHno() {
        return hno;
    }

    public void setHno(String hno) {
        this.hno = hno;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getLandmark() {
        return landmark;
    }

    public void setLandmark(String landmark) {
        this.landmark = landmark;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPincode() {
        return pincode;
    }

    public void setPincode(String pincode) {
        this.pincode = pincode;
    }

    public String getSociety() {
        return society;
    }

    public void setSociety(String society) {
        this.society = society;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getLine() {
        return line;
    }

    public void setLine(String line) {
        this.line = line;
    }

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

    /** One-line address for profile / lists. */
    public String displayLine() {
        if (line != null && !line.trim().isEmpty() && !"null".equalsIgnoreCase(line.trim())) {
            String shown = line.trim();
            if (cityName != null && !cityName.trim().isEmpty() && !shown.toLowerCase().contains(cityName.trim().toLowerCase())) {
                shown = shown + ", " + cityName.trim();
            }
            return shown;
        }
        StringBuilder b = new StringBuilder();
        appendPart(b, hno);
        appendPart(b, society);
        appendPart(b, area);
        appendPart(b, cityName);
        appendPart(b, landmark);
        appendPart(b, pincode);
        return b.toString();
    }

    private static void appendPart(StringBuilder b, String part) {
        if (part == null) {
            return;
        }
        String t = part.trim();
        if (t.isEmpty() || "null".equalsIgnoreCase(t) || "-".equals(t) || "0".equals(t)) {
            return;
        }
        if (b.length() > 0) {
            b.append(", ");
        }
        b.append(t);
    }
}
