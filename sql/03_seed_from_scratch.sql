-- ============================================================================
-- Bright Path Tutoring Centre — seed the normalised schema from scratch
-- Target: PostgreSQL 17
--
-- Run after 01_schema.sql and 02_create_test_schema_with_csv_seeded_in.sql:
--
--   docker exec -i labdb psql -U postgres -d bright_path_tutoring \ -v ON_ERROR_STOP=1 < sql/03_seed_from_scratch.sql
--
-- Re-runnable: the normalised tables are truncated first.
--
-- Transformations, as decided in MODEL.md:
--   * The 41 raw session rows become 39 logical sessions. Abena Osei's three
--     Science rows (12, 13 and 19 February) are one session; the two
--     RESCHEDULED rows become audit events, not sessions.
--   * A4: Adwoa Frimpong keeps 25 February 13:00; Kojo Mensah's 13:00 row is
--     moved to 14:00 and recorded as a single RESCHEDULED history event.
--   * Rates are effective-dated. The first version starts on the earliest
--     session date. The change log supplies Kojo 60 -> 70 and Abena 50 -> 60,
--     both from 2025-02-15. The CSV rate is the current rate, not history.
--   * Guardian emails are lower-cased, merging the TETTEH.G / tetteh.g pair.
--   * Progress notes become a JSONB array with one object per note (A10).
-- ============================================================================

\set ON_ERROR_STOP on

BEGIN;

TRUNCATE TABLE
    session_history,
    session_participant,
    session,
    student_rate,
    tutor_subject,
    subject,
    tutor,
    student_guardian,
    guardian,
    student
RESTART IDENTITY CASCADE;

-- ----------------------------------------------------------------------------
-- Students, guardians and their links
-- ----------------------------------------------------------------------------

-- IDs follow first appearance, so they are stable across reloads.
INSERT INTO student (full_name)
SELECT student_name
FROM (
    SELECT student_name, min(session_id::int) AS first_seen
    FROM scratch.sessions_raw
    GROUP BY student_name
) d
ORDER BY first_seen;

-- Grouping on lower(email) collapses the duplicate Tetteh contact.
INSERT INTO guardian (full_name, phone, email)
SELECT guardian_name, guardian_phone, guardian_email
FROM (
    SELECT guardian_name,
           guardian_phone,
           lower(guardian_email) AS guardian_email,
           min(session_id::int) AS first_seen
    FROM scratch.sessions_raw
    GROUP BY guardian_name, guardian_phone, lower(guardian_email)
) d
ORDER BY first_seen;

INSERT INTO student_guardian
    (student_id, guardian_id, relationship, is_primary, is_billing)
SELECT DISTINCT s.student_id, g.guardian_id, 'Parent', true, true
FROM scratch.sessions_raw r
JOIN student s ON s.full_name = r.student_name
JOIN guardian g
  ON g.full_name = r.guardian_name
 AND g.phone IS NOT DISTINCT FROM r.guardian_phone
 AND g.email IS NOT DISTINCT FROM lower(r.guardian_email);

-- ----------------------------------------------------------------------------
-- Tutors, subjects and capabilities
-- ----------------------------------------------------------------------------

-- Include tutors named only in the export so every session has an owner.
INSERT INTO tutor (full_name)
SELECT tutor
FROM (
    SELECT tutor FROM scratch.tutors_raw
    UNION
    SELECT tutor FROM scratch.sessions_raw
) d
ORDER BY tutor;

INSERT INTO subject (subject_name)
SELECT subject_name
FROM (
    SELECT btrim(split.subject_name) AS subject_name
    FROM scratch.tutors_raw,
         LATERAL regexp_split_to_table(subjects, '\s*;\s*')
             AS split(subject_name)
    UNION
    SELECT btrim(subject) AS subject_name
    FROM scratch.sessions_raw
) d
WHERE subject_name <> ''
ORDER BY subject_name;

INSERT INTO tutor_subject (tutor_id, subject_id)
SELECT DISTINCT t.tutor_id, sub.subject_id
FROM scratch.tutors_raw r
CROSS JOIN LATERAL regexp_split_to_table(r.subjects, '\s*;\s*')
    AS split(subject_name)
JOIN tutor t ON t.full_name = r.tutor
JOIN subject sub ON sub.subject_name = btrim(split.subject_name)
WHERE btrim(split.subject_name) <> '';

-- ----------------------------------------------------------------------------
-- Effective-dated rates
--
-- current_rate is only used for students with no change-log entry, because the
-- export always shows today's rate rather than the rate on the session date.
-- ----------------------------------------------------------------------------

