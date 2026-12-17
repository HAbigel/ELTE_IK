## **3. Több adatfájlban helyet foglaló szegmens**

```
SELECT owner, segment_name
FROM dba_extents
WHERE segment_type = 'TABLE'
GROUP BY owner, segment_name
HAVING COUNT(DISTINCT file_id) > 1;
```

## **1. Nem üres blokkok megszámlálása**

```
SELECT COUNT(*)
FROM (
    SELECT DISTINCT
        dbms_rowid.rowid_relative_fno(ROWID),
        dbms_rowid.rowid_block_number(ROWID)
    FROM tulajdonos.tabla
);
```

## **2. Sorok száma blokkonként**

```
SELECT dbms_rowid.rowid_relative_fno(ROWID) fajl,
       dbms_rowid.rowid_block_number(ROWID) blokk,
       COUNT(*) darab
FROM tulajdonos.tabla
GROUP BY dbms_rowid.rowid_relative_fno(ROWID),
         dbms_rowid.rowid_block_number(ROWID);
```

## **3. Összes lefoglalt blokk bejárása PL/SQL-ben**

```
FOR rec IN (
    SELECT file_id, block_id, blocks
    FROM dba_extents
    WHERE owner = 'NIKOVITS'
    AND segment_name = 'CIKK'
    AND segment_type = 'TABLE'
    ORDER BY file_id, block_id
) LOOP

    FOR i IN rec.block_id .. rec.block_id + rec.blocks - 1 LOOP

        dbms_output.put_line(rec.file_id || ';' || i);

    END LOOP;

END LOOP;
```

## **4. Normál és temporális fájlok együttes lekérdezése**

```
SELECT file_name, bytes
FROM dba_data_files
UNION
SELECT file_name, bytes
FROM dba_temp_files;
```

## **2. Legalább N oszlopos indexek**
```
SELECT index_owner, index_name
FROM dba_ind_columns
GROUP BY index_owner, index_name
HAVING COUNT(*) >= n;
```

Például pontosan háromoszlopos index esetén:
HAVING COUNT(*) = 3;


## **3. Adott típusú indexszel rendelkező táblák**
```
SELECT DISTINCT table_owner, table_name
FROM dba_indexes
WHERE index_type = 'BITMAP';
```

## **4. Index nélküli táblák**
```
SELECT owner, table_name
FROM dba_tables
MINUS
SELECT table_owner, table_name
FROM dba_indexes;
```

Ha egy adott tulajdonos tábláit keressük:
```
SELECT table_name
FROM dba_tables
WHERE owner = 'NIKOVITS'
MINUS
SELECT table_name
FROM dba_indexes
WHERE table_owner = 'NIKOVITS';
```

## **5. Indexelt oszlopok és kifejezések összekapcsolása**
```
SELECT i.index_owner,
       i.index_name,
       i.column_position,
       i.column_name,
       e.column_expression
FROM dba_ind_columns i, dba_ind_expressions e
WHERE i.index_owner = e.index_owner
AND i.index_name = e.index_name
AND i.column_position = e.column_position;
```
Mindhárom összekapcsolási feltétel fontos. Ez a belső összekapcsolás csak a kifejezéssel rendelkező indexelemeket adja vissza.

## **6. Index méretének meghatározása Hagyományos, nem particionált index esetén:**
```
SELECT i.index_name, s.bytes
FROM dba_indexes i, dba_segments s
WHERE i.owner = s.owner
AND i.index_name = s.segment_name
AND i.table_owner = 'NIKOVITS'
AND i.table_name = 'EMP'
AND s.segment_type = 'INDEX';
```

## **Újrafelhasználható megoldási minta – particionált tábla mérete**
```SELECT owner, segment_name, SUM(bytes)
FROM dba_segments
WHERE segment_type IN (
    'TABLE PARTITION',
    'TABLE SUBPARTITION'
)
GROUP BY owner, segment_name;

-- Az órai anyag rövidebb megoldása ugyanerre:
WHERE segment_type LIKE 'TABLE%PARTITION'
```