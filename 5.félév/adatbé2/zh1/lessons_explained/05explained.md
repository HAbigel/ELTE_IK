# Oracle SQL/PLSQL – teljes megoldássor magyarázatokkal

A feladatok Oracle adatszótár-nézetekre (`DBA_*`), szegmensekre, partíciókra, index-szervezett táblákra, dinamikus SQL-re és klaszterekre épülnek. Az alábbi megoldások a szokásos Oracle-adatszótárat használják; a konkrét eredmények az adatbázis objektumaitól és a jogosultságaidtól függnek.

Fontos: az Oracle az idézőjelek nélkül létrehozott objektumneveket általában nagybetűsen tárolja az adatszótárban. Ezért például a `nikovits` paramétert `UPPER()` segítségével alakítjuk `NIKOVITS`-szá.

# I. Index-szervezett táblák (IOT)

Az index-szervezett tábla (Index-Organized Table) adatai nem hagyományos heap táblaszegmensben, hanem az elsődleges kulcs szerinti B+ fa indexstruktúrában tárolódnak. Emiatt a tábla logikai objektum, de a fizikai tárolását elsősorban az elsődleges kulcshoz tartozó indexszegmens biztosítja.

## 1. A `NIKOVITS` felhasználó index-szervezett táblái

sql
```
SELECT owner, table_name, iot_type, tablespace_name
FROM dba_tables
WHERE owner = 'NIKOVITS'
  AND iot_type IS NOT NULL
ORDER BY table_name;
```

Magyarázat: az `IOT_TYPE` jelzi, hogy a tábla index-szervezett. A `TABLESPACE_NAME` sok esetben `NULL`, mert az IOT adatai az indexszegmensben vannak tárolva, és nem hagyományos táblaszegmenshez tartoznak.

## 2. Az IOT-k indexrésze és annak táblatere

sql
```
SELECT i.table_owner,
       i.table_name,
       i.owner AS index_owner,
       i.index_name,
       i.tablespace_name
FROM dba_indexes i
JOIN dba_tables t
  ON t.owner = i.table_owner
 AND t.table_name = i.table_name
WHERE t.owner = 'NIKOVITS'
  AND t.iot_type IS NOT NULL
ORDER BY i.table_name, i.index_name;
```

Magyarázat: az IOT elsődleges kulcsát megvalósító index a tábla adatainak tárolására is szolgál. A táblatér nevét ezért az index adataiból érdemes kiolvasni.

## 3. Az IOT-k és indexeik szegmensei, méretük

sql
```
SELECT owner,
       segment_name,
       segment_type,
       tablespace_name,
       bytes
FROM dba_segments
WHERE owner = 'NIKOVITS'
  AND segment_name IN (
      SELECT table_name
      FROM dba_tables
      WHERE owner = 'NIKOVITS'
        AND iot_type IS NOT NULL
      UNION
      SELECT index_name
      FROM dba_indexes
      WHERE table_owner = 'NIKOVITS'
        AND table_name IN (
            SELECT table_name
            FROM dba_tables
            WHERE owner = 'NIKOVITS'
              AND iot_type IS NOT NULL
        )
  )
ORDER BY segment_name, segment_type;
```

Magyarázat: a `DBA_SEGMENTS` a ténylegesen lefoglalt tárhelyről ad információt. Az IOT-nál a táblanévhez tartozó fizikai szegmens hiányozhat, miközben az indexszegmens létezik.

## 4. Az IOT-k objektumazonosítói

sql
```
SELECT owner,
       object_name,
       object_type,
       object_id,
       data_object_id
FROM dba_objects
WHERE owner = 'NIKOVITS'
  AND object_name IN (
      SELECT table_name
      FROM dba_tables
      WHERE owner = 'NIKOVITS'
        AND iot_type IS NOT NULL
      UNION
      SELECT index_name
      FROM dba_indexes
      WHERE table_owner = 'NIKOVITS'
        AND table_name IN (
            SELECT table_name
            FROM dba_tables
            WHERE owner = 'NIKOVITS'
              AND iot_type IS NOT NULL
        )
  )
ORDER BY object_name, object_type;
```

- `OBJECT_ID`: az adatszótár-objektum azonosítója.
- `DATA_OBJECT_ID`: a fizikai adatszegmenshez kapcsolódó azonosító; nem minden logikai objektumnál van kitöltve.

