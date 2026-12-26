-- Run once on an existing database before deploying the tenant-aware application.
BEGIN;

ALTER TABLE public.appointment ADD COLUMN tenant varchar(10);
ALTER TABLE public.tercero ADD COLUMN tenant varchar(10);

ALTER TABLE public.appointment
    ADD CONSTRAINT FK_APPOINTMENT_EMPRESA_TENANT
        FOREIGN KEY (tenant) REFERENCES public.empresa (tenant);
ALTER TABLE public.tercero
    ADD CONSTRAINT FK_TERCERO_EMPRESA_TENANT
        FOREIGN KEY (tenant) REFERENCES public.empresa (tenant);

DROP VIEW public.view_appointment;
CREATE VIEW public.view_appointment AS
SELECT a.id, a.created_date, a.appointment_date, a.appointment_time, a.appointment_time_end,
       a.service_id, a.employee_id, a.tenant, s.title AS description, t.id AS customer_id,
       t.fullname AS customer_name, t.telephone_number AS customer_telephone,
       t.email AS customer_email, a.status, e.full_name AS employee_name
FROM public.appointment a
LEFT JOIN public.service s ON s.id = a.service_id
LEFT JOIN public.tercero t ON t.id = a.customer_id
LEFT JOIN public.employee e ON e.id = a.employee_id;

COMMIT;
