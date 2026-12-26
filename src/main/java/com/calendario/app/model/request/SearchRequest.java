package com.calendario.app.model.request;

import jakarta.validation.constraints.Size;

public class SearchRequest {
    
    private Boolean phoneOrEmail;
    private String text;
    @Size(max = 10)
    private String tenant;

    public void setText(String text) {
        this.text = text;
    }

    public String getText() {
        return text;
    }

    public void setTenant(String tenant) {
        this.tenant = tenant;
    }

    public String getTenant() {
        return tenant;
    }
}
