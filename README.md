# Bright Path Tutoring Centre: Data and Business Questions

Starter materials for the **Database Fundamentals** applied lab. Read the lab brief
alongside these files; it explains the business and how your work is assessed.
There is no starter code: you design and build the database from the brief.

## What you are given

- `data/sessions.csv`, `data/rate_changes.csv`, `data/tutors.csv`: today's records.
- `BUSINESS_QUESTIONS.md`: the questions your database and SQL must answer, and the
  rule it must enforce. Your schema and queries are checked against it.

The files are exports from how the business keeps its records today. They are messy
on purpose. Read them before you design anything: they show what goes wrong when the
data lives this way.

## Setting up PostgreSQL

The lab uses **PostgreSQL**. The quickest setup is Docker:

```bash
docker run --name labdb -e POSTGRES_PASSWORD=lab -p 5432:5432 -d postgres:17
```

Then connect with any client (psql, IntelliJ's database tool, DBeaver) to
`localhost:5432`, user `postgres`, password `lab`. Load the CSV files with your
client's import tool or with `\copy` in psql.

## Java data-access layer

The JDBC code lives in `java/`. `com.brightpath.db.DatabaseDataSource` reads
`DB_URL`, `DB_USER`, and `DB_PASSWORD` from the process environment when it
creates the PostgreSQL data source. A `.env` file is not loaded automatically;
configure these variables in the environment used to launch the app.

`StudentDao` and `TutorDao` are the data-access interfaces; `JdbcStudentDao` and
`JdbcTutorDao` are their JDBC implementations. The demo exercises full CRUD for
both entities and soft-deletes the temporary rows it creates. Deleted rows are
retained for historical references and omitted from normal DAO reads. Additional
features are described in [`EXTRA_FEATURES.md`](./EXTRA_FEATURES.md).

Build with JDK 17 and Apache Maven 3.9.9.

```bash
cd java
mvn -q test
mvn -q -Dexec.mainClass=com.brightpath.App compile exec:java
```

## What you hand in

See the lab brief for the full list. In short:

1. **MODEL.md**, committed before you write any schema: your draft ERD and your
   ambiguity log. Your reviewer reads it, and when it was committed, in the live review.
2. Your schema (DDL) and seed-data scripts. Your constraints must make a double-booked tutor impossible.
3. Your SQL answers to every question in `BUSINESS_QUESTIONS.md`, each with a one-line note.
4. A Java data-access layer over JDBC for two of your entities, with full create, read,
   update and delete and a small runnable demo. Every query must use parameters: never
   build SQL by pasting values into a string.
5. Your design rationale and one improvement beyond the brief.