## 5. Az IOT-k túlcsordulási részei

sql
```
SELECT owner,
       table_name,
       iot_name,
       iot_type,
       overflow
FROM dba_tables
WHERE owner = 'NIKOVITS'
  AND iot_type IS NOT NULL
ORDER BY table_name;
```

Magyarázat: a túlcsordulási rész (overflow segment) a fő IOT-struktúrából külön tárolt oszlopadatoknak biztosít helyet. A nézetben az `IOT_TYPE` és az `IOT_NAME` segít az IOT részeinek azonosításában; az `OVERFLOW` oszlop nem minden Oracle-verzióban használható így, ezért ha `ORA-00904` hibát kapsz, ellenőrizd a `DBA_TABLES` oszlopait.

Az overflow szegmensek neve az IOT beállításaitól és Oracle-verziótól függ. A következő lekérdezés a `DBA_TABLES` IOT-metaadataiból kiindulva megmutatja a kapcsolódó táblákat:

sql
```
SELECT owner, table_name, iot_name, iot_type
FROM dba_tables
WHERE owner = 'NIKOVITS'
  AND (iot_type IS NOT NULL OR iot_name IS NOT NULL)
ORDER BY table_name;
```

## 6. Az overflow szegmensek mérete

Az Oracle az overflow részt külön IOT-részként tartja nyilván; a `DBA_TABLES.IOT_TYPE` értéke ilyenkor `IOT_OVERFLOW`.

sql
```
SELECT t.owner,
       t.table_name AS overflow_table,
       t.iot_name AS parent_iot,
       s.tablespace_name,
       s.bytes
FROM dba_tables t
LEFT JOIN dba_segments s
  ON s.owner = t.owner
 AND s.segment_name = t.table_name
 AND s.segment_type = 'TABLE'
WHERE t.owner = 'NIKOVITS'
  AND t.iot_type = 'IOT_OVERFLOW'
ORDER BY t.table_name;
```

A `LEFT JOIN` akkor is megjeleníti az overflow objektumot, ha még nincs hozzá fizikai szegmens lefoglalva.

## 7. A `NIKOVITS.CIKK_IOT` összes részének objektumazonosítói

sql
```
SELECT DISTINCT
       o.object_name,
       o.object_type,
       o.object_id,
       o.data_object_id
FROM dba_objects o
WHERE o.owner = 'NIKOVITS'
  AND (
      o.object_name = 'CIKK_IOT'
      OR o.object_name IN (
          SELECT i.index_name
          FROM dba_indexes i
          WHERE i.table_owner = 'NIKOVITS'
            AND i.table_name = 'CIKK_IOT'
      )
      OR o.object_name IN (
          SELECT t.table_name
          FROM dba_tables t
          WHERE t.owner = 'NIKOVITS'
            AND t.iot_name = 'CIKK_IOT'
            AND t.iot_type = 'IOT_OVERFLOW'
      )
  )
ORDER BY o.object_type, o.object_name;
```

Ez a lekérdezés megkeresi:

- az IOT logikai táblát;
- a hozzá tartozó indexeket;
- az esetleges overflow táblát.

## 8. Pontosan egy `DATE` típusú oszloppal rendelkező IOT-k

sql
```
SELECT t.owner,
       t.table_name
FROM dba_tables t
JOIN dba_tab_columns c
  ON c.owner = t.owner
 AND c.table_name = t.table_name
WHERE t.owner = 'NIKOVITS'
  AND t.iot_type = 'IOT'
GROUP BY t.owner, t.table_name
HAVING SUM(
           CASE WHEN c.data_type = 'DATE'
                THEN 1 ELSE 0 END
       ) = 1
ORDER BY t.table_name;
```

A `HAVING` pontosan egy dátum típusú oszlopot követel meg, nem legalább egyet.

## 9. Az IOT mérete bájtban – `IOT_SIZE`

A teljes mérethez össze kell adni az elsődleges index, az esetleges overflow szegmens és a táblához tartozó további indexek méretét.

