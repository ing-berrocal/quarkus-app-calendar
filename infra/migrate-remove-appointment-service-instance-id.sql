-- Run once on an existing database before deploying the updated application.
BEGIN;

ALTER TABLE public.appointment DROP COLUMN IF EXISTS service_instance_id;

COMMIT;
