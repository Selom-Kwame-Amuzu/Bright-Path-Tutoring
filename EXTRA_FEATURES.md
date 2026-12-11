# Additional Features

## Soft deletion for students and tutors

The DAO `delete` operations mark records inactive instead of physically removing
them. `findById` and `findAll` return active records only, and updates apply only
to active records. A repeated delete returns `false`. This preserves student
rates, session participation, and tutor/session history while keeping inactive
records out of the normal application-facing lists. Reactivation and
administrative queries for inactive rows are not exposed by the current DAO.

## Separate primary and billing contacts

`student_guardian` records primary and billing roles separately. The partial
unique indexes allow at most one guardian per student in each role, so invoices
can be directed to the payer even when another guardian is the main contact.
This models the roles without duplicating guardian details.

## Database-level data-quality checks

The schema rejects blank names, negative hourly rates, invalid rate periods,
invalid session time ranges, and non-lowercase email addresses. Enforcing these
rules in PostgreSQL protects data entered through imports or other clients, not
just the Java application.
