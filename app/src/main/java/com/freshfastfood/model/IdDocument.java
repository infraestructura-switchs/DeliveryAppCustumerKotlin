package com.freshfastfood.model;

import com.google.gson.annotations.SerializedName;

@SuppressWarnings("unused")
public class IdDocument {

    @SerializedName("id")
    @com.google.gson.annotations.JsonAdapter(FlexibleIdAdapter.class)
    private String id;
    @SerializedName("code")
    private String code;
    @SerializedName("name")
    private String name;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String label() {
        String c = code != null ? code : "";
        String n = name != null ? name : "";
        if (!c.isEmpty() && !n.isEmpty()) {
            return c + " — " + n;
        }
        return !n.isEmpty() ? n : c;
    }
}
