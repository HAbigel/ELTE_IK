# Adatbázisok II. – Gépes ZH gyorssegédlet (Oracle SQL)

**Használat:** Ctrl+F a tervben megjelenő kifejezésre (pl. `HASH JOIN`, `INDEX RANGE SCAN`, `BITMAP AND`). A minta ZH csak az oktató honlapját és Teams-megoldásokat nevesíti engedélyezettként; a saját jegyzet használatát ellenőrizd a tényleges szabályok szerint. Papíros részhez nem használható.

## 0. Gyors táblázat – mit látok, mit írjak?

| Feladat / tervbeli művelet | SQL / hint | Jelentés |
|---|---|---|
| `TABLE ACCESS FULL` | `FULL(t)` | Teljes táblaolvasás |
| Ne legyen index | `FULL(t)` minden aliasra | Egy táblánként külön |
| `INDEX UNIQUE SCAN` | `INDEX(t indexnev)` + egyedi kulcs `= érték` | Legfeljebb 1 kulcstalálat |
| `INDEX RANGE SCAN` | `INDEX(t indexnev)` + `=`, `<`, `BETWEEN` | Nem egyedi vagy tartománykeresés |
| `TABLE ACCESS BY INDEX ROWID [BATCHED]` | `INDEX(t indexnev)` + indexben nem lévő oszlop | Index → sorazonosító → táblasor |
| Csak `INDEX RANGE SCAN` | Csak indexből kinyerhető oszlopok | Táblát nem kell olvasni |
| `INDEX FULL SCAN` | `INDEX(t indexnev)` | Index rendezett bejárása |
| `INDEX FAST FULL SCAN` | `INDEX_FFS(t indexnev)` | Index teljes, nem feltétlen rendezett olvasása |
| `INDEX RANGE SCAN DESCENDING` | `INDEX_DESC(t indexnev)` + ORDER BY DESC | Csökkenő indexbejárás |
| `INDEX SKIP SCAN` | `INDEX_SS(t indexnev)` | Összetett index első oszlopa nélkül |
| `TABLE ACCESS BY USER ROWID` | `WHERE ROWID='...'` | Közvetlen sorazonosítós elérés |
| `NESTED LOOPS` | `LEADING(a b) USE_NL(b)` | Külső soronként belső keresés |
| `HASH JOIN` | `LEADING(a b) USE_HASH(b)` | Egyenlőségi join, hash-tábla |
| `MERGE JOIN`, `SORT JOIN` | `LEADING(a b) USE_MERGE(b)` | Rendezés + összefésülés |
| Join sorrend | `LEADING(a b c)` / `ORDERED` | a+b, majd c; ORDERED a FROM sorrendje |
| `SORT AGGREGATE` | `SUM`, `COUNT`, `AVG`, `MIN`, `MAX` GROUP BY nélkül | Egy aggregált sor |
| `HASH GROUP BY` | `GROUP BY oszlop` | Csoportonkénti aggregálás |
| `SORT GROUP BY` | `GROUP BY` + esetleg `ORDER BY` | Rendezéses csoportosítás |
| `FILTER` a GROUP BY fölött | `HAVING SUM(...)>...` | Csoportok szűrése |
| `FILTER` több gyerekkel | `EXISTS` / alkérdés, `NO_UNNEST` | Alkérdéses szűrés is lehet |
| `HASH UNIQUE` / `SORT UNIQUE` | `DISTINCT`, `UNION`, `MINUS` | Duplikátumok törlése |
| `SORT ORDER BY` | `ORDER BY` | Rendezés |
| `AND-EQUAL` | `AND_EQUAL(t idx1 idx2)` | ROWID-k metszete (régi hint) |
| `BITMAP AND` | `INDEX_COMBINE(t idx1 idx2)` + AND | Bitvektorok metszete |
| `BITMAP OR` | `INDEX_COMBINE(t idx1 idx2)` + OR | Bitvektorok uniója |
| `CONCATENATION` | `USE_CONCAT` + OR | OR ágak egyesítése, átfedés kezelése |
| `INLIST ITERATOR` | `WHERE x IN (1,2)` | Azonos indexen több érték |
| `... JOIN SEMI` | `EXISTS` / `IN`, `HASH_SJ` | Van megfelelő pár; nincs sokszorozás |
| `... JOIN ANTI` | `NOT EXISTS`, `HASH_AJ` | Nincs megfelelő pár |
| `ANTI NA` | `NOT IN`, NULL-tudatos anti join | NULL esetén eltér a NOT EXISTS-től |
| `OUTER` / `RIGHT OUTER` | `LEFT/RIGHT OUTER JOIN` | Pár nélküli sorok is maradnak |
| `UNION-ALL` | `UNION ALL` | Duplikátumok is maradnak |
| `MINUS` | `MINUS` | Halmazkülönbség |
| `COUNT STOPKEY` | Külső `WHERE ROWNUM<=5` | Top-N; rendezés belső SELECT-ben |
| `PARTITION RANGE SINGLE/ALL/ITERATOR` | Partíciós kulcs szűrése / nincs pruning / több partíció | Partíciók olvasása |
| `TABLE ACCESS CLUSTER / HASH` | Index cluster / hash cluster | Kulcs szerinti fizikai elhelyezés |
| `VIEW` | Inline view, transzformált alkérdés | Köztes sorhalmaz |

