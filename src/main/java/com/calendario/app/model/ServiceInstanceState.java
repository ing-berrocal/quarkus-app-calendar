package com.calendario.app.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

@Schema(description = "Service instance state", enumeration = {"ACTIVE", "INACTIVE", "ALLOW"})
public enum ServiceInstanceState {
    ACTIVE,
    INACTIVE,
    ALLOW;

    @JsonValue
    public String getValue() {
        return name();
    }

    @JsonCreator
    public static ServiceInstanceState fromValue(String value) {
        if (value == null) {
            return null;
        }
        for (ServiceInstanceState state : values()) {
            if (state.name().equalsIgnoreCase(value.trim())) {
                return state;
            }
        }
        throw new IllegalArgumentException("Invalid service instance state: " + value);
    }
}