sql
```

CREATE OR REPLACE PROCEDURE iot_size(
    p_owner VARCHAR2,
    p_table VARCHAR2
)
IS
    v_size NUMBER;
    v_owner VARCHAR2(128);
    v_table VARCHAR2(128);
BEGIN
    v_owner := UPPER(p_owner);
    v_table := UPPER(p_table);

    SELECT NVL(SUM(s.bytes), 0)
      INTO v_size
      FROM dba_segments s
     WHERE s.owner = v_owner
       AND (
           s.segment_name = v_table
           OR s.segment_name IN (
               SELECT i.index_name
               FROM dba_indexes i
               WHERE i.table_owner = v_owner
                 AND i.table_name = v_table
           )
           OR s.segment_name IN (
               SELECT t.table_name
               FROM dba_tables t
               WHERE t.owner = v_owner
                 AND t.iot_name = v_table
                 AND t.iot_type = 'IOT_OVERFLOW'
           )
       );

    DBMS_OUTPUT.PUT_LINE('Size: ' || v_size || ' bytes');
END;
/
```

Tesztelés:

sql
```
SET SERVEROUTPUT ON;

EXECUTE iot_size('nikovits', 'cikk_iot');
EXECUTE iot_size('nikovits', 'cikk_iot2');
```

A megoldás a szegmensek ténylegesen lefoglalt `BYTES` értékét összegzi. A méret nem azonos a tábla soraiban tárolt adatok méretével.

# II. Particionálás

A partíciók logikai szinten egy táblához tartoznak, de fizikailag külön szegmensekben tárolhatók. Ezért a méretek meghatározásához a `DBA_SEGMENTS` és a `DBA_EXTENTS` nézetek hasznosak.

## 1. A `NIKOVITS` partícionált táblái és a particionálás típusa

sql
```
SELECT table_name,
       partitioning_type
FROM dba_part_tables
WHERE owner = 'NIKOVITS'
ORDER BY table_name;
```

A `PARTITIONING_TYPE` értéke lehet például `RANGE`, `LIST`, `HASH` vagy `REFERENCE`.

## 2. A `NIKOVITS.ELADASOK` partíciói és tényleges blokkszámuk

sql
```
SELECT p.partition_name,
       NVL(SUM(s.blocks), 0) AS blocks
FROM dba_tab_partitions p
LEFT JOIN dba_segments s
  ON s.owner = p.table_owner
 AND s.segment_name = p.table_name
 AND s.partition_name = p.partition_name
 AND s.segment_type = 'TABLE PARTITION'
WHERE p.table_owner = 'NIKOVITS'
  AND p.table_name = 'ELADASOK'
GROUP BY p.partition_name
ORDER BY p.partition_position;
```

A `DBA_TAB_PARTITIONS.BLOCKS` helyett itt a szegmens tényleges blokkszámát használjuk. Az üres partíciók is megjelennek, blokkszámuk nulla lehet.

## 3. A particionáló oszlopok sorrendje

sql
```
SELECT column_name,
       column_position
FROM dba_part_key_columns
WHERE owner = 'NIKOVITS'
  AND name = 'ELADASOK'
  AND object_type = 'TABLE'
ORDER BY column_position;
```

A `COLUMN_POSITION` adja meg az oszlopok sorrendjét a partíciós kulcsban.

## 4. A `NIKOVITS.ELADASOK3` második partíciójának határa

sql
```
SELECT partition_name,
       high_value
FROM dba_tab_partitions
WHERE table_owner = 'NIKOVITS'
  AND table_name = 'ELADASOK3'
  AND partition_position = 2;
```

A `HIGH_VALUE` a partíció felső határát írja le, rendszerint SQL-kifejezésként. A ténylegesen megengedett értékek a particionálás típusától és a korábbi partíciók határaitól is függenek. A `HIGH_VALUE` egyes Oracle-verziókban `LONG` típusú, ezért nem minden esetben dolgozható fel közvetlenül további SQL-függvényekkel.

## 5. Egy partícionált tábla logikai és fizikai objektumai

Példa a `NIKOVITS.ELADASOK` táblára:

sql
```
SELECT object_name,
       object_type,
       subobject_name,
       object_id,
       data_object_id
FROM dba_objects
WHERE owner = 'NIKOVITS'
  AND object_name = 'ELADASOK'
ORDER BY object_type, subobject_name;
```

A fizikai szegmensek:

sql
```
SELECT segment_name,
       segment_type,
       partition_name,
       tablespace_name,
       bytes,
       blocks
FROM dba_segments
WHERE owner = 'NIKOVITS'
  AND segment_name = 'ELADASOK'
ORDER BY segment_type, partition_name;
```