**Hint-szabályok:** `SELECT /*+ ... */ ...`; a hint közvetlenül SELECT után legyen. Ha van alias, a hintben azt használd. A `USE_NL(b)`, `USE_MERGE(b)`, `USE_HASH(b)` b belső/hozzákapcsolt táblaként való használatát jelzi; a sorrendet külön add meg. A hint kérés, nem garancia: hibás, egymásnak ellentmondó vagy alkalmazhatatlan hinteket az Oracle figyelmen kívül hagyhat. Régi tervalakok (pl. AND-EQUAL, CONCATENATION) verziófüggők.

## 1. Futtatás és beadás (minden feladatnál)

```sql
-- Ha nincs elérhető PLAN_TABLE, SQL*Plus/SQLcl megfelelő jogosultsággal:
-- @?/rdbms/admin/utlxplan.sql
EXPLAIN PLAN SET STATEMENT_ID='ZH6A' FOR
SELECT /*+ FULL(c) */ SUM(c.suly) FROM nikovits.cikk c;

SELECT plan_table_output
FROM TABLE(DBMS_XPLAN.DISPLAY('PLAN_TABLE','ZH6A','ALL'));
-- Újabb Oracle-verzión a hint report is hasznos lehet:
SELECT * FROM TABLE(DBMS_XPLAN.DISPLAY('PLAN_TABLE','ZH6A','ALL +HINT_REPORT'));
```

Egyszerű fa a mintában szereplő formátumban:

```sql
SELECT LPAD(' ', 2*LEVEL-2)||operation||' + '||options||' + '||
       CASE WHEN object_owner IS NOT NULL THEN object_owner||'.' END||object_name AS terv
FROM plan_table
START WITH id=0 AND statement_id='ZH6A'
CONNECT BY PRIOR id=parent_id AND PRIOR statement_id=statement_id
           AND PRIOR plan_id=plan_id
ORDER SIBLINGS BY position;
```

Azonos statement_id-t ne használj újra (vagy töröld a saját korábbi tervsorokat). A SELECT-et **EXPLAIN PLAN nélkül is futtasd**, a tényleges eredményt másold ki. Tervből olvasd: access predicates = sorok eléréséhez használt feltétel; filter predicates = további szűrés; projection = szükséges oszlopok. EXPLAIN becsült, nem futásmérési terv. SQL Developer F5: script, Ctrl+Enter: kijelölt/aktuális utasítás (beállítástól függhet).

Beadási TXT: SELECT hintekkel + eredmény + terv; ha index létrehozását kérik, CREATE INDEX is. 7. feladatnál SELECT és terv akkor is, ha nem pontos. 5. külön TXT.

