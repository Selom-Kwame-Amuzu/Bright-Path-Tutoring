# Bright Path Tutoring Centre — Data Model

**Status:** modelling check-in, completed and committed before the physical schema.

**Business date:** 2025-02-28, as specified in `BUSINESS_QUESTIONS.md`.

The styled source diagrams are [`conceptual_design.mmd`](./conceptual_design.mmd) and
[`logical_design.mmd`](./logical_design.mmd). The Mermaid copies below render in any
Markdown viewer.

---

## 1. Conceptual ERD

```mermaid
erDiagram
    direction LR

    STUDENT             }|--|{ GUARDIAN            : "is cared for by"
    TUTOR               }o--o{ SUBJECT             : "is qualified in"
    TUTOR               ||--o{ SESSION             : "delivers"
    SUBJECT             ||--o{ SESSION             : "is the topic of"
    SESSION             ||--|{ SESSION_PARTICIPANT : "includes"
    STUDENT             ||--o{ SESSION_PARTICIPANT : "participates in"
    STUDENT             ||--|{ STUDENT_RATE        : "is charged at"
    STUDENT_RATE        |o--o{ SESSION_PARTICIPANT : "is billed at (snapshot)"
    SESSION             ||--|{ SESSION_HISTORY     : "has changes"
```

Key reading:

- **`SESSION` is one teaching event** (tutor, subject, one time slot).
  **`SESSION_PARTICIPANT` is a student in that event.** One participant today and
  several later use the same model; no rebuild is needed for group sessions.
- **`SESSION_HISTORY` is the append-only audit trail** for schedule, status, and
  tutor changes. **`STUDENT_RATE` keeps one row per rate version**, and
  `SESSION_PARTICIPANT.applied_rate_id` snapshots the rate actually billed.
- **Free-form progress notes are embedded in `SESSION` as JSONB** (A10), so there
  is no separate note entity.
- The styled conceptual diagram uses the business names `PARTICIPATION` and
  `RATE_HISTORY`; they map to `SESSION_PARTICIPANT` and `STUDENT_RATE`.

---

## 2. Ambiguity log

| ID | What the brief left unclear | Decision | Why |
|---|---|---|---|
| A1 | Does a student have one guardian or several? Is the payer the same as the primary contact? Can siblings be billed together? | Model guardianship as many-to-many through `student_guardian`, with `is_primary` and `is_billing`. Charges attach to the student's participation; family invoice grouping is not included initially. | The export shows one guardian per student but does not prove a one-to-one rule. Siblings and multiple carers are realistic. Separating contact from payer avoids a restrictive model and leaves family invoicing as a later addition. |
| A2 | Are cancelled sessions, late cancellations, or no-shows charged? | Revenue counts completed sessions only. Session outcome is stored once on `SESSION.status` (the single source of truth) so cancelled/no-show/completed are distinct without duplicating state. | The required revenue question is defined over completed sessions. Charging missed lessons would invent a business rule. |
| A3 | Does double-booking mean identical start times or overlapping intervals? Do cancelled, completed, or no-show bookings reserve a slot? | Any overlap conflicts. A cancelled booking releases the slot. Completed and no-show bookings keep their historical interval but do not reserve future time. | 13:00–14:00 and 13:30–14:30 overlap even though their start times differ. A cancellation should allow rebooking, while a no-show still records that the tutor's time was used. |
| A4 | Two completed Adjei bookings exist at 2025-02-25 13:00 (Adwoa and Kojo). Which record is correct? | Keep Adwoa at 13:00 and record Kojo moved to 14:00 as an audited `RESCHEDULED` event by `Legacy import`, flagged for manager confirmation. Both source facts are preserved. | The database must reject overlapping active bookings, but the export does not prove which record is wrong. Dropping or cancelling one loses a delivered session; an audited move preserves the February totals and the history. |
| A5 | Is `tutors.csv` an authoritative teaching-permission list or advisory capability information? | The subject on the session is authoritative for that historical event. `tutor_subject` is advisory; mismatches are reported, not rejected. | The list may be incomplete or outdated. Rejecting delivered sessions would falsify recorded history. |
| A6 | For group sessions, is there one flat fee or a per-student charge? | Use the existing per-student hourly rate, with one `SESSION_PARTICIPANT` row per student. A flat group fee is a later billing feature. | Existing billing is student-based and hourly. Per-participant pricing supports different rates in the same group. |
| A7 | Can one student reschedule independently of a group? | A reschedule moves the whole logical session. Individual changes are handled by removing/adding a participant; the session outcome remains the single session-level status. | A session is one teaching event with one tutor, subject, and time. Independent student scheduling adds complexity the brief does not require. |
| A8 | Must the audit identify a person, a role, or a system process? | Every audit event requires an actor value (name, role, or system process). A formal staff-user table can replace it later. | The trail must show who changed what without building authentication and staff management in this iteration. |
| A9 | Does a new rate apply to already-scheduled or already-billed sessions? Can an issued bill be recalculated? | Rates are effective-dated in `student_rate`. `SESSION_PARTICIPANT.applied_rate_id` snapshots the billed rate. A new rate does not rewrite an existing bill; an unbilled session uses the rate in force on its date. | The rate history plus the snapshot explains any past bill. The date rule is deterministic and auditable. |
| A10 | Do free-form progress notes belong in the relational database, and do they need structure? | Store them as a JSONB array in `SESSION.progress_notes`. Each entry has `student_id`, `author`, `created_at`, and `note`. There is no separate note table. | Notes are variable and belong to the session. JSONB avoids a rigid schema while keeping them with the event, and `student_id` preserves per-student meaning in a group session. If strong per-note integrity or versioning is later needed, they can move to a table or document store. |
| A11 | Do cancellations and no-shows have different billing or attendance consequences? Are reasons and actors known? | Store them as distinct outcomes. Capture actor, reason, and timestamp for future changes; do not infer missing historical reasons. | A cancellation is a withdrawn booking, while a no-show is a missed lesson. Both can affect billing and attendance, and invented history would make the audit trail unreliable. |
| A12 | Can one group session cover different subjects for different students? | One subject per session. A multi-subject group is represented as separate sessions. | A session is one teaching event with one tutor and subject. This keeps scheduling, reporting, and revenue attribution coherent. |

