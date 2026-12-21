
package com.freshfastfood.model;

import com.google.gson.annotations.SerializedName;

@SuppressWarnings("unused")
public class OrderDatum {

    @SerializedName("id")
    private String mId;
    @SerializedName("oid")
    private String mOid;
    @SerializedName("order_date")
    private String mOrderDate;
    @SerializedName("ddate")
    private String mDdate;
    @SerializedName("timesloat")
    private String mTimesloat;
    @SerializedName("status")
    private String mStatus;
    @SerializedName("total")
    private String totalamt;

    public String getTotalamt() {
        return totalamt;
    }

    public void setTotalamt(String totalamt) {
        this.totalamt = totalamt;
    }

    public String getId() {
        return mId;
    }

    public void setId(String id) {
        mId = id;
    }

    public String getOid() {
        return mOid;
    }

    public void setOid(String oid) {
        mOid = oid;
    }

    public String getOrderDate() {
        return mOrderDate;
    }

    public void setOrderDate(String orderDate) {
        mOrderDate = orderDate;
    }

    public String getDdate() {
        return mDdate;
    }

    public void setDdate(String ddate) {
        mDdate = ddate;
    }

    public String getTimesloat() {
        return mTimesloat;
    }

    public void setTimesloat(String timesloat) {
        mTimesloat = timesloat;
    }

    public String getStatusRaw() {
        return mStatus == null ? "" : mStatus;
    }

    public String getStatus() {
        if (mStatus == null || mStatus.isEmpty()) {
            return "";
        }
        return mStatus.substring(0, 1).toUpperCase() + mStatus.substring(1).toLowerCase();
    }

    public void setStatus(String status) {
        mStatus = status;
    }

}
