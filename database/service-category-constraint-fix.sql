-- One-off schema fix for the ServiceCategory CHECK constraint (client-search feature).
--
-- ServiceCategory is stored as EnumType.STRING. Hibernate generates a CHECK constraint
-- (service_category_check) listing the allowed enum values, but with ddl-auto:update it only
-- creates that constraint once and NEVER updates it when the enum changes. After the enum was
-- renamed/expanded for the client-search feature, the database constraint still allowed only the
-- old values (HAIR, NAILS, MASSAGE, MEDICAL_CONSULT, DENTAL, FITNESS_SESSION, LEGAL_CONSULT, OTHER),
-- so inserting a service with any new value (e.g. FITNESS) failed with:
--   ERROR: new row for relation "service" violates check constraint "service_category_check" (SQLState 23514)
--
-- This drops the stale constraint and recreates it from the current ServiceCategory enum.
-- Run once against the PostgreSQL `timetag` database after deploying the enum change. Pairs with
-- database/category-rename.sql, which migrates existing row VALUES; this fixes the CONSTRAINT.
-- (H2 integration tests use create-drop, so the constraint is always rebuilt fresh there.)

ALTER TABLE service DROP CONSTRAINT IF EXISTS service_category_check;
ALTER TABLE service ADD CONSTRAINT service_category_check
  CHECK (category IN (
    'BEAUTY', 'HAIR', 'BARBER', 'NAILS', 'SKINCARE', 'MASSAGE', 'WELLNESS', 'FITNESS',
    'MEDICAL', 'DENTAL', 'PET', 'HOME_SERVICES', 'AUTO', 'EDUCATION', 'LEGAL', 'OTHER'
  ));
