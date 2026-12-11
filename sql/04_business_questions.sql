-- Q1: Completed February 2025 sessions per tutor, including tutors with none.
SELECT
    t.tutor_id,
    t.full_name                               AS tutor,
    COUNT(s.session_id)                       AS completed_sessions
FROM tutor t
LEFT JOIN session s
       ON s.tutor_id = t.tutor_id
      AND s.status = 'COMPLETED'
      AND s.starts_at >= timestamptz '2025-02-01 00:00:00+00'
      AND s.starts_at <  timestamptz '2025-03-01 00:00:00+00'
GROUP BY t.tutor_id, t.full_name
ORDER BY completed_sessions DESC, t.full_name;

-- Q2: February 2025 revenue by subject, charged at the rate snapshot applied on the session date.
SELECT
    sub.subject_name,
    SUM(r.hourly_rate * EXTRACT(EPOCH FROM (s.ends_at - s.starts_at)) / 3600)
        AS revenue_ghs
FROM session s
JOIN subject sub            ON sub.subject_id = s.subject_id
JOIN session_participant sp ON sp.session_id = s.session_id
JOIN student_rate r         ON r.rate_id = sp.applied_rate_id
WHERE s.status = 'COMPLETED'
  AND s.starts_at >= timestamptz '2025-02-01 00:00:00+00'
  AND s.starts_at <  timestamptz '2025-03-01 00:00:00+00'
GROUP BY sub.subject_id, sub.subject_name
ORDER BY revenue_ghs DESC, sub.subject_name;

-- Q3: Students with two or more cancelled or no-show sessions in February 2025.
SELECT
    st.student_id,
    st.full_name                              AS student,
    COUNT(*)                                  AS missed_sessions
FROM session_participant sp
JOIN session s  ON s.session_id = sp.session_id
JOIN student st ON st.student_id = sp.student_id
WHERE s.status IN ('CANCELLED', 'NO_SHOW')
  AND s.starts_at >= timestamptz '2025-02-01 00:00:00+00'
  AND s.starts_at <  timestamptz '2025-03-01 00:00:00+00'
GROUP BY st.student_id, st.full_name
HAVING COUNT(*) >= 2
ORDER BY missed_sessions DESC, st.full_name;

-- Q4a: Full reschedule/change history for Abena Osei's Science session that finally took place on 2025-02-19.
-- Seed IDs: Abena Osei is student 4; the final Science session is session 36.
SELECT
    h.history_id,
    h.event_type,
    h.old_starts_at,
    h.new_starts_at,
    h.old_status,
    h.new_status,
    h.changed_by,
    h.changed_at,
    h.reason
FROM session_history h
JOIN session s              ON s.session_id = h.session_id
JOIN subject sub            ON sub.subject_id = s.subject_id
JOIN session_participant sp ON sp.session_id = s.session_id
JOIN student st             ON st.student_id = sp.student_id
WHERE st.student_id = 4
  AND s.session_id = 36
  AND sub.subject_name = 'Science'
  AND s.starts_at >= TIMESTAMPTZ '2025-02-19 00:00:00 Africa/Accra'
  AND s.starts_at <  TIMESTAMPTZ '2025-02-20 00:00:00 Africa/Accra'
  AND s.status = 'COMPLETED'
ORDER BY h.changed_at, h.history_id;

-- Q4b: Rate charged for Abena Osei's Science session that finally took place on 2025-02-19.
SELECT
    st.full_name      AS student,
    sub.subject_name  AS subject,
    s.starts_at,
    s.status,
    r.hourly_rate     AS charged_rate_ghs,
    r.effective_from,
    r.effective_to
FROM session s
JOIN subject sub            ON sub.subject_id = s.subject_id
JOIN session_participant sp ON sp.session_id = s.session_id
JOIN student st             ON st.student_id = sp.student_id
JOIN student_rate r         ON r.rate_id = sp.applied_rate_id
WHERE st.student_id = 4
  AND s.session_id = 36
  AND sub.subject_name = 'Science'
  AND s.starts_at >= TIMESTAMPTZ '2025-02-19 00:00:00 Africa/Accra'
  AND s.starts_at <  TIMESTAMPTZ '2025-02-20 00:00:00 Africa/Accra'
  AND s.status = 'COMPLETED';

-- Q5: Kojo Mensah's hourly rate on 2025-02-10 (effective-dated rate version in force).
-- Seed IDs follow each student's first appearance; Kojo Mensah is student 3.
SELECT
    st.full_name      AS student,
    r.hourly_rate     AS rate_ghs,
    r.effective_from,
    r.effective_to,
    r.changed_by
FROM student_rate r
JOIN student st ON st.student_id = r.student_id
WHERE st.student_id = 3
  AND r.effective_from <= DATE '2025-02-10'
  AND (r.effective_to IS NULL OR DATE '2025-02-10' < r.effective_to)
ORDER BY r.effective_from DESC, r.rate_id DESC
LIMIT 1;
