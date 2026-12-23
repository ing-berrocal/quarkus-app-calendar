-- Run once on an existing database, before deploying the updated application.
BEGIN;

ALTER TABLE public.appointment ADD COLUMN service_id integer;
ALTER TABLE public.appointment ADD COLUMN employee_id integer;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM public.appointment a
        LEFT JOIN public.service_instance si ON si.id = a.service_instance
        WHERE a.service_instance IS NOT NULL AND si.id IS NULL
    ) THEN
        RAISE EXCEPTION 'Cannot migrate appointments with missing service instances';
    END IF;
END $$;

UPDATE public.appointment a
SET service_id = si.service_id, employee_id = si.employee_id
FROM public.service_instance si
WHERE si.id = a.service_instance;

ALTER TABLE public.appointment
    ADD CONSTRAINT FK_appointment_service FOREIGN KEY(service_id) REFERENCES public.service(id),
    ADD CONSTRAINT FK_appointment_employee FOREIGN KEY(employee_id) REFERENCES public.employee(id);

DROP VIEW public.view_appointment;
ALTER TABLE public.appointment DROP COLUMN service_instance;

CREATE VIEW public.view_appointment AS
SELECT a.id, a.created_date, a.appointment_date, a.appointment_time, a.appointment_time_end,
       a.service_id, a.employee_id, s.title AS description, t.id AS customer_id,
       t.fullname AS customer_name, t.telephone_number AS customer_telephone,
       t.email AS customer_email, a.status, e.full_name AS employee_name
FROM public.appointment a
LEFT JOIN public.service s ON s.id = a.service_id
LEFT JOIN public.tercero t ON t.id = a.customer_id
LEFT JOIN public.employee e ON e.id = a.employee_id;

COMMIT;