WITH first_date AS (
    SELECT min(scheduled_for::timestamp)::date AS d
    FROM scratch.sessions_raw
),
base AS (
    SELECT student_name, max(hourly_rate_ghs::numeric) AS current_rate
    FROM scratch.sessions_raw
    GROUP BY student_name
),
changed AS (
    SELECT student_name,
           old_rate_ghs::numeric AS old_rate,
           new_rate_ghs::numeric AS new_rate,
           effective_from::date  AS change_date,
           changed_by
    FROM scratch.rate_changes_raw
),
rate_rows AS (
    -- No change logged: one version at the current rate.
    SELECT b.student_name,
           b.current_rate          AS hourly_rate,
           (SELECT d FROM first_date) AS effective_from,
           NULL::date              AS effective_to,
           'Legacy import'         AS changed_by
    FROM base b
    WHERE NOT EXISTS (
        SELECT 1 FROM changed c WHERE c.student_name = b.student_name
    )

    UNION ALL

    -- Change logged: the pre-change version, open until the change date.
    SELECT c.student_name,
           c.old_rate,
           (SELECT d FROM first_date),
           c.change_date,
           'Legacy import'
    FROM changed c

    UNION ALL

    -- The new version, open-ended.
    SELECT c.student_name,
           c.new_rate,
           c.change_date,
           NULL,
           c.changed_by
    FROM changed c
)
INSERT INTO student_rate
    (student_id, hourly_rate, effective_from, effective_to, changed_by)
SELECT s.student_id,
       r.hourly_rate,
       r.effective_from,
       r.effective_to,
       r.changed_by
FROM rate_rows r
JOIN student s ON s.full_name = r.student_name
ORDER BY s.student_id, r.effective_from;

-- ----------------------------------------------------------------------------
-- Logical sessions
--
-- RESCHEDULED rows are history, so the two Abena chain rows are excluded here.
-- Raw session 40 is the A4 double-booking: Kojo moves one hour later.
-- ----------------------------------------------------------------------------

CREATE TEMP TABLE session_map ON COMMIT DROP AS
SELECT r.session_id::int AS raw_session_id,
       row_number() OVER (ORDER BY r.session_id::int) AS session_id,
       r.student_name,
       r.tutor,
       btrim(r.subject) AS subject,
       r.scheduled_for::timestamp
           + CASE WHEN r.session_id::int = 40
                  THEN interval '1 hour'
                  ELSE interval '0'
             END AS starts_at,
       r.scheduled_for::timestamp
           + CASE WHEN r.session_id::int = 40
                  THEN interval '1 hour'
                  ELSE interval '0'
             END
           + make_interval(mins => r.duration_min::int) AS ends_at,
       r.duration_min::int AS duration_min,
       r.status,
       coalesce(btrim(r.progress_notes), '') AS progress_notes
FROM scratch.sessions_raw r
WHERE r.status <> 'RESCHEDULED';

INSERT INTO session
    (session_id, tutor_id, subject_id, starts_at, ends_at, status,
     created_by, progress_notes)
SELECT m.session_id,
       t.tutor_id,
       sub.subject_id,
       m.starts_at,
       m.ends_at,
       m.status::session_status,
       'Legacy import',
       CASE
           WHEN m.progress_notes = '' THEN '[]'::jsonb
           ELSE jsonb_build_array(
                    jsonb_build_object(
                        'student_id', s.student_id,
                        'author',     m.tutor,
                        'created_at', to_char(
                            m.ends_at,
                            'YYYY-MM-DD"T"HH24:MI:SS'),
                        'note',       m.progress_notes))
       END
FROM session_map m
JOIN tutor t     ON t.full_name = m.tutor
JOIN subject sub ON sub.subject_name = m.subject
JOIN student s   ON s.full_name = m.student_name
ORDER BY m.session_id;

-- ----------------------------------------------------------------------------
-- Participants, with the rate that was in force on the session date
-- ----------------------------------------------------------------------------

INSERT INTO session_participant
    (session_id, student_id, attendance, applied_rate_id)
SELECT m.session_id,
       s.student_id,
       CASE m.status
           WHEN 'COMPLETED' THEN 'ATTENDED'
           WHEN 'NO_SHOW'   THEN 'NO_SHOW'
           WHEN 'CANCELLED' THEN 'CANCELLED'
       END::attendance_status,
       rate.rate_id
FROM session_map m
JOIN student s ON s.full_name = m.student_name
JOIN LATERAL (
    SELECT r.rate_id
    FROM student_rate r
    WHERE r.student_id = s.student_id
      AND m.starts_at::date >= r.effective_from
      AND (r.effective_to IS NULL OR m.starts_at::date < r.effective_to)
) rate ON true
ORDER BY m.session_id;

-- ----------------------------------------------------------------------------
-- Audit trail
--
-- 37 sessions get a CREATED row; Abena's chain contributes three rows (one
-- CREATED plus two reschedules); Kojo contributes one RESCHEDULED row. 41 total.
-- ----------------------------------------------------------------------------