---

## 3. Data defects found in the export

These are source-data problems, kept separate from the business ambiguities above.

| Defect | Treatment |
|---|---|
| Mr Adjei has two completed bookings at 2025-02-25 13:00 (original rows 39 and 40). | Resolve as A4: keep both facts, record the audited move to 14:00, and flag it for confirmation. |
| `hourly_rate_ghs` shows the current rate, not the rate on the session date. | Replace the mutable rate with effective-dated `student_rate` rows and snapshot the applied rate on the participation (A9). |
| Student and guardian details repeat on every session row. | Normalize into `student`, `guardian`, and `student_guardian`. |
| Guardian email appears as both `tetteh.g@...` and `TETTEH.G@...`. | Normalize email casing during import and check for duplicate contacts before merging. |
| Tutors deliver subjects that are absent from `tutors.csv`. | Keep the recorded session subject; report the capability mismatch as an advisory exception (A5). |
| The same progress-note text repeats across different students. | Treat the notes as source text; do not deduplicate without evidence that the repetition is an import error. |
| One lesson appears as three rows (Abena's Science sessions on 12, 13, and 19 February), and reschedules have no actor or timestamp. | Consolidate into one logical session with separate history events. Use `Legacy import` only for the import event, and capture real actors for future changes. |

---

## 4. Logical ERD

```mermaid
erDiagram
    direction LR

    STUDENT {
        int student_id PK
        text full_name
        bool is_active
        timestamptz created_at
    }
    GUARDIAN {
        int guardian_id PK
        text full_name
        text phone
        text email
        timestamptz created_at
    }
    STUDENT_GUARDIAN {
        int student_id PK, FK
        int guardian_id PK, FK
        text relationship
        bool is_primary
        bool is_billing
    }
    TUTOR {
        int tutor_id PK
        text full_name
        text email UK
        bool is_active
    }
    SUBJECT {
        int subject_id PK
        text subject_name UK
    }
    TUTOR_SUBJECT {
        int tutor_id PK, FK
        int subject_id PK, FK
    }
    STUDENT_RATE {
        int rate_id PK
        int student_id FK
        numeric hourly_rate
        date effective_from
        date effective_to
        text changed_by
        timestamptz recorded_at
    }
    SESSION {
        int session_id PK
        int tutor_id FK
        int subject_id FK
        timestamptz starts_at
        timestamptz ends_at
        text status
        text created_by
        timestamptz created_at
        jsonb progress_notes
    }
    SESSION_PARTICIPANT {
        int session_id PK, FK
        int student_id PK, FK
        int applied_rate_id FK
        timestamptz recorded_at
    }
    SESSION_HISTORY {
        bigint history_id PK
        int session_id FK
        text event_type
        timestamptz old_starts_at
        timestamptz new_starts_at
        timestamptz old_ends_at
        timestamptz new_ends_at
        text old_status
        text new_status
        int old_tutor_id
        int new_tutor_id
        text changed_by
        timestamptz changed_at
        text reason
    }

    STUDENT             ||--|{ STUDENT_GUARDIAN    : "has"
    GUARDIAN            ||--|{ STUDENT_GUARDIAN    : "cares for"
    TUTOR               ||--o{ TUTOR_SUBJECT       : "is qualified in"
    SUBJECT             ||--o{ TUTOR_SUBJECT       : "is taught by"
    TUTOR               ||--o{ SESSION             : "delivers"
    SUBJECT             ||--o{ SESSION             : "is the topic of"
    STUDENT             ||--|{ STUDENT_RATE        : "is charged at"
    SESSION             ||--|{ SESSION_PARTICIPANT : "includes"
    STUDENT             ||--o{ SESSION_PARTICIPANT : "participates in"
    STUDENT_RATE        |o--o{ SESSION_PARTICIPANT : "is applied to"
    SESSION             ||--|{ SESSION_HISTORY     : "has changes"
```

`SESSION.progress_notes` is JSONB rather than a child table: the note body is
free-form, while `student_id` inside each entry still says which participant the
note is about (A10).