## 2. Táblák és indexek

```text
NIKOVITS.CIKK(ckod, cnev, szin, suly)
NIKOVITS.SZALLITO(szkod, sznev, statusz, telephely)
NIKOVITS.PROJEKT(pkod, pnev, helyszin)
NIKOVITS.SZALLIT(szkod, ckod, pkod, mennyiseg, datum)
```

SZALLIT a kapcsolótábla, a többihez ckod/szkod/pkod alapján kapcsolódik. A szállított mennyiség `SUM(s.mennyiseg)`, nem a cikk súlya. Csatolmányokban szereplő indexek: C_CKOD (egyedi), C_SZIN, SZO_SZKOD (egyedi), SZT_CKOD, SZT_SZKOD, SZT_PKOD. Ellenőrizd az adatbázisban:

```sql
SELECT i.table_name,i.index_name,i.uniqueness,i.index_type,
       c.column_name,c.column_position
FROM all_indexes i JOIN all_ind_columns c
ON c.index_owner=i.owner AND c.index_name=i.index_name
WHERE i.table_owner='NIKOVITS'
AND i.table_name IN ('CIKK','SZALLITO','PROJEKT','SZALLIT')
ORDER BY i.table_name,i.index_name,c.column_position;
```

## 3. Adott SQL megváltoztatása hintekkel (7. gyakorlat)

Piros cikkekre vonatkozó összmennyiség. Az alábbi SELECT-ben a hintet cserélgetjük, a logikai tartalom nem változik.

```sql
SELECT /*+ LEADING(c s) USE_NL(s) INDEX(c C_SZIN) INDEX(s SZT_CKOD) */
       SUM(s.mennyiseg)
FROM nikovits.cikk c, nikovits.szallit s
WHERE c.ckod=s.ckod AND c.szin='piros';
```

| Kért változat | Hint a SELECT-ben |
|---|---|
| Nincs index | `FULL(c) FULL(s)` |
| Csak CIKK index | `INDEX(c C_SZIN) FULL(s)` |
| Csak SZALLIT index | `LEADING(c s) USE_NL(s) FULL(c) INDEX(s SZT_CKOD)` |
| Mindkettő | `LEADING(c s) USE_NL(s) INDEX(c C_SZIN) INDEX(s SZT_CKOD)` |
| Sort-merge | `LEADING(c s) USE_MERGE(s)` |
| Nested loops | `LEADING(c s) USE_NL(s)` |
| Hash join | `LEADING(c s) USE_HASH(s)` |
| NL, index nélkül | `LEADING(c s) USE_NL(s) FULL(c) FULL(s)` |
| Merge, index nélkül | `LEADING(c s) USE_MERGE(s) FULL(c) FULL(s)` |

Három tábla, előbb SZALLIT+CIKK, majd SZALLITO:

```sql
SELECT /*+ LEADING(s c t) USE_HASH(c t) FULL(s) FULL(c) FULL(t) */
 SUM(s.mennyiseg)
FROM nikovits.szallit s, nikovits.cikk c, nikovits.szallito t
WHERE s.ckod=c.ckod AND s.szkod=t.szkod
AND c.szin='piros' AND t.telephely='Pecs';
```

Előbb SZALLIT+SZALLITO: `LEADING(s t c) USE_HASH(t c)`. Vegyes join: `LEADING(s c t) USE_NL(c) USE_HASH(t) FULL(s) FULL(c) FULL(t)`. Hash joinhoz egyenlőségi feltétel kell; puszta <= vagy BETWEEN nem elegendő. NL index nélkül is létezhet. Hash join oldalcseréjéhez szükség esetén `NO_SWAP_JOIN_INPUTS(t)`.

## 4. Egy tábla több indexe (8. gyakorlat)

```sql
SELECT /*+ FULL(s) */ SUM(s.mennyiseg)
FROM nikovits.szallit s WHERE s.ckod=2 AND s.szkod=2;
```