A tábla maga logikai objektum. A fizikai tárolást a partíciók szegmensei biztosítják; ezért a tábla saját `DATA_OBJECT_ID` értéke nem feltétlenül azonos a partíciókéval.

## 6. Alpartíciók és fizikai szegmenseik

Példa a `NIKOVITS.ELADASOK4` táblára:

sql
```
SELECT object_name,
       object_type,
       subobject_name,
       object_id,
       data_object_id
FROM dba_objects
WHERE owner = 'NIKOVITS'
  AND object_name = 'ELADASOK4'
ORDER BY object_type, subobject_name;
```

A fizikai tárolás:

sql
```
SELECT segment_name,
       partition_name AS subpartition_name,
       segment_type,
       tablespace_name,
       bytes
FROM dba_segments
WHERE owner = 'NIKOVITS'
  AND segment_name = 'ELADASOK4'
  AND segment_type = 'TABLE SUBPARTITION'
ORDER BY partition_name;
```

Alparticionált táblánál az alpartíciók a fizikailag tárolt egységek. A `DBA_TAB_SUBPARTITIONS` nézetből a logikai alpartíciók és azok határai is megvizsgálhatók.

## 7. A legnagyobb partícionált tábla

A következő lekérdezés a partíciók és alpartíciók szegmenseinek méretét összegzi táblánként:

sql
```
SELECT owner,
       segment_name AS table_name,
       SUM(bytes) AS total_bytes
FROM dba_segments
WHERE segment_type IN (
    'TABLE PARTITION',
    'TABLE SUBPARTITION'
)
GROUP BY owner, segment_name
ORDER BY total_bytes DESC
FETCH FIRST 1 ROW ONLY;
```

A `FETCH FIRST 1 ROW ONLY` a legnagyobb méretű táblát adja vissza. Régebbi Oracle-verziókban használható helyette egy `ROW_NUMBER()`-es vagy `MAX()`-os megoldás.

# III. Particionálás – 8. feladat: `EMPTY_BLOCKS`

Ez a feladatsor egyik legfontosabb PL/SQL-feladata. A megoldásnak gyorsan kell működnie nagy táblákra is, ezért nem számoljuk meg külön-külön az egyes blokkok sorait.

Az algoritmus:

1. Összeadjuk a táblához tartozó összes szegmens blokkjait, a partíciókat és alpartíciókat is beleértve.
2. Egyetlen lekérdezéssel megszámoljuk, hány különböző adatblokkban található legalább egy sor.
3. A két érték különbségét írjuk ki.

## Teljes procedúra

sql
```

CREATE OR REPLACE PROCEDURE empty_blocks(
    p_owner VARCHAR2,
    p_table VARCHAR2
)
IS
    v_owner       VARCHAR2(128);
    v_table       VARCHAR2(128);
    v_total       NUMBER;
    v_nonempty    NUMBER;
    v_sql         VARCHAR2(4000);
BEGIN
    v_owner := UPPER(p_owner);
    v_table := UPPER(p_table);

    -- 1. A tábla szegmenseinek összes lefoglalt blokkja.
    SELECT NVL(SUM(s.blocks), 0)
      INTO v_total
      FROM dba_segments s
     WHERE s.owner = v_owner
       AND s.segment_name = v_table
       AND s.segment_type IN (
           'TABLE',
           'TABLE PARTITION',
           'TABLE SUBPARTITION'
       );

    -- 2. A sorokat tartalmazó különböző adatblokkok száma.
    v_sql :=
        'SELECT COUNT(*) FROM (' ||
        ' SELECT DISTINCT ' ||
        '   DBMS_ROWID.ROWID_RELATIVE_FNO(ROWID) AS fno,' ||
        '   DBMS_ROWID.ROWID_BLOCK_NUMBER(ROWID) AS bno' ||
        ' FROM ' ||
        DBMS_ASSERT.ENQUOTE_NAME(v_owner, FALSE) || '.' ||
        DBMS_ASSERT.ENQUOTE_NAME(v_table, FALSE) ||
        ')';

    EXECUTE IMMEDIATE v_sql INTO v_nonempty;

    -- 3. A különbség kiírása.
    DBMS_OUTPUT.PUT_LINE(
        'Empty Blocks: ' || (v_total - v_nonempty)
    );
END;
/
```

