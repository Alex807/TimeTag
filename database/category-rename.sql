-- One-off data migration for the ServiceCategory enum rename (client-search feature).
--
-- ServiceCategory is stored as EnumType.STRING and the schema is managed by Hibernate
-- ddl-auto:update (no Flyway/Liquibase), so renamed enum values are NOT migrated automatically.
-- Existing `service` rows that hold the old names must be updated, or Hibernate will fail to
-- read them. Run this once against the PostgreSQL `timetag` database after deploying the change.
--
-- Renamed values: MEDICAL_CONSULT -> MEDICAL, FITNESS_SESSION -> FITNESS, LEGAL_CONSULT -> LEGAL.
-- (HAIR, NAILS, MASSAGE, DENTAL, OTHER are unchanged. The remaining new values — BEAUTY, BARBER,
-- SKINCARE, WELLNESS, PET, HOME_SERVICES, AUTO, EDUCATION — are additive and need no migration.)

UPDATE service SET category = 'MEDICAL' WHERE category = 'MEDICAL_CONSULT';
UPDATE service SET category = 'FITNESS' WHERE category = 'FITNESS_SESSION';
UPDATE service SET category = 'LEGAL'   WHERE category = 'LEGAL_CONSULT';

-- H2 integration tests use create-drop, so no migration is needed there.
