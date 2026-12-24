package com.calendario.persistence.tenant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@Table(name = "tenant_users", schema = "public")
@IdClass(TenantUserId.class)
public class TenantUserEntity {
    @Id
    @Column(name = "tenant", nullable = false, length = 10)
    public String tenant;

    @Id
    @Column(name = "user_id", nullable = false)
    public String userId;

    @Column(name = "email", length = 100)
    public String email;
}