## Tesztelés

sql
```
SET SERVEROUTPUT ON;

EXECUTE empty_blocks('nikovits', 'employees');
EXECUTE empty_blocks('nikovits', 'emp');
EXECUTE empty_blocks('nikovits', 'customers');

EXECUTE check_plsql(
    'empty_blocks(''nikovits'', ''employees'')'
);

EXECUTE check_plsql(
    'empty_blocks(''nikovits'', ''emp'')'
);
```

## Miért dinamikus az SQL?

A tábla neve nem adható át egy normál SQL-lekérdezésben kötött változóként a `FROM` után. Ezért a lekérdezés szövegét futás közben építjük fel, majd az `EXECUTE IMMEDIATE` végrehajtja.

A `DBMS_ASSERT.ENQUOTE_NAME` ellenőrzi és megfelelően idézőjelezett azonosítóvá alakítja a paraméterként kapott tulajdonos- és táblanevet.

Fontos korlát: ez a feladatban kért közelítő blokkelszámolási módszer. A szegmens `BLOCKS` értéke a szegmens lefoglalt blokkjait tartalmazza, nem kizárólag a soradatok blokkjait; a különbség ezért a szegmenskezelésből adódó egyéb blokkokat is üresként számolhatja. IOT-k esetén a sorok fizikai tárolása más, így ezt a procedúrát elsősorban hagyományos heap táblákra és azok partícióira használd.

# IV. Klaszterek (CLUSTER)

A klaszter lehetővé teszi, hogy az azonos klaszterkulccsal rendelkező, akár különböző táblákhoz tartozó sorok fizikailag közel, gyakran ugyanabban az adatblokkban helyezkedjenek el.

## Előkészítés: index alapú klaszter és két tábla létrehozása

Az alábbi egy önálló példa. Ha a feladat adatbázisában már léteznek ilyen nevű objektumok, válassz más neveket.

sql
```
CREATE CLUSTER dolgozo_osztaly_cl (
    oazon NUMBER(2)
)
SIZE 1024;

CREATE INDEX dolgozo_osztaly_cl_idx
ON CLUSTER dolgozo_osztaly_cl;

CREATE TABLE osztaly_cl (
    oazon NUMBER(2) PRIMARY KEY,
    nev VARCHAR2(30),
    telephely VARCHAR2(30)
)
CLUSTER dolgozo_osztaly_cl (oazon);

CREATE TABLE dolgozo_cl (
    dazon NUMBER(4) PRIMARY KEY,
    nev VARCHAR2(30),
    beosztas VARCHAR2(20),
    fizetes NUMBER(8),
    oazon NUMBER(2)
)
CLUSTER dolgozo_osztaly_cl (oazon);
```

Három osztály és osztályonként két dolgozó felvitele:

sql
```
INSERT INTO osztaly_cl VALUES (10, 'Konyveles', 'Budapest');
INSERT INTO osztaly_cl VALUES (20, 'Fejlesztes', 'Szeged');
INSERT INTO osztaly_cl VALUES (30, 'Ertekesites', 'Budapest');

INSERT INTO dolgozo_cl VALUES (1, 'Anna', 'CLERK', 400000, 10);
INSERT INTO dolgozo_cl VALUES (2, 'Bela', 'MANAGER', 600000, 10);
INSERT INTO dolgozo_cl VALUES (3, 'Csaba', 'ANALYST', 550000, 20);
INSERT INTO dolgozo_cl VALUES (4, 'Dora', 'CLERK', 420000, 20);
INSERT INTO dolgozo_cl VALUES (5, 'Eva', 'SALESMAN', 450000, 30);
INSERT INTO dolgozo_cl VALUES (6, 'Ferenc', 'MANAGER', 650000, 30);

COMMIT;
```

A két táblának ugyanaz a klaszterkulcsa, ezért az azonos `OAZON` értékű soraik közös klaszterterületen helyezhetők el.

## 1. Olyan klaszterek, amelyekhez egyetlen tábla sem tartozik

sql
```
SELECT c.owner,
       c.cluster_name
FROM dba_clusters c
WHERE NOT EXISTS (
    SELECT 1
    FROM dba_tables t
    WHERE t.owner = c.owner
      AND t.cluster_name = c.cluster_name
)
ORDER BY c.owner, c.cluster_name;
```

