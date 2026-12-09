Nikovits oldalan tervek1, tervek2, tervek3, ezeket érdemes átnézni

The key to reverse-engineering these Oracle execution plans is to work backwards from the execution plan to the SQL query.

You do not need to guess the entire SQL at once. Each operation tells you something about the query structure:

- `TABLE ACCESS FULL` → Oracle scans the entire table.
- `INDEX UNIQUE SCAN` → usually a lookup using a primary key or unique index.
- `INDEX RANGE SCAN` → a condition selects a range of index entries.
- `NESTED LOOPS` → typically a join where one table drives lookups into another.
- `HASH JOIN` → typically an equality join between two row sources.
- `HASH JOIN SEMI` → usually an `EXISTS` subquery.
- `HASH JOIN ANTI` → usually a `NOT EXISTS` subquery.
- `HASH JOIN ANTI NA` → commonly a `NOT IN` subquery, with null-aware semantics.
- `SORT AGGREGATE` → an aggregate without `GROUP BY`, such as `COUNT(*)`, `MIN()` or `MAX()`.
- `HASH GROUP BY` → a `GROUP BY` implemented with hashing.
- `FILTER` → often a correlated subquery or a condition evaluated separately.

Let's go through your ten plans.

## 1. Reverse-engineering each of your ten plans

Below are SQL templates that illustrate the likely query structure. Since you haven't supplied the table definitions, some column names are necessarily assumptions. Replace the placeholders with the actual columns in your schema.

### Plan 1 — Full table scan + aggregate

text

```text
SORT AGGREGATE
  TABLE ACCESS FULL CIKK
```

Likely SQL:

sql

```sql
SELECT COUNT(*)
FROM nikovits.cikk;
```

Why?

- `COUNT(*)` requires an aggregate.
- No filtering condition means Oracle can scan the whole table.
- No index is necessary.

### Plan 2 — Unique index scan

text

```text
SORT AGGREGATE
  TABLE ACCESS BY INDEX ROWID CIKK
    INDEX UNIQUE SCAN C_CKOD
```

Likely SQL:

sql

```sql
SELECT COUNT(*)
FROM nikovits.cikk
WHERE ckod = 123;
```

Why?

- `C_CKOD` is a unique index.
- An equality condition on its unique key produces `INDEX UNIQUE SCAN`.
- Oracle fetches the matching row using its ROWID.
- `COUNT(*)` produces `SORT AGGREGATE`.

The important difference between plans 1 and 2 is the `WHERE` condition on the unique indexed column.

### Plan 3 — Hash join + aggregate

text

```text
SORT AGGREGATE
  HASH JOIN
    TABLE ACCESS FULL PROJEKT
    TABLE ACCESS FULL SZALLIT
```

Likely SQL:

sql

```sql
SELECT COUNT(*)
FROM nikovits.projekt p
JOIN nikovits.szallit s
  ON p.<join_column> = s.<join_column>;
```

Why?

- Two tables are joined.
- Oracle chooses a hash join.
- Both tables are scanned fully.
- `COUNT(*)` aggregates the resulting rows.

### Plan 4 — Hash join + GROUP BY

text

```text
HASH GROUP BY
  HASH JOIN
    TABLE ACCESS FULL PROJEKT
    TABLE ACCESS FULL SZALLIT
```

Likely SQL:

sql

```sql
SELECT p.<group_column>, COUNT(*)
FROM nikovits.projekt p
JOIN nikovits.szallit s
  ON p.<join_column> = s.<join_column>
GROUP BY p.<group_column>;
```

Why?

- The join is still a hash join.
- Instead of a simple aggregate, Oracle groups the result.
- `HASH GROUP BY` indicates that Oracle uses hashing to implement the grouping.

### Plan 5 — Merge join + index range scan

text

```text
SORT AGGREGATE
  MERGE JOIN
    SORT JOIN
      TABLE ACCESS BY INDEX ROWID BATCHED CIKK
        INDEX RANGE SCAN C_SZIN
    SORT JOIN
      TABLE ACCESS FULL SZALLIT
```

Likely SQL:

sql

```sql
SELECT COUNT(*)
FROM nikovits.cikk c
JOIN nikovits.szallit s
  ON c.<join_column> = s.<join_column>
WHERE c.szin = '<some_color>';
```

Why?

- `C_SZIN` is an index on the color column.
- A color equality condition can produce an index range scan.
- Oracle retrieves matching CIKK rows using ROWIDs.
- A merge join requires sorted inputs, hence `SORT JOIN`.
- Oracle aggregates the result using `COUNT(*)`.

