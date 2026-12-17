## 5. feladat (10 pont)
### Adjuk meg a NIKOVITS felhasználó index szervezett tábláinak a nevét, a táblára létrehozott indexek nevét (a nem elsődleges indexeket is) és az indexek méretét bájtban. (Táblanév, Indexnév, Méret)
Megadható lekérdezéssel is vagy procedúra megírásával is.
------------------------------------------------------------------------
```
SELECT i.table_name, i.index_name, NVL(SUM(s.bytes), 0) meret
FROM dba_indexes i LEFT JOIN dba_segments s ON 
        i.owner = s.owner
    AND i.index_name = s.segment_name
    AND s.segment_type IN ('INDEX', 'INDEX PARTITION', 'INDEX SUBPARTITION', 'LOBINDEX')
WHERE i.table_owner = 'NIKOVITS'
  AND i.table_name IN (
      SELECT table_name
      FROM dba_tables
      WHERE owner = 'NIKOVITS'
      AND iot_type = 'IOT'
  )
GROUP BY i.table_name, i.owner, i.index_name
ORDER BY i.table_name, i.index_name;
```
========================================================================

## 6. feladat (10 pont)
Írjunk meg egy PL/SQL függvényt, amelyik egy karakterláncban visszaadja a NIKOVITS felhasználó olyan
nem partícionált tábláinak nevét (ábécé sorrendben, vesszővel elválasztva), amelyek több adatfájlban 
is foglalnak helyet és a táblának van DATE típusú oszlopa.
------------------------------------------------------------------------
```
CREATE OR REPLACE FUNCTION nt_tabs RETURN VARCHAR2 IS

  CURSOR curs1 IS
    SELECT table_name
    FROM dba_tables
    WHERE owner = 'NIKOVITS'
    AND partitioned = 'NO'

    AND table_name IN (
        SELECT segment_name
        FROM dba_extents
        WHERE owner = 'NIKOVITS'
        AND segment_type = 'TABLE'
        GROUP BY segment_name
        HAVING COUNT(DISTINCT file_id) > 1
    )

    AND table_name IN (
        SELECT table_name
        FROM dba_tab_columns
        WHERE owner = 'NIKOVITS'
        AND data_type = 'DATE'
    )

    ORDER BY table_name;

  ret_val VARCHAR2(4000);

BEGIN
  FOR rec IN curs1 LOOP
    IF ret_val IS NULL THEN
      ret_val := rec.table_name;
    ELSE
      ret_val := ret_val || ',' || rec.table_name;
    END IF;
  END LOOP;

  RETURN ret_val;
END;
/
```

```
CREATE OR REPLACE FUNCTION nt_tabs RETURN VARCHAR2 IS

  CURSOR curs1 IS
    SELECT segment_name
    FROM dba_extents
    WHERE owner = 'NIKOVITS'
    AND segment_type = 'TABLE'
    GROUP BY segment_name
    HAVING COUNT(DISTINCT file_id) > 1

    INTERSECT

    SELECT table_name
    FROM dba_tab_columns
    WHERE owner = 'NIKOVITS'
    AND data_type = 'DATE'

    INTERSECT

    SELECT table_name
    FROM dba_tables
    WHERE owner = 'NIKOVITS'
    AND partitioned = 'NO'

    ORDER BY 1;

  ret_val VARCHAR2(32767);

BEGIN
  FOR rec IN curs1 LOOP

    IF ret_val IS NULL THEN
      ret_val := rec.segment_name;
    ELSE
      ret_val := ret_val || ',' || rec.segment_name;
    END IF;

  END LOOP;

  RETURN ret_val;
END;
/

Futtassa az alábbi utasítást és küldje el az eredményt is:
SELECT nt_tabs() from dual;

Ellenőrzési lehetőség:
set serveroutput on
EXECUTE check_plsql('nt_tabs()');
```
========================================================================

## 7. feladat (10 pont)
### Írjunk meg egy PL/SQL procedúrát, amelyik kiírja, hogy a NIKOVITS.CUSTOMERS táblának melyek azok az adatblokkjai, amelyekben több, mint 40 sor van. 
### Output: File_id; Blokk_szám; Sorok_száma; oszloponként rendezve, soronként kiírva, adatok után pontosvessző, pl. 7;197;41;
```
CREATE OR REPLACE PROCEDURE gt_40 IS

  CURSOR curs1 IS
    SELECT dbms_rowid.rowid_relative_fno(ROWID) fajl,
           dbms_rowid.rowid_block_number(ROWID) blokk,
           COUNT(*) darab
    FROM nikovits.customers
    GROUP BY dbms_rowid.rowid_relative_fno(ROWID),
             dbms_rowid.rowid_block_number(ROWID)
    HAVING COUNT(*) > 40
    ORDER BY fajl, blokk, darab;

BEGIN
  FOR rec IN curs1 LOOP

    dbms_output.put_line(
        rec.fajl || ';' ||
        rec.blokk || ';' ||
        rec.darab || ';'
    );

  END LOOP;
END;
/

Futtassa az alábbi utasításokat és küldje el az eredményt is:
set serveroutput on
EXECUTE gt_40();

Ellenőrzési lehetőség:
EXECUTE check_plsql('gt_40()');
```