INSERT INTO session_history
    (session_id, event_type, new_starts_at, new_ends_at, new_status,
     new_tutor_id, changed_by, reason)
SELECT m.session_id,
       'CREATED',
       m.starts_at,
       m.ends_at,
       m.status::session_status,
       t.tutor_id,
       'Legacy import',
       'Imported legacy record'
FROM session_map m
JOIN tutor t ON t.full_name = m.tutor
WHERE m.raw_session_id NOT IN (38, 40)   -- 38 = Abena chain, 40 = A4 move
ORDER BY m.session_id;

-- Abena Osei's Science session: rows 36 -> 37 -> 38 are one logical session.
WITH chain AS (
    SELECT r.session_id::int AS raw_id,
           r.scheduled_for::timestamp AS starts_at,
           r.scheduled_for::timestamp
               + make_interval(mins => r.duration_min::int) AS ends_at,
           CASE r.status
               WHEN 'RESCHEDULED' THEN 'SCHEDULED'
               ELSE r.status
           END AS status,
           r.tutor,
           lag(r.scheduled_for::timestamp) OVER w AS prev_starts_at,
           lag(r.scheduled_for::timestamp
               + make_interval(mins => r.duration_min::int)) OVER w AS prev_ends_at,
           lag(CASE r.status
                   WHEN 'RESCHEDULED' THEN 'SCHEDULED'
                   ELSE r.status
               END) OVER w AS prev_status
    FROM scratch.sessions_raw r
    WHERE r.session_id::int BETWEEN 36 AND 38
    WINDOW w AS (ORDER BY r.session_id::int)
)
INSERT INTO session_history
    (session_id, event_type, old_starts_at, new_starts_at, old_ends_at, new_ends_at,
     old_status, new_status, old_tutor_id, new_tutor_id, changed_by, reason)
SELECT m.session_id,
       (CASE WHEN c.raw_id = 36 THEN 'CREATED' ELSE 'RESCHEDULED' END)
           ::session_event_type,
       c.prev_starts_at,
       c.starts_at,
       c.prev_ends_at,
       c.ends_at,
       (CASE WHEN c.raw_id = 36 THEN NULL ELSE c.prev_status END)
           ::session_status,
       c.status::session_status,
       CASE WHEN c.raw_id = 36 THEN NULL ELSE t.tutor_id END,
       t.tutor_id,
       'Legacy import',
       CASE c.raw_id
           WHEN 36 THEN 'Original legacy booking'
           WHEN 38 THEN 'Legacy reschedule (final)'
           ELSE 'Legacy reschedule'
       END
FROM chain c
JOIN tutor t ON t.full_name = c.tutor
JOIN session_map m ON m.raw_session_id = 38
ORDER BY c.raw_id;

-- Kojo's A4 move: the stored session is at 14:00, so the old interval is 13:00.
INSERT INTO session_history
    (session_id, event_type, old_starts_at, new_starts_at, old_ends_at, new_ends_at,
     old_status, new_status, old_tutor_id, new_tutor_id, changed_by, reason)
SELECT m.session_id,
       'RESCHEDULED',
       m.starts_at - interval '1 hour',
       m.starts_at,
       m.ends_at - interval '1 hour',
       m.ends_at,
       m.status::session_status,
       m.status::session_status,
       t.tutor_id,
       t.tutor_id,
       'Legacy import',
       'A4: moved from 13:00 to 14:00 to resolve the double-booking with Adwoa Frimpong'
FROM session_map m
JOIN tutor t ON t.full_name = m.tutor
WHERE m.raw_session_id = 40;

-- The explicit session IDs above bypassed the identity sequence; move it on.
SELECT setval(
    pg_get_serial_sequence('session', 'session_id'),
    (SELECT max(session_id) FROM session)
);

COMMIT;

-- ----------------------------------------------------------------------------
-- Sanity check: expected 7, 7, 7, 4, 4, 8, 9, 39, 39, 41
-- ----------------------------------------------------------------------------

SELECT 'student'             AS table_name, count(*) AS row_count FROM student
UNION ALL SELECT 'guardian',            count(*) FROM guardian
UNION ALL SELECT 'student_guardian',    count(*) FROM student_guardian
UNION ALL SELECT 'tutor',               count(*) FROM tutor
UNION ALL SELECT 'subject',             count(*) FROM subject
UNION ALL SELECT 'tutor_subject',       count(*) FROM tutor_subject
UNION ALL SELECT 'student_rate',        count(*) FROM student_rate
UNION ALL SELECT 'session',             count(*) FROM session
UNION ALL SELECT 'session_participant', count(*) FROM session_participant
UNION ALL SELECT 'session_history',     count(*) FROM session_history
ORDER BY table_name;
