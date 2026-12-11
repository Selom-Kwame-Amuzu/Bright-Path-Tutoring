# Design Rationale

The schema separates students, guardians, tutors, subjects, sessions, rates, and
session history so each fact has one authoritative place. `student_guardian` and
`tutor_subject` resolve many-to-many relationships without repeating contact or
subject details. Effective-dated `student_rate` rows preserve rate changes
instead of overwriting history; each `session_participant` records the rate
applied to that student's session. Session status is stored once on `session`,
while `session_history` records later changes. Foreign keys and checks protect
relationships and valid values, and an exclusion constraint prevents overlapping
bookings for a tutor.

The model also accommodates the expected move to group sessions without a
schema rebuild. A `session` represents the shared teaching event and
`session_participant` links one or more students to it. Today’s one-student
sessions use the same structure as future multi-student sessions; session
details do not need to be duplicated for each student.

Progress notes are stored in the relational database as JSONB on `session`.
Their content is free-form, but keeping them beside the session makes them
transactionally consistent and avoids operating a second store for small,
session-related records. JSONB allows note fields to evolve without a schema
change. The trade-off is weaker per-note relational integrity and less convenient
querying than a note table. If notes need strong student foreign keys,
independent history, or extensive reporting, a relational child table is a
better next step. A separate document store is justified only if notes become
large, independently managed documents or need document-specific scaling; those
needs are not present in the current brief.