The `BATCHED` option indicates batched table access by ROWID.

### Plan 6 — Nested loops inside a hash join

text

```text
SORT AGGREGATE
  HASH JOIN
    NESTED LOOPS
      TABLE ACCESS BY INDEX ROWID SZALLITO
        INDEX UNIQUE SCAN SZO_SZKOD
      TABLE ACCESS FULL PROJEKT
    TABLE ACCESS FULL SZALLIT
```

Likely SQL:

sql

```sql
SELECT COUNT(*)
FROM nikovits.szallito sz
JOIN nikovits.projekt p
  ON sz.<join_column> = p.<join_column>
JOIN nikovits.szallit s
  ON p.<join_column> = s.<join_column>;
```

Why?

- Three tables participate.
- Oracle uses nested loops for the first two row sources.
- `SZO_SZKOD` provides a unique lookup into `SZALLITO`.
- The resulting rows are then hash-joined with `SZALLIT`.
- Finally, `COUNT(*)` aggregates everything.

### Plan 7 — FILTER + GROUP BY + anti-free nested loops

text

```text
FILTER
  HASH GROUP BY
    HASH JOIN
      NESTED LOOPS
        TABLE ACCESS BY INDEX ROWID SZALLITO
          INDEX UNIQUE SCAN SZO_SZKOD
        TABLE ACCESS FULL PROJEKT
      TABLE ACCESS FULL SZALLIT
```

This is similar to plan 6, but the important addition is `FILTER`.

One possible query structure is:

sql

```sql
SELECT p.<group_column>, COUNT(*)
FROM nikovits.szallito sz
JOIN nikovits.projekt p
  ON sz.<join_column> = p.<join_column>
JOIN nikovits.szallit s
  ON p.<join_column> = s.<join_column>
WHERE EXISTS (
    SELECT 1
    FROM nikovits.<another_table> x
    WHERE x.<correlation_column> = p.<correlation_column>
)
GROUP BY p.<group_column>;
```

This is only a structural example. A `FILTER` operation alone does not prove that the query uses `EXISTS`; it can also arise from other subquery or predicate transformations.

### Plan 8 — Null-aware anti join

text

```text
SORT AGGREGATE
  HASH JOIN ANTI NA
    TABLE ACCESS FULL SZALLIT
    TABLE ACCESS FULL CIKK
```

Likely SQL:

sql

```sql
SELECT COUNT(*)
FROM nikovits.szallit s
WHERE s.<column> NOT IN (
    SELECT c.<column>
    FROM nikovits.cikk c
);
```

Why?

- `NOT IN` can be transformed into an anti join.
- `ANTI NA` means null-aware anti join.
- This is especially relevant because `NOT IN` has special NULL behavior.
- Both tables are scanned fully.

This is one of the most recognizable plan patterns.

### Plan 9 — Semi join

text

```text
SORT AGGREGATE
  HASH JOIN SEMI
    TABLE ACCESS FULL SZALLIT
    TABLE ACCESS FULL CIKK
```

Likely SQL:

sql

```sql
SELECT COUNT(*)
FROM nikovits.szallit s
WHERE EXISTS (
    SELECT 1
    FROM nikovits.cikk c
    WHERE c.<column> = s.<column>
);
```

Alternatively:

sql

```sql
SELECT COUNT(*)
FROM nikovits.szallit s
WHERE s.<column> IN (
    SELECT c.<column>
    FROM nikovits.cikk c
);
```

Why?

- `EXISTS` and `IN` can be transformed into semi joins.
- A semi join returns an outer row when at least one matching inner row exists.
- It does not multiply outer rows when multiple matches exist.

### Plan 10 — Anti join + index range scan + FILTER

text

```text
FILTER
  HASH GROUP BY
    HASH JOIN ANTI
      TABLE ACCESS FULL SZALLIT
      TABLE ACCESS BY INDEX ROWID BATCHED CIKK
        INDEX RANGE SCAN C_SZIN
```

Likely SQL structure:

sql

```sql
SELECT s.<group_column>, COUNT(*)
FROM nikovits.szallit s
WHERE NOT EXISTS (
    SELECT 1
    FROM nikovits.cikk c
    WHERE c.<join_column> = s.<join_column>
      AND c.szin = '<some_color>'
)
GROUP BY s.<group_column>;
```

Why?

- `NOT EXISTS` can produce an anti join.
- `C_SZIN` is used to filter CIKK rows by color.
- The anti join keeps rows from SZALLIT without a matching CIKK row.
- `HASH GROUP BY` performs the grouping.
- `FILTER` indicates an additional filtering operation, whose precise source requires the predicate information.