- `INDEX(s SZT_CKOD)` → ckod index + szkod szűrés.
- `INDEX(s SZT_SZKOD)` → szkod index + ckod szűrés.
- `AND_EQUAL(s SZT_CKOD SZT_SZKOD)` → az órai régebbi terv szerinti ROWID-metszet; újabb verzióban nem feltétlen támogatott.
- `INDEX_COMBINE(s SZT_CKOD SZT_SZKOD)` → BITMAP AND; B-tree indexeknél bitmap conversion is lehet.

OR, két különböző index:

```sql
SELECT /*+ USE_CONCAT INDEX(s SZT_CKOD SZT_SZKOD) */ SUM(s.mennyiseg)
FROM nikovits.szallit s WHERE s.ckod=1 OR s.szkod=2;
-- Index nélküli változat: FULL(s).
-- Azonos oszlop: WHERE s.ckod IN (1,2) -> INLIST ITERATOR lehet.
```

Ha kézzel UNION ALL-ra bontod, az átfedést ki kell zárni (NULL esetén is helyesen); a ZH-ban inkább a hintes megoldás.

Saját tábla + bitmap indexek (csak ha ezt kérik):

```sql
CREATE TABLE cikk_tmp AS SELECT * FROM nikovits.cikk;
CREATE BITMAP INDEX cikk_sz_bm ON cikk_tmp(szin);
CREATE BITMAP INDEX cikk_su_bm ON cikk_tmp(suly);
SELECT /*+ INDEX_COMBINE(c cikk_sz_bm cikk_su_bm) */ *
FROM cikk_tmp c WHERE c.szin='piros' AND c.suly=10;
```

Cél: TABLE ACCESS BY INDEX ROWID → BITMAP CONVERSION TO ROWIDS → BITMAP AND → két BITMAP INDEX SINGLE VALUE. OR-nál BITMAP OR lehet.

## 5. Végrehajtási tervből SELECT – recept (ZH 7.)

1. Alul azonosítsd a táblákat, indexeket. A gyerekekből olvasd ki a join sorrendet.
2. Írd fel az összekapcsolási feltételeket; ne hagyj ki idegen kulcsokat, hacsak a kért terv nem Cartesian.
3. Az index oszlopának adj egy megfelelő feltételt; egyedi kulcs `= konstans` → UNIQUE SCAN.
4. Fent AGGREGATE → SUM/COUNT; GROUP BY → csoport; FILTER fölötte → HAVING; SEMI/ANTI → alkérdés.
5. Add hozzá a hinteket. Futtasd és hasonlítsd a tényleges tervet.

### 5.1 Egyszerű, majd indexelt aggregáció

```sql
-- SORT AGGREGATE / TABLE ACCESS FULL CIKK
SELECT /*+ FULL(c) */ SUM(c.suly) FROM nikovits.cikk c;
-- SORT AGGREGATE / TABLE ACCESS BY INDEX ROWID / INDEX UNIQUE SCAN C_CKOD
SELECT /*+ INDEX(c C_CKOD) */ SUM(c.suly) FROM nikovits.cikk c WHERE c.ckod=1;
-- RANGE SCAN és ROWID
SELECT /*+ INDEX(c C_CKOD) */ SUM(c.suly) FROM nikovits.cikk c WHERE c.ckod<10;
-- Index-only (a ckod szerepel az indexben)
SELECT /*+ INDEX(c C_CKOD) */ c.ckod FROM nikovits.cikk c WHERE c.ckod=1;
-- Oszlopon végzett művelet gátolhatja a normál index használatát:
SELECT SUM(suly) FROM nikovits.cikk WHERE ckod+1=2;
```

### 5.2 HASH JOIN, GROUP BY, HAVING

