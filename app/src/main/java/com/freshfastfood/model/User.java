
package com.freshfastfood.model;

import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

@SuppressWarnings("unused")
public class User implements Serializable {

    @SerializedName("id")
    @Expose
    @com.google.gson.annotations.JsonAdapter(FlexibleIdAdapter.class)
    private String id;
    @SerializedName("name")
    @Expose
    private String name;
    @SerializedName("imei")
    @Expose
    private String imei;
    @SerializedName("email")
    @Expose
    private String email;
    @SerializedName("mobile")
    @Expose
    private String mobile;

    @SerializedName("ccode")
    @Expose
    private String ccode;
    @SerializedName("password")
    @Expose
    private String password;
    @SerializedName("landmark")
    @Expose
    private String landmark;
    @SerializedName("pincode")
    @Expose
    private String pincode;
    @SerializedName("area")
    @Expose
    private String area;
    @SerializedName("society")
    @Expose
    private String society;
    @SerializedName("hno")
    @Expose
    private String hno;
    @SerializedName("status")
    @Expose
    private String status;
    @SerializedName("rdate")
    @Expose
    private String rdate;
    @SerializedName("pin")
    @Expose
    private String pin;
    @SerializedName("user_id")
    @Expose
    @com.google.gson.annotations.JsonAdapter(FlexibleIdAdapter.class)
    private String userId;
    @SerializedName("type")
    @Expose
    private String type;
    @SerializedName("wallet")
    @Expose
    @com.google.gson.annotations.JsonAdapter(FlexibleIdAdapter.class)
    private String wallet;
    @SerializedName("identification_document_id")
    @Expose
    @com.google.gson.annotations.JsonAdapter(FlexibleIdAdapter.class)
    private String identificationDocumentId;
    @SerializedName("identification_number")
    @Expose
    private String identificationNumber;
    @SerializedName("identification_document")
    @Expose
    private IdDocument identificationDocument;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    /** Guest skip / OTP fallback stores this; PHP empty("0") is true so APIs use "00". */
    public static boolean isGuestSentinel(String value) {
        if (value == null) {
            return false;
        }
        String t = value.trim();
        return "0".equals(t) || "00".equals(t);
    }

    public static boolean isRealId(String value) {
        return isUsableId(value) && !isGuestSentinel(value);
    }

    /** Client/profile id, or users.id. Ignores guest "0" so a linked user_id can still be used. */
    public String resolveUid() {
        if (isRealId(id)) {
            return id.trim();
        }
        if (isRealId(userId)) {
            return userId.trim();
        }
        return null;
    }

    public void normalizeIds() {
        if (!isRealId(id) && isRealId(userId)) {
            id = userId.trim();
        }
    }

    public static boolean isUsableId(String value) {
        if (value == null) {
            return false;
        }
        String t = value.trim();
        return !t.isEmpty() && !"null".equalsIgnoreCase(t);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getImei() {
        return imei;
    }

    public void setImei(String imei) {
        this.imei = imei;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getLandmark() {
        return landmark;
    }

    public void setLandmark(String landmark) {
        this.landmark = landmark;
    }

    public String getPincode() {
        return pincode;
    }

    public void setPincode(String pincode) {
        this.pincode = pincode;
    }

    public String getArea() {
        return area;
    }

    public void setArea(String area) {
        this.area = area;
    }

    public String getSociety() {
        return society;
    }

    public void setSociety(String society) {
        this.society = society;
    }

    public String getHno() {
        return hno;
    }

    public void setHno(String hno) {
        this.hno = hno;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getRdate() {
        return rdate;
    }

    public void setRdate(String rdate) {
        this.rdate = rdate;
    }

    public String getPin() {
        return pin;
    }

    public void setPin(String pin) {
        this.pin = pin;
    }


    public String getCcode() {
        return ccode;
    }

    public void setCcode(String ccode) {
        this.ccode = ccode;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getWallet() {
        return wallet;
    }

    public void setWallet(String wallet) {
        this.wallet = wallet;
    }

    public String getIdentificationDocumentId() {
        return identificationDocumentId;
    }

    public void setIdentificationDocumentId(String identificationDocumentId) {
        this.identificationDocumentId = identificationDocumentId;
    }

    public String getIdentificationNumber() {
        return identificationNumber;
    }

    public void setIdentificationNumber(String identificationNumber) {
        this.identificationNumber = identificationNumber;
    }

    public IdDocument getIdentificationDocument() {
        return identificationDocument;
    }

    public void setIdentificationDocument(IdDocument identificationDocument) {
        this.identificationDocument = identificationDocument;
    }
}
