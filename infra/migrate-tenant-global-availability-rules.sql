-- Run once to associate global availability rules with a tenant.
-- Existing rules keep a null tenant and remain shared across all tenants.
BEGIN;

ALTER TABLE public.service_availability_rule
    ADD COLUMN tenant varchar(10);

ALTER TABLE public.service_availability_rule
    ADD CONSTRAINT FK_SERVICE_AVAILABILITY_RULE_EMPRESA_TENANT
        FOREIGN KEY (tenant) REFERENCES public.empresa (tenant);

COMMIT;