```sql
-- SORT AGGREGATE / HASH JOIN / két FULL
SELECT /*+ LEADING(p s) USE_HASH(s) FULL(p) FULL(s) */ SUM(s.mennyiseg)
FROM nikovits.projekt p, nikovits.szallit s WHERE p.pkod=s.pkod;
-- HASH GROUP BY / HASH JOIN / két FULL
SELECT /*+ LEADING(p s) USE_HASH(s) FULL(p) FULL(s) */ p.helyszin,SUM(s.mennyiseg)
FROM nikovits.projekt p, nikovits.szallit s WHERE p.pkod=s.pkod
GROUP BY p.helyszin;
-- FILTER a GROUP BY fölött: előző + HAVING SUM(s.mennyiseg)>100;
```

### 5.3 MERGE JOIN + csak egyik táblára index

```sql
SELECT /*+ LEADING(c s) USE_MERGE(s) INDEX(c C_SZIN) FULL(s) */ SUM(s.mennyiseg)
FROM nikovits.cikk c, nikovits.szallit s
WHERE c.ckod=s.ckod AND c.szin='piros';
```

### 5.4 Kétféle join és index, a minta ZH 7. terve

Az oktatói `ab2_feladat8_help(1).txt` példája (az eredeti terv pontosan ez):

```sql
SELECT /*+ FULL(sz) */ SUM(mennyiseg), ckod
FROM nikovits.szallit sz, nikovits.szallito szto, nikovits.projekt p
WHERE sz.pkod=p.pkod AND sz.szkod=szto.szkod AND szto.szkod=15
AND helyszin='Szeged' AND telephely='Pecs'
GROUP BY ckod HAVING ckod>100;
```

Explicit változat, ha nem jó a terv (nem ugyanazt a lekérdezést kell reprodukálni, csak a tervet):

```sql
SELECT /*+ LEADING(t p s) INDEX(t SZO_SZKOD) FULL(p) FULL(s)
           USE_NL(p) USE_HASH(s) NO_SWAP_JOIN_INPUTS(s) */ s.ckod,SUM(s.mennyiseg)
FROM nikovits.szallito t, nikovits.projekt p, nikovits.szallit s
WHERE t.szkod=15 AND t.telephely=p.helyszin
AND s.szkod=t.szkod AND s.pkod=p.pkod
GROUP BY s.ckod HAVING SUM(s.mennyiseg)>100;
```

Ha nincs FILTER, használj aggregált HAVING-et. Ha SORT GROUP BY van, ne írj ORDER BY-t feleslegesen; esetenként `USE_HASH_AGGREGATION` segíthet (verziófüggő). Az előzőből GROUP BY/HAVING elhagyása és csak SUM kiválasztása adhat SORT AGGREGATE változatot.

### 5.5 SEMI, ANTI, ANTI NA

```sql
-- HASH JOIN SEMI; órai minta alapján
SELECT /*+ LEADING(s) FULL(s) */ SUM(s.mennyiseg)
FROM nikovits.szallit s WHERE EXISTS
(SELECT /*+ HASH_SJ FULL(c) */ 1 FROM nikovits.cikk c
 WHERE c.ckod=s.ckod AND c.szin='piros');
-- HASH JOIN ANTI
SELECT /*+ LEADING(s) FULL(s) */ SUM(s.mennyiseg)
FROM nikovits.szallit s WHERE NOT EXISTS
(SELECT /*+ HASH_AJ FULL(c) */ 1 FROM nikovits.cikk c
 WHERE c.ckod=s.ckod AND c.szin='piros');
-- HASH JOIN ANTI NA lehetséges, ha a NULL-kezelés miatt szükséges
SELECT /*+ FULL(s) */ SUM(s.mennyiseg)
FROM nikovits.szallit s WHERE s.ckod NOT IN
(SELECT /*+ FULL(c) */ c.ckod FROM nikovits.cikk c WHERE c.szin='piros');
-- ANTI + index + GROUP BY + FILTER
SELECT /*+ FULL(s) */ s.pkod,SUM(s.mennyiseg)
FROM nikovits.szallit s WHERE NOT EXISTS
(SELECT /*+ HASH_AJ INDEX(c C_SZIN) */ 1 FROM nikovits.cikk c
 WHERE c.ckod=s.ckod AND c.szin='piros')
GROUP BY s.pkod HAVING SUM(s.mennyiseg)>100;
```

