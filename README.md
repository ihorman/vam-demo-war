# vam-demo-war

A minimal Java web app for the **V/AM Agentic Assistant demo scenario**:

> WAR is built on a Maven node → deployed to Tomcat → connected to a database.

The whole point: the assistant does it in one guided flow — source detection,
middleware config, DB creation + wiring, deploy, verify.

## What it is

- Java 11, Servlet 4 (`javax.servlet`), packaged as a WAR with Maven.
- One page (`/`): app + database health and a small **notes** list persisted in the DB.
- One health endpoint (`/health`) for the assistant's mandatory verify-after-deploy step.
- Database wiring through environment variables — no rebuild when the DB is created later.

| Endpoint  | What it does                                            |
|-----------|---------------------------------------------------------|
| `/`       | Status page: app health, DB health, notes (add + list)  |
| `/health` | `{"status":"UP","database":"UP\|DOWN"}` — 200 / 503; on failure also `error` with the JDBC message for troubleshooting |

## Configuration (environment variables)

| Variable     | Default                                     | Meaning                  |
|--------------|---------------------------------------------|--------------------------|
| `DB_URL`     | `jdbc:mysql://localhost:3306/vamdemo`       | JDBC URL                 |
| `DB_USER`    | `vamdemo`                                   | Database user            |
| `DB_PASSWORD`| `vamdemo`                                   | Database password        |

The `notes` table is created automatically on first use (`CREATE TABLE IF NOT EXISTS`).

## Deploy with the Agentic Assistant (the demo)

Say to the assistant:

> Deploy https://github.com/ihorman/vam-demo-war — build the WAR on a Maven
> node, deploy it to Tomcat, create a MySQL database for it and wire it up.

Expected guided flow:

1. **Source** — GIT: `github.com/ihorman/vam-demo-war` (no credentials needed, public repo).
2. **Auto-detect** — Java / Maven (`pom.xml`), WAR packaging, context `/vam-demo`.
3. **Middleware** — Tomcat (Java 11+), Maven build node compiles the WAR.
4. **Database (DBaaS)** — create a MySQL (or MariaDB) database, set `DB_URL`,
   `DB_USER`, `DB_PASSWORD` as environment variables for the Tomcat node.
5. **Deploy & verify** — deploy `target/vam-demo.war`, then hit `/health` and
   expect `{"status":"UP","database":"UP"}`; open `/` and add a note.

## Build by hand (optional)

```bash
mvn clean package        # produces target/vam-demo.war
```

Deploy `target/vam-demo.war` to any Tomcat 9 (Java 11+), with a reachable
MySQL/MariaDB and the three environment variables above.

## Demo script for the presentation

1. Ask the assistant to deploy the repo (flow above) — watch it ask the missing
   questions (region, plan size, DB name) with defaults instead of inventing them.
2. Open `/` — the DB shows **UP**, add a note.
3. Break the demo on purpose: unset `DB_PASSWORD`, ask the assistant to
   troubleshoot — it reads the logs from the STDOUT/STDERR streams, maps the
   JDBC auth error, proposes the fix, confirms, redeploys, verifies on `/health`.
4. Ask "what does this environment cost?" — the assistant shows cost labels and
   right-sizing hints (cost optimization slide of the deck).
