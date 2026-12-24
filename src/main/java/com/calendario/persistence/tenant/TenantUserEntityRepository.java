package com.calendario.persistence.tenant;

import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class TenantUserEntityRepository
        implements PanacheRepositoryBase<TenantUserEntity, TenantUserId> {
}