NULL: `NOT IN` eredménye UNKNOWN lehet, ha az alkérdés NULL-t tartalmaz; a NOT EXISTS nem így működik. ANTI NA nem garantálható, ha a kulcs NOT NULL. `NO_UNNEST` az alkérdésben FILTER-es tervet eredményezhet, `UNNEST` az összevonást kéri. A tervben lehet sima HASH JOIN is, ha az egyediség miatt ekvivalens a SEMI-vel.

## 6. Minta ZH 6. feladat – három tábla

```sql
-- a) minden join merge, egyik tábla se indexelt elérés
SELECT /*+ LEADING(t p s) USE_MERGE(p s) FULL(t) FULL(p) FULL(s) */
 SUM(s.mennyiseg)
FROM nikovits.szallito t, nikovits.projekt p, nikovits.szallit s
WHERE t.telephely=p.helyszin AND s.szkod=t.szkod AND s.pkod=p.pkod;
-- b) NL és hash: az előzőben USE_MERGE(p s) helyett USE_NL(p) USE_HASH(s)
```

Mindkét eredmény azonos. A tényleges terveket másold be, nem a mintavázlatot.

## 7. Index létrehozása saját táblára (7. gyakorlat kötelező)

```sql
CREATE TABLE dolgozo AS SELECT * FROM nikovits.dolgozo;
CREATE TABLE osztaly AS SELECT * FROM nikovits.osztaly;
CREATE TABLE fiz_kategoria AS SELECT * FROM nikovits.fiz_kategoria;
CREATE INDEX idx_dolgozo_fiz ON dolgozo(fizetes);
SELECT /*+ LEADING(f d o) USE_NL(d) INDEX(d idx_dolgozo_fiz) USE_NL(o) */
 DISTINCT o.onev
FROM osztaly o, dolgozo d, fiz_kategoria f
WHERE o.oazon=d.oazon AND d.fizetes BETWEEN f.also AND f.felso AND f.kategoria=1;
```

A csatolt Beadando.txt eredménye: RESEARCH, MARKETING, SALES (ottani futtatás). Terv: HASH UNIQUE, NL, NL, FULL FIZ_KATEGORIA, DOLGOZO ROWID + INDEX RANGE SCAN, FULL OSZTALY. CTAS nem másolja automatikusan az indexeket. A minta 6–7. feladatában **tilos** saját táblát létrehozni helyettük.

## 8. További tervtípusok a tervek1–4 állományokból

A példák várható tervcsomópontokat mutatnak, nem garantált kimenetek.

```sql
SELECT DISTINCT szin FROM nikovits.cikk; -- HASH UNIQUE / SORT UNIQUE
SELECT cnev FROM nikovits.cikk ORDER BY suly; -- SORT ORDER BY
SELECT szin,AVG(suly) FROM nikovits.cikk GROUP BY szin ORDER BY szin; -- SORT GROUP BY lehet
SELECT ckod FROM nikovits.cikk UNION SELECT ckod FROM nikovits.szallit; -- SORT/HASH UNIQUE + UNION-ALL
SELECT ckod FROM nikovits.cikk UNION ALL SELECT ckod FROM nikovits.szallit; -- UNION-ALL
SELECT ckod FROM nikovits.cikk MINUS SELECT ckod FROM nikovits.szallit; -- MINUS + UNIQUE
SELECT c.ckod,s.mennyiseg FROM nikovits.cikk c LEFT JOIN nikovits.szallit s ON c.ckod=s.ckod; -- OUTER
SELECT c.ckod,s.mennyiseg FROM nikovits.cikk c FULL OUTER JOIN nikovits.szallit s ON c.ckod=s.ckod; -- FULL OUTER (vagy UNION-ALL + OUTER + ANTI)
SELECT * FROM (SELECT * FROM nikovits.cikk ORDER BY suly DESC) WHERE ROWNUM<=5; -- STOPKEY
SELECT c.* FROM nikovits.cikk c WHERE suly=(SELECT MAX(d.suly) FROM nikovits.cikk d WHERE d.szin=c.szin); -- korrelált scalar, VIEW/HASH GROUP BY vagy FILTER
SELECT c.* FROM nikovits.cikk c WHERE EXISTS (SELECT 1 FROM nikovits.szallit); -- nem korrelált FILTER
```