For anti and semi joins, the optimizer can change the internal join order and access paths. Therefore, matching the exact plan may require hints.

Oracle's documentation describes these join types and their behavior in detail.

Oracle Dokumentáció

+1

## 2. How to force Oracle to produce the required execution plan

This is the most important part if your assignment requires an exact match.

Oracle chooses execution plans automatically based on:

- Table statistics.
- Indexes.
- Number of rows.
- Available access paths.
- Cost estimates.

You can influence its decisions using optimizer hints.

Here are the most useful hints for this exercise:

| Hint | Purpose |
| --- | --- |
| `FULL(table)` | Force full table scan |
| `INDEX(table index)` | Encourage a particular index |
| `USE_HASH(table)` | Use hash join |
| `USE_NL(table)` | Use nested loops |
| `USE_MERGE(table)` | Use merge join |
| `LEADING(table)` | Influence join order |
| `NO_MERGE` | Prevent certain view merging transformations |

For example, to encourage plan 3:

sql

```sql
SELECT /*+ LEADING(p) USE_HASH(s) FULL(p) FULL(s) */
       COUNT(*)
FROM nikovits.projekt p
JOIN nikovits.szallit s
  ON p.<join_column> = s.<join_column>;
```

To encourage plan 5:

sql

```sql
SELECT /*+ USE_MERGE(s) INDEX(c C_SZIN) */
       COUNT(*)
FROM nikovits.cikk c
JOIN nikovits.szallit s
  ON c.<join_column> = s.<join_column>
WHERE c.szin = '<some_color>';
```

To encourage plan 6:

sql

```sql
SELECT /*+ LEADING(sz p s)
           USE_NL(p)
           USE_HASH(s)
           INDEX(sz SZO_SZKOD) */
       COUNT(*)
FROM nikovits.szallito sz
JOIN nikovits.projekt p
  ON sz.<join_column> = p.<join_column>
JOIN nikovits.szallit s
  ON p.<join_column> = s.<join_column>;
```

Important: Hints are not an absolute guarantee. Oracle can ignore invalid or inapplicable hints, and the actual plan depends on your schema, statistics and Oracle version.

## 3. How to check whether you got the correct plan

Run:

sql

```sql
EXPLAIN PLAN FOR
SELECT COUNT(*)
FROM nikovits.cikk;
```

Then:

sql

```sql
SELECT *
FROM TABLE(DBMS_XPLAN.DISPLAY);
```

Compare the operations and their order with your assignment.

For more detailed information, including predicates:

sql

```sql
SELECT *
FROM TABLE(
    DBMS_XPLAN.DISPLAY(
        NULL,
        NULL,
        'ALL'
    )
);
```

## 4. A useful strategy for your exam

Memorize these patterns:

| If you see this | Think of this SQL construct |
| --- | --- |
| SORT AGGREGATE | `COUNT(*)`, `SUM()`, `AVG()` |
| HASH GROUP BY | `GROUP BY` |
| HASH JOIN | `JOIN` |
| NESTED LOOPS | Join with index-based lookup |
| MERGE JOIN | Join with sorted inputs |
| HASH JOIN SEMI | `EXISTS` / `IN` |
| HASH JOIN ANTI | `NOT EXISTS` |
| HASH JOIN ANTI NA | `NOT IN` |
| INDEX UNIQUE SCAN | Equality on unique indexed column |
| INDEX RANGE SCAN | Indexed filtering condition |
| FILTER | Additional predicate or subquery evaluation |

## 5. One thing I need to give you exact solutions

Your assignment says "a query on the tables above". The actual table definitions are essential to reconstructing the exact ten queries.

Could you paste the output of these commands?

sql

```sql
DESC NIKOVITS.CIKK;
DESC NIKOVITS.PROJEKT;
DESC NIKOVITS.SZALLIT;
DESC NIKOVITS.SZALLITO;
```

And the indexes:

sql

```sql
SELECT TABLE_NAME, INDEX_NAME, COLUMN_NAME, UNIQUENESS
FROM ALL_IND_COLUMNS
JOIN ALL_INDEXES USING (INDEX_NAME, TABLE_OWNER, TABLE_NAME)
WHERE TABLE_OWNER = 'NIKOVITS'
ORDER BY TABLE_NAME, INDEX_NAME, COLUMN_POSITION;
```

With those definitions, I can reconstruct all 10 SQL queries using your actual column names, and add the necessary Oracle hints to make their execution plans as close as possible to the requested plans.