A `NOT EXISTS` azt ellenőrzi, hogy nincs olyan tábla, amely a klaszterre hivatkozik.

## 2. Klaszterek, amelyeken pontosan két tábla van

sql
```
SELECT c.owner,
       c.cluster_name
FROM dba_clusters c
JOIN dba_tables t
  ON t.owner = c.owner
 AND t.cluster_name = c.cluster_name
GROUP BY c.owner, c.cluster_name
HAVING COUNT(*) = 2
ORDER BY c.owner, c.cluster_name;
```

A `GROUP BY` klaszterenként csoportosít, a `HAVING COUNT(*) = 2` pedig pontosan két táblát követel meg.

## 3. Három oszlopból álló klaszterkulcs

sql
```
SELECT c.owner,
       c.cluster_name
FROM dba_clusters c
JOIN dba_clu_columns cc
  ON cc.owner = c.owner
 AND cc.cluster_name = c.cluster_name
GROUP BY c.owner, c.cluster_name
HAVING COUNT(*) = 3
ORDER BY c.owner, c.cluster_name;
```

A `DBA_CLU_COLUMNS` minden klaszterkulcs-oszlophoz egy sort tartalmaz. Nem a klaszteren lévő táblák számát, hanem a kulcsoszlopok számát vizsgáljuk.

## 4. Hány hash klaszter használ egyedi hash kifejezést?

sql
```
SELECT COUNT(DISTINCT c.owner || '.' || c.cluster_name) AS darab
FROM dba_clusters c
JOIN dba_cluster_hash_expressions h
  ON h.owner = c.owner
 AND h.cluster_name = c.cluster_name
WHERE c.cluster_type = 'HASH';
```

A `DBA_CLUSTER_HASH_EXPRESSIONS` a klaszterhez tartozó hash kifejezéseket tartalmazza. A lekérdezés a hash klaszterek között azokat számolja meg, amelyekhez ilyen kifejezés tartozik.

Megjegyzés: Oracle-verziótól függően a `DBA_CLUSTERS` oszlopnevei vagy a hash kifejezés megjelenítése eltérhet; ha a nézet nem tartalmazza a `CLUSTER_TYPE` oszlopot, a hash klasztereket a `DBA_CLUSTERS.HASHKEYS` és a kapcsolódó metaadatok alapján kell szűrni.

## 5. Hash klaszter létrehozása, két táblával

A cél, hogy mindkét tábla két-két sora ugyanabba az adatblokkba kerüljön. Ehhez ugyanazt a klaszterkulcsot használjuk, és olyan hash függvényt adunk meg, amely a kulcsot ugyanahhoz a hash értékhez rendeli.

sql
```
CREATE CLUSTER hash_cl (
    k NUMBER
)
SIZE 8192
HASHKEYS 10
HASH IS MOD(k, 10);

CREATE TABLE hash_t1 (
    id NUMBER,
    k NUMBER,
    adat VARCHAR2(20)
)
CLUSTER hash_cl(k);

CREATE TABLE hash_t2 (
    id NUMBER,
    k NUMBER,
    adat VARCHAR2(20)
)
CLUSTER hash_cl(k);
```

Négy sor felvitele azonos klaszterkulccsal:

sql
```
INSERT INTO hash_t1 VALUES (1, 5, 'T1-A');
INSERT INTO hash_t1 VALUES (2, 5, 'T1-B');

INSERT INTO hash_t2 VALUES (1, 5, 'T2-A');
INSERT INTO hash_t2 VALUES (2, 5, 'T2-B');

COMMIT;
```

Ellenőrzés:

sql
```
SELECT DBMS_ROWID.ROWID_RELATIVE_FNO(rid) AS file_id,
       DBMS_ROWID.ROWID_BLOCK_NUMBER(rid) AS block_id,
       COUNT(*) AS darab
FROM (
    SELECT ROWID AS rid FROM hash_t1
    UNION ALL
    SELECT ROWID AS rid FROM hash_t2
)
GROUP BY DBMS_ROWID.ROWID_RELATIVE_FNO(rid),
         DBMS_ROWID.ROWID_BLOCK_NUMBER(rid)
ORDER BY file_id, block_id;
```

Magyarázat: a `ROWID` alapján meghatározzuk a fájl és az adatblokk azonosítóját. Ha a négy sor ugyanabban a blokkban található, egyetlen sorban `DARAB = 4` jelenik meg.

