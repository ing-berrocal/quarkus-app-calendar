package com.calendario.persistence.tenant;

import java.io.Serializable;
import java.util.Objects;

public class TenantUserId implements Serializable {
    private String tenant;
    private String userId;

    public TenantUserId() {
    }

    public TenantUserId(String tenant, String userId) {
        this.tenant = tenant;
        this.userId = userId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof TenantUserId that)) {
            return false;
        }
        return Objects.equals(tenant, that.tenant) && Objects.equals(userId, that.userId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tenant, userId);
    }
}