`ROWNUM<=5 ORDER BY suly DESC` ugyanazon SELECT-ben nem garantálja az 5 legnagyobbat! Belső rendezés kell.

```sql
-- A tervek4 HR példája, csak ha a séma és index elérhető:
SELECT /*+ INDEX_SS(e emp_name_ix) */ last_name FROM hr.employees e WHERE first_name='Steven';
SELECT /*+ INDEX_DESC(e emp_department_ix) */ * FROM hr.employees e WHERE department_id<50 ORDER BY department_id DESC;
-- ROWID-t először ténylegesen lekérdezni:
SELECT rowid,ckod FROM nikovits.cikk WHERE ckod=1;
-- SELECT * FROM nikovits.cikk WHERE rowid='a_kapott_rowid';
```

## 9. Speciális tárolás (tervek2–3)

```sql
CREATE TABLE cikk_iot (ckod INTEGER PRIMARY KEY, cnev VARCHAR2(20), szin VARCHAR2(15), suly FLOAT)
ORGANIZATION INDEX;
SELECT * FROM cikk_iot WHERE ckod BETWEEN 10 AND 20; -- INDEX RANGE SCAN, a tábla maga az index
SELECT * FROM cikk_iot WHERE szin='piros'; -- INDEX FAST FULL SCAN lehet

CREATE CLUSTER ckod_cl (ckod INTEGER);
CREATE INDEX ckod_i ON CLUSTER ckod_cl;
CREATE TABLE cikk_cl (ckod,cnev,szin,suly) CLUSTER ckod_cl(ckod) AS SELECT * FROM nikovits.cikk;
SELECT * FROM cikk_cl WHERE ckod=1; -- TABLE ACCESS CLUSTER + INDEX UNIQUE SCAN
CREATE CLUSTER ckod_hash (ckod INTEGER) HASHKEYS 31;
CREATE TABLE cikk_hcl (ckod,cnev,szin,suly) CLUSTER ckod_hash(ckod) AS SELECT * FROM nikovits.cikk;
SELECT * FROM cikk_hcl WHERE ckod=1; -- TABLE ACCESS HASH

CREATE TABLE szallit_part (szkod INTEGER,ckod INTEGER,pkod INTEGER,mennyiseg INTEGER,datum DATE)
PARTITION BY RANGE(ckod)(PARTITION sz1 VALUES LESS THAN(200),
PARTITION sz2 VALUES LESS THAN(500), PARTITION sz3 VALUES LESS THAN(800),
PARTITION sz4 VALUES LESS THAN(MAXVALUE));
INSERT INTO szallit_part SELECT * FROM nikovits.szallit;
CREATE INDEX loc_i ON szallit_part(ckod) LOCAL;
CREATE INDEX loc_i2 ON szallit_part(datum) LOCAL;
CREATE INDEX glob_i ON szallit_part(pkod,szkod) GLOBAL PARTITION BY RANGE(pkod)
(PARTITION g1 VALUES LESS THAN(10),PARTITION g2 VALUES LESS THAN(MAXVALUE));
SELECT SUM(mennyiseg) FROM szallit_part WHERE ckod=1; -- SINGLE
SELECT SUM(mennyiseg) FROM szallit_part WHERE ckod IN (1,601); -- ITERATOR / INLIST
SELECT SUM(mennyiseg) FROM szallit_part WHERE ckod+1=2; -- ALL lehet
SELECT SUM(mennyiseg) FROM szallit_part WHERE datum=DATE '2003-12-01'; -- ALL lehet, lokális index nem prefixelt
SELECT SUM(mennyiseg) FROM szallit_part WHERE pkod=1; -- globális index egy partíciója lehet
```