A klaszterkulcs azonos értéke azonos hash értéket eredményez, de a tényleges blokkazonosságot a fenti lekérdezéssel kell ellenőrizni. A klaszter mérete, a blokk telítettsége és az esetleges ütközések is befolyásolhatják az elhelyezést.

## 6. `PRINT_TYPE` – a tábla tárolási módja

A procedúra a következő három tulajdonságot írja ki:

- `Clustered`: klaszterhez tartozik-e a tábla.
- `Partitioned`: particionált-e.
- `IOT`: index-szervezett tábla-e.

sql
```

CREATE OR REPLACE PROCEDURE print_type(
    p_owner VARCHAR2,
    p_table VARCHAR2
)
IS
    v_cluster    VARCHAR2(128);
    v_partition  VARCHAR2(3);
    v_iot        VARCHAR2(12);
BEGIN
    SELECT cluster_name,
           partitioned,
           iot_type
      INTO v_cluster,
           v_partition,
           v_iot
      FROM dba_tables
     WHERE owner = UPPER(p_owner)
       AND table_name = UPPER(p_table);

    DBMS_OUTPUT.PUT_LINE(
        'Clustered: ' ||
        CASE
            WHEN v_cluster IS NULL THEN 'NO'
            ELSE 'YES'
        END ||
        ' Partitioned: ' ||
        CASE
            WHEN v_partition = 'YES' THEN 'YES'
            ELSE 'NO'
        END ||
        ' IOT: ' ||
        CASE
            WHEN v_iot IS NULL THEN 'NO'
            ELSE 'YES'
        END
    );

EXCEPTION
    WHEN NO_DATA_FOUND THEN
        DBMS_OUTPUT.PUT_LINE('Table not found');
END;
/
```

### Tesztelés

sql
```
SET SERVEROUTPUT ON;

EXECUTE print_type('nikovits', 'emp');
EXECUTE print_type('nikovits', 'eladasok5');
EXECUTE print_type('nikovits', 'cikk_iot');
EXECUTE print_type('nikovits', 'emp_clt');
```

Ellenőrzés:

sql
```
EXECUTE check_plsql(
    'print_type(''nikovits'',''eladasok5'')'
);

EXECUTE check_plsql(
    'print_type(''nikovits'',''cikk_iot'')'
);

EXECUTE check_plsql(
    'print_type(''nikovits'',''emp_clt'')'
);
```

### Hogyan működik?

A `DBA_TABLES` tárolja a három tulajdonságot:

- A `CLUSTER_NAME` nem `NULL`, ha a tábla klaszterhez tartozik.
- A `PARTITIONED` értéke `YES`, ha a tábla particionált.
- Az `IOT_TYPE` nem `NULL`, ha a tábla index-szervezett, vagy az IOT valamely speciális részét képviseli.

A `NO_DATA_FOUND` kivétel kezeli azt az esetet, amikor a megadott tulajdonosnál nem létezik ilyen tábla, vagy a felhasználó nem láthatja azt.

## Gyors összefoglaló a legfontosabb nézetekről

| Feladat | Használt adatszótár-nézet |
| --- | --- |
| IOT-k | `DBA_TABLES` |
| IOT indexei | `DBA_INDEXES` |
| Fizikai szegmensek mérete | `DBA_SEGMENTS` |
| Objektumazonosítók | `DBA_OBJECTS` |
| Particionált táblák | `DBA_PART_TABLES` |
| Partíciók | `DBA_TAB_PARTITIONS` |
| Particionáló oszlopok | `DBA_PART_KEY_COLUMNS` |
| Klaszterek | `DBA_CLUSTERS` |
| Klaszterkulcs oszlopai | `DBA_CLU_COLUMNS` |
| Hash kifejezések | `DBA_CLUSTER_HASH_EXPRESSIONS` |

A legfontosabb elv a teljes feladatsorban: a logikai objektum és a fizikai tárolás nem mindig ugyanaz. Particionált táblánál a partíciókat, IOT-nál az indexszegmenst, overflow esetén pedig az overflow szegmenst is figyelembe kell venni. A tényleges tárhelyet a `DBA_SEGMENTS`, a lefoglalt területeket pedig a `DBA_EXTENTS` segítségével vizsgáljuk.