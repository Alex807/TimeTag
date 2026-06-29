-- Fix all stale enum CHECK constraints.
--
-- Hibernate generates a `<table>_<column>_check` constraint for every @Enumerated(STRING) column
-- from the enum's values AT TABLE-CREATION TIME. `ddl-auto: update` never updates these constraints
-- when an enum gains a value, so the DB keeps rejecting the new values (SQLState 23514). This script
-- drops and recreates every enum check constraint with the enum's CURRENT full value set.
--
-- Idempotent: DROP ... IF EXISTS + ADD recreates each constraint, so it's safe to re-run after any
-- future enum change (just update the value list). Run against the `timetag` database.
--   psql -U postgres -d timetag -f database/fix-enum-check-constraints.sql

BEGIN;

-- user_account.role  (UserRole) — the one currently failing on ADMIN
ALTER TABLE user_account DROP CONSTRAINT IF EXISTS user_account_role_check;
ALTER TABLE user_account ADD CONSTRAINT user_account_role_check
    CHECK (role IN ('ADMIN', 'OWNER', 'EMPLOYEE', 'CLIENT'));

-- business.business_category  (BusinessCategory)
ALTER TABLE business DROP CONSTRAINT IF EXISTS business_business_category_check;
ALTER TABLE business ADD CONSTRAINT business_business_category_check
    CHECK (business_category IN ('MEDICAL', 'BEAUTY', 'CONSULTING', 'FITNESS', 'LEGAL', 'EDUCATION',
                                 'FINANCE', 'REAL_ESTATE', 'RESTAURANT', 'RETAIL', 'TECHNOLOGY', 'OTHER'));

-- business.currency  (SupportedCurrency)
ALTER TABLE business DROP CONSTRAINT IF EXISTS business_currency_check;
ALTER TABLE business ADD CONSTRAINT business_currency_check
    CHECK (currency IN ('USD', 'EUR', 'GBP', 'RON', 'CAD', 'AUD', 'CHF', 'JPY'));

-- service.category  (ServiceCategory)
ALTER TABLE service DROP CONSTRAINT IF EXISTS service_category_check;
ALTER TABLE service ADD CONSTRAINT service_category_check
    CHECK (category IN ('BEAUTY', 'HAIR', 'BARBER', 'NAILS', 'SKINCARE', 'MASSAGE', 'WELLNESS',
                        'FITNESS', 'MEDICAL', 'DENTAL', 'PET', 'HOME_SERVICES', 'AUTO', 'EDUCATION',
                        'LEGAL', 'OTHER'));

-- appointment.status  (AppointmentStatus)
ALTER TABLE appointment DROP CONSTRAINT IF EXISTS appointment_status_check;
ALTER TABLE appointment ADD CONSTRAINT appointment_status_check
    CHECK (status IN ('CONFIRMED', 'CANCELLED', 'COMPLETED'));

-- pending_employee_registration.status  (RegistrationStatus)
ALTER TABLE pending_employee_registration DROP CONSTRAINT IF EXISTS pending_employee_registration_status_check;
ALTER TABLE pending_employee_registration ADD CONSTRAINT pending_employee_registration_status_check
    CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'));

-- working_hours.day_of_week  (java.time.DayOfWeek)
ALTER TABLE working_hours DROP CONSTRAINT IF EXISTS working_hours_day_of_week_check;
ALTER TABLE working_hours ADD CONSTRAINT working_hours_day_of_week_check
    CHECK (day_of_week IN ('MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY', 'SATURDAY', 'SUNDAY'));

COMMIT;

-- Verify afterwards (every enum column should now list its full value set):
-- SELECT conrelid::regclass AS tbl, conname, pg_get_constraintdef(oid) AS def
-- FROM pg_constraint
-- WHERE contype = 'c' AND connamespace = 'public'::regnamespace
-- ORDER BY 1, 2;