LOCAL index ugyanúgy particionálódik, mint a tábla; prefixelt, ha a particionálási kulcs az index elején áll. GLOBAL index másként is particionálható. Partícióhatár `LESS THAN` kizárja a határértéket. Speciális DDL csak saját sémában és akkor, ha kérik; jogosultság/Oracle kiadás korlátozhatja.

## 10. Statisztika, hisztogram (kötelező 5. feladathoz is)

```sql
SELECT owner,table_name,num_rows FROM all_tables WHERE owner='NIKOVITS' AND table_name='SZALLIT';
SELECT owner,table_name,column_name,num_distinct,num_nulls,density,num_buckets,histogram
FROM all_tab_col_statistics WHERE owner='NIKOVITS' AND table_name='CUSTOMERS' AND column_name='CUST_CREDIT_LIMIT';
SELECT endpoint_value,endpoint_number,
 endpoint_number-LAG(endpoint_number,1,0) OVER(ORDER BY endpoint_number) AS delta
FROM all_tab_histograms
WHERE owner='NIKOVITS' AND table_name='CUSTOMERS' AND column_name='CUST_CREDIT_LIMIT'
ORDER BY endpoint_number;
-- Statisztika saját táblára (ne módosítsd az oktató tábláit):
BEGIN
 DBMS_STATS.GATHER_TABLE_STATS(USER,'SZALLIT_PART',method_opt=>'FOR COLUMNS mennyiseg SIZE 15');
END;
/
-- régebbi módszer: ANALYZE TABLE szallit_part COMPUTE STATISTICS;
-- törlés: CALL DBMS_STATS.DELETE_TABLE_STATS(USER,'SZALLIT_PART');
```

Kumulatív gyakoriság példa: végpontok 1,9,17; endpoint_number 537,1232,1995. Különbségek: 537,695,763. FREQUENCY típusnál ez a darabszám; HEIGHT BALANCED/HYBRID más jelentésű is lehet, ellenőrizd a típust. Az 5. feladat hivatalos részletes szövegét külön töltsd le, a mintamegoldásban csak nem tesztelt PRINT_HISTOGRAM vázlat található.

## 11. Teljesítmény, futásidő

- FULL sok találatnál gyorsabb lehet; index kevés találatnál hasznos. Index ROWID visszaolvasás sok véletlen elérést okozhat.
- NL kevés külső sor + jó belső index mellett előnyös. HASH nagy egyenlőségi joinokhoz, MERGE rendezett input vagy egyenlőtlenségi join esetén is használható.
- Azonos lekérdezések összehasonlítása: azonos eredmény, azonos környezet; cache, CPU, I/O, köztes sorok, rendezés, indexválasztás számít. COST becslés, nem másodperc.
- A gyakorlatban használt ismétléses mérés mintája (csak tesztelésre):

```sql
SET TIMING ON
DECLARE v NUMBER;
BEGIN
 FOR i IN 1..100 LOOP
  SELECT /*+ LEADING(c s) USE_HASH(s) */ SUM(s.mennyiseg) INTO v
  FROM nikovits.cikk c, nikovits.szallit s WHERE c.ckod=s.ckod AND c.szin='piros';
 END LOOP;
END;
/
```

## 12. Források és korlátok

Célzott összefoglaló a `ab2_feladat7.txt`, `ab2_feladat7_mo.md`, `ab2_feladat8.txt`, `ab2_feladat8_help(1).txt`, `Beadando.txt`, `tervek1.txt`–`tervek4.txt`, `zh2_minta.pdf` alapján. A példák újraírva, kiegészítve, de nincs élő Oracle-teszt. Oktatói honlap: https://people.inf.elte.hu/nikovits/AB2/ ; további `expl.txt`, `hintek.txt`, `zh2_kotelezo_feladat.txt` ott található, a közvetlen fájlok ebben a környezetben nem nyíltak meg. A konkrét terveket mindig az aktuális adatbázisban ellenőrizd.
