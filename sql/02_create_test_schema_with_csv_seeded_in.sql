-- Load the raw Bright Path CSVs verbatim into the scratch schema.
--
-- The PostgreSQL server reads these files, so they must be inside the
-- container (COPY is not resolved relative to this script):
--   docker exec labdb mkdir -p /tmp/brightpath
--   docker cp data/sessions.csv     labdb:/tmp/brightpath/sessions.csv
--   docker cp data/tutors.csv       labdb:/tmp/brightpath/tutors.csv
--   docker cp data/rate_changes.csv labdb:/tmp/brightpath/rate_changes.csv
--
-- Run:
--   docker exec -i labdb psql -U Postgres -d bright_path_tutoring \  -v ON_ERROR_STOP=1 < sql/02_create_test_schema_with_csv_seeded_in.sql

\set ON_ERROR_STOP on

BEGIN;

DROP SCHEMA IF EXISTS scratch CASCADE;
CREATE SCHEMA scratch;

CREATE TABLE scratch.sessions_raw (
        session_id       text,
        student_name     text,
        guardian_name    text,
        guardian_phone   text,
        guardian_email   text,
        tutor            text,
        subject          text,
        scheduled_for    text,
        duration_min     text,
        status           text,
        rescheduled_from text,
        hourly_rate_ghs  text,
        progress_notes   text
);

CREATE TABLE scratch.tutors_raw (
        tutor    text,
        subjects text
);

CREATE TABLE scratch.rate_changes_raw (
        student_name   text,
        old_rate_ghs   text,
        new_rate_ghs   text,
        effective_from text,
        changed_by     text
);

COPY scratch.sessions_raw
    FROM '/tmp/brightpath/sessions.csv'
    WITH (FORMAT csv, HEADER true);

COPY scratch.tutors_raw
    FROM '/tmp/brightpath/tutors.csv'
    WITH (FORMAT csv, HEADER true);

COPY scratch.rate_changes_raw
    FROM '/tmp/brightpath/rate_changes.csv'
    WITH (FORMAT csv, HEADER true);

COMMIT;

SELECT 'sessions_raw' AS table_name, count(*) AS row_count FROM scratch.sessions_raw
UNION ALL
SELECT 'tutors_raw', count(*) FROM scratch.tutors_raw
UNION ALL
SELECT 'rate_changes_raw', count(*) FROM scratch.rate_changes_raw
ORDER BY table_name;
