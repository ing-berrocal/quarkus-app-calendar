package com.calendario.persistence.tenant;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@Immutable
@Table(name = "company_tenant", schema = "public")
@IdClass(TenantUserId.class)
public class CompanyTenantEntity {
    @Id
    @Column(name = "tenant")
    public String tenant;

    @Id
    @Column(name = "user_id")
    public String userId;

    @Column(name = "razon_social")
    public String razonSocial;
}
