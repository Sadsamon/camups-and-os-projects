# Adaptation workbook: turn Campus Starter into your own project

A course project is not completed by changing the title in `index.html`. Keep the following change chain together:

```
User scenario → entity names/fields → JPA table + relationships → DTO input/output
             → validation → service business rule → repository JPQL
             → REST paths → JSP view → sample data → tests → README
```

## First: choose the smallest real scenario

A manageable beginner project has four parts: one principal record, one catalog record, one association, and one announcement/event. It needs one working search, one create action, one update/delete action, one association transaction, and a few visible role and error tests.

| Starter role | Library example | Activity booking example | Equipment checkout example |
|---|---|---|---|
| Student | Reader | Participant | Borrower |
| Course | Book | Activity | Device |
| Registration | Loan | Booking | Checkout |
| Announcement | Notice | Event notice | Maintenance notice |

Do NOT assume an association always means many-to-many. A Loan may need issue/due dates and return status. A Checkout may need quantity and asset condition. Model the real rule before copying annotations.

## Make changes in 10 controlled passes

**Pass 1 — one-sentence requirement.** Example: “A reader borrows one book copy; an administrator records the loan.” Decide who can read and who can change records.

**Pass 2 — entity fields.** Replace `Student` data with `Reader` only after deciding fields. Keep generated primary keys unless the problem requires another stable identity.

**Pass 3 — relationships and constraints.** Replace `Registration.student`/`.course` with a `Loan.reader`/`.book`. Set `@JoinColumn` ownership. Define unique constraints only when the real business allows them; a reader may be allowed to borrow the same book again at a later time.

**Pass 4 — persistence settings.** In `persistence.xml`, change all `<class>` entries and the JNDI datasource only when intended. This project uses schema action `create` (missing tables are created, existing data is kept); do not point it at a production database.

**Pass 5 — DTOs.** Create `ReaderInput` and `ReaderDto`. Avoid automatically exposing password, internal state, or every lazy relationship.

**Pass 6 — validation.** Replace `InputRules.email`, `courseCode`, `semester` where the new domain demands. Name constraints in plain English; distinguish invalid text from a missing record.

**Pass 7 — repository JPQL.** Change `FROM Student s` to the new entity name AND change property names. JPQL operates on Java entity names/properties, not raw SQL table names.

**Pass 8 — service.** Add or alter transaction boundaries, uniqueness rules, and expected domain conflicts. Do not put business decisions in the JSP or JSON-B mapper.

**Pass 9 — resource and URL.** Move `GET /students` to `GET /readers`, `POST /admin/students` to `POST /admin/readers`, and update tests/docs. Make every protected write remain protected in `web.xml`.

**Pass 10 — tests and evidence.** Repeat pure-Java tests, Maven tests, the deployment log check, and at least one success, one invalid input, one missing record and one forbidden-role request. Record actual vs expected separately.

## File-by-file checklist

| File/group | When must it change? | Why? |
|---|---|---|
| `model/*.java` | New domain/table fields/relationships | JPA model |
| `dto/*Input.java` and `*Dto.java` | New request/response fields | Public API shape |
| `rules/InputRules.java` | New values/allowed ranges | Client input checks |
| `repository/*Repository.java` | New entity or query fields | JPQL / persistence |
| `service/*Service.java` | New business use case | Rules and transaction |
| `rest/*Resource.java` | New URI, method or DTO | HTTP contract |
| `web/StudentPageServlet.java` and JSP | New page | Servlet rendering |
| `WEB-INF/web.xml` | EVERY new protected path | Access policy |
| `persistence.xml` | New entity list / datasource | JPA bootstrap |
| `startup/SeedService.java` | Sample data created on first start | Predictable exercise |
| `InputRulesTest.java` | New constraints | Prevent regressions |
| `README.md` | Every API/command changed | Reproducible project |

## Common adaptation mistakes

1. Change a table name but leave old JPQL entity/field names.
2. Change REST URI but forget the security constraint; an admin write becomes exposed.
3. Make a new DTO but still return the JPA entity from another endpoint.
4. Invent fixed numeric IDs despite `@GeneratedValue`.
5. Copy sample status codes as measured results without running tests.
6. Change association cardinality without asking whether the new scenario really uses it.
7. Let JPA create tables while connected to a database that holds real data.
8. Expose the application on a public network without TLS.

## Minimum graduation-project demonstration (real evidence required)

- Explain one requirement with a diagram and a specific use case.
- Draw entities with 1:N and an association carrying its own fields.
- Demonstrate controlled read, create, update, delete for the main resource.
- Demonstrate one multi-entity transaction and a rejected duplicate.
- Demonstrate one permitted operation and one denied operation using separate roles.
- Show expected/observed HTTP method, URL, request body, response code, Location when relevant.
- Demonstrate search plus pagination with deterministic ORDER BY.
- Run tests and show error logs for at least one fixed bug.
- Provide exact build/deployment steps and limitations.

Scope up carefully. Build correctness before adding visual polish or optional infrastructure.
