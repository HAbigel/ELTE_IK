## 5. feladat (10 pont)
### Adjuk meg a NIKOVITS felhasználó tulajdonában levő index clusterek nevét és méretét bájtban. (Név, Méret)
```
SELECT c.cluster_name, s.bytes meret
FROM dba_clusters c, dba_segments s
WHERE c.owner = 'NIKOVITS'
AND c.cluster_type = 'INDEX'
AND c.owner = s.owner
AND c.cluster_name = s.segment_name
AND s.segment_type = 'CLUSTER';
```

------------------------------------------------------------------------

## 6. feladat (10 pont)
### Írjunk meg egy PL/SQL függvényt, amelyik egy karakterláncban visszaadja a NIKOVITS felhasználó olyan tábláinaknevét (ábécé sorrendben, vesszővel elválasztva), amelyeknek a 2. és 5. oszlopa ugyanolyan típusú. A hossz és pontosság nem számít, az alaptípus legyen azonos. Csak táblákat adjon vissza, nézeteket ne!
```
CREATE OR REPLACE FUNCTION tab_2_5 RETURN VARCHAR2 IS

  CURSOR curs1 IS
    SELECT t.table_name
    FROM dba_tables t, dba_tab_columns c1, dba_tab_columns c2
    WHERE t.owner = 'NIKOVITS'

    AND t.owner = c1.owner
    AND t.table_name = c1.table_name

    AND t.owner = c2.owner
    AND t.table_name = c2.table_name

    AND c1.column_id = 2
    AND c2.column_id = 5
    AND c1.data_type = c2.data_type

    ORDER BY t.table_name;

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

Futtassa az alábbi utasítást és küldje el az eredményt is:
SELECT tab_2_5() from dual;

Ellenőrzési lehetőség:
set serveroutput on
EXECUTE check_plsql('tab_2_5()');

------------------------------------------------------------------------

## 7. feladat (10 pont)
### Írjunk meg egy PL/SQL procedúrát, amelyik kiírja, hogy a NIKOVITS.CUSTOMERS táblának átlagosan hány sora van egy blokkban, vagyis a (sorok száma)/(nemüres blokkok száma) értéket két tizedesre kerekítve. (formátum: 99.99)
```
CREATE OR REPLACE PROCEDURE bl_factor IS

  v_rows NUMBER;
  v_blocks NUMBER;

BEGIN

  SELECT COUNT(*) INTO v_rows
  FROM nikovits.customers;

  SELECT COUNT(*) INTO v_blocks
  FROM (
    SELECT DISTINCT
        dbms_rowid.rowid_relative_fno(ROWID),
        dbms_rowid.rowid_block_number(ROWID)
    FROM nikovits.customers
  );

  dbms_output.put_line(
    TO_CHAR(ROUND(v_rows / v_blocks, 2), 'FM999999990.00')
  );

END;
/
```

```
CREATE OR REPLACE PROCEDURE bl_factor IS

  v_avg NUMBER;

BEGIN

  SELECT AVG(darab) INTO v_avg
  FROM (
    SELECT COUNT(*) darab
    FROM nikovits.customers
    GROUP BY dbms_rowid.rowid_relative_fno(ROWID),
             dbms_rowid.rowid_block_number(ROWID)
  );

  dbms_output.put_line(
    TO_CHAR(ROUND(v_avg, 2), 'FM999999990.00')
  );

END;
/
```

Futtassa az alábbi utasításokat és küldje el az eredményt is:
set serveroutput on
EXECUTE bl_factor();

Ellenőrzési lehetőség:
EXECUTE check_plsql('bl_factor()');
------------------------------------------------------------------------