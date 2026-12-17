# Oracle SQL and PL/SQL – az összes feladat megoldása, magyarázattal

Az alábbi megoldások az Oracle adatszótárának nézeteit (`USER_`, `ALL_`, `DBA_`), az SQL-lekérdezéseket, valamint a PL/SQL eljárásokat és függvényeket mutatják be.

A lekérdezéseket a megadott feladatok sorrendjében oldom meg. A legtöbb esetben a `DBA_OBJECTS`, `DBA_TABLES` és `DBA_TAB_COLUMNS` nézetekkel dolgozunk. Ezek teljes körű használatához megfelelő jogosultság szükséges; ha nincs ilyen jogosultságod, bizonyos feladatokhoz az `ALL_OBJECTS`, `ALL_TABLES` és `ALL_TAB_COLUMNS` nézetek használhatók, de ezek csak az elérhető objektumokat mutatják.

## Kötelező feladat – a `GYAK01` tábla létrehozása

A feladatot mindkét adatbázisban külön-külön végre kell hajtani: `ullman` és `aramis`.

sql
```
CREATE TABLE GYAK01 AS
SELECT table_name
FROM all_tables
WHERE owner = 'NIKOVITS'
  AND table_name LIKE '%B%';
```

Magyarázat:

- A `CREATE TABLE ... AS SELECT` létrehozza a táblát, és a lekérdezés eredményét be is másolja.
- Az `ALL_TABLES` az aktuális felhasználó számára elérhető táblákat tartalmazza.
- Az `OWNER = 'NIKOVITS'` a `NIKOVITS` felhasználó tábláira szűr.
- A `LIKE '%B%'` azokat a táblaneveket választja ki, amelyekben bárhol szerepel a `B` betű.
- A `GYAK01` egyetlen oszlopot kap: `TABLE_NAME`.

A művelet csak akkor működik, ha az aktuális felhasználónak van joga a `NIKOVITS` tábláinak megtekintésére, és jogosult táblát létrehozni a saját sémájában.

Ellenőrzés:

sql
```
SELECT * FROM GYAK01;
```

Ha a táblát már korábban létrehoztad, a `CREATE TABLE` újrafuttatása hibát ad. Ilyenkor – ha szabad törölni az előző példányt – először futtasd a `DROP TABLE GYAK01;` utasítást.

# 1. feladat – a `DUAL` és az `ALL_TABLES`

## 1/a. A `DUAL` tulajdonosa

sql
```
SELECT owner, object_name
FROM all_objects
WHERE object_name = 'DUAL';
```

Magyarázat: az `ALL_OBJECTS` megmutatja az elérhető objektumok tulajdonosát és nevét. A hagyományos Oracle-környezetben a `DUAL` tulajdonosa `SYS`, de a pontos eredményt a saját adatbázisodban ellenőrizd.

A következő utasítás:

sql
```
SELECT SYSDATE FROM dual;
```

az aktuális adatbázis-szerver dátumát adja vissza. A `DUAL` egy speciális, egysoros Oracle-tábla.

## 1/b. Az `ALL_TABLES` tulajdonosa és típusa

sql
```
SELECT owner, object_name, object_type
FROM all_objects
WHERE object_name = 'ALL_TABLES';
```

Magyarázat: az `ALL_TABLES` nem egy általad létrehozott hagyományos tábla, hanem egy adatszótár-nézet. Az Oracle szokásos telepítésében a tulajdonosa `SYS`, az objektum típusa pedig `VIEW`.

A `USER_TABLES` csak a saját sémádban lévő táblákat mutatja. Az `ALL_TABLES` ezzel szemben azokat a táblákat sorolja fel, amelyekhez a felhasználónak hozzáférése van.

# 2. feladat – `ALL_TABLES`, `DBA_TABLES` és a szinonimák

## 2/a. A két nézetben szereplő táblák száma

sql
```
SELECT COUNT(*) FROM all_tables;

SELECT COUNT(*) FROM dba_tables;
```

Miért lehet különböző a két eredmény?

- Az `ALL_TABLES` azokat a táblákat tartalmazza, amelyekhez az aktuális felhasználó hozzáfér.
- A `DBA_TABLES` az adatbázis összes sémájának tábláit sorolja fel, ezért általában több sort tartalmaz.
- A `DBA_TABLES` eléréséhez megfelelő jogosultság szükséges. Jogosultság nélkül a lekérdezés `ORA-00942` vagy más jogosultsággal kapcsolatos hibát adhat.

## 2/b. A `DBA_TABLES` és a `DUAL` szinonimáinak tulajdonosa

sql
```
SELECT owner, object_name, object_type
FROM all_objects
WHERE object_type = 'SYNONYM'
  AND object_name IN ('DBA_TABLES', 'DUAL')
ORDER BY object_name, owner;
```

Magyarázat: a szinonima egy másik adatbázis-objektumra mutató alternatív név. Nem maga tárolja az adatokat.

Az Oracle szokásos konfigurációjában mindkét névhez létezik `PUBLIC` tulajdonosú nyilvános szinonima. A tényleges táblák és nézetek ettől függetlenül a saját tulajdonosuk alatt találhatók.

Például a `DBA_TABLES` szinonima a `SYS.DBA_TABLES` nézetre mutathat. A szinonima megléte azonban önmagában nem biztosít hozzáférési jogosultságot a célobjektumhoz.

# 3. feladat – Az `ORAUSER` objektumtípusai

sql
```
SELECT DISTINCT object_type
FROM dba_objects
WHERE owner = 'ORAUSER'
ORDER BY object_type;
```

Magyarázat:

- A `DBA_OBJECTS` az adatbázis objektumait sorolja fel.
- Az `OWNER = 'ORAUSER'` az adott felhasználóhoz tartozó objektumokra szűr.
- A `DISTINCT` megszünteti az ismétlődéseket, így minden objektumtípus csak egyszer jelenik meg.

Például az eredményben szerepelhet `TABLE`, `VIEW`, `INDEX`, `SEQUENCE`, `TRIGGER` vagy `SYNONYM`, attól függően, hogy az adott séma mit tartalmaz.

Ha nincs `DBA_OBJECTS`-jogosultságod, a `DBA_OBJECTS` helyett próbáld meg az `ALL_OBJECTS` nézetet használni.

# 4. feladat – Hány különböző objektumtípus van az adatbázisban?

sql
```
SELECT COUNT(DISTINCT object_type) AS darab
FROM dba_objects;
```

Magyarázat: először a `DISTINCT` kiválasztja az előforduló különböző típusokat, majd a `COUNT` megszámolja ezeket.

Fontos, hogy nem az objektumok számát, hanem az objektumtípusok számát keressük.

# 5. feladat – Az összes objektumtípus felsorolása

sql
```
SELECT DISTINCT object_type
FROM dba_objects
ORDER BY object_type;
```

Magyarázat: ugyanazt a különböző típusokat kiválasztó logikát használjuk, mint a 4. feladatban, de most nem számoljuk meg őket, hanem kiírjuk a neveiket.

Példák lehetséges objektumtípusokra: `CLUSTER`, `FUNCTION`, `INDEX`, `PACKAGE`, `PROCEDURE`, `SEQUENCE`, `SYNONYM`, `TABLE`, `TRIGGER`, `VIEW`. A pontos lista az Oracle-verziótól és az adatbázis tartalmától is függ.

# 6. feladat – Kiknek van több mint 10 különböző objektumtípusuk?

sql
```
SELECT owner
FROM dba_objects
GROUP BY owner
HAVING COUNT(DISTINCT object_type) > 10
ORDER BY owner;
```

Magyarázat:

- A `GROUP BY owner` tulajdonosonként csoportosít.
- A `COUNT(DISTINCT object_type)` megszámolja az egyes tulajdonosok különböző objektumtípusait.
- A `HAVING` a csoportosítás utáni feltételt adja meg.
- A `> 10` azt jelenti, hogy legalább 11 különböző objektumtípusnak kell előfordulnia.

Azért `HAVING`-et használunk `WHERE` helyett, mert egy összesített értékre szűrünk.

# 7. feladat – Kiknek van triggerük és nézetük is?

sql
```
SELECT owner
FROM dba_objects
GROUP BY owner
HAVING SUM(CASE WHEN object_type = 'TRIGGER'
                THEN 1 ELSE 0 END) > 0
   AND SUM(CASE WHEN object_type = 'VIEW'
                THEN 1 ELSE 0 END) > 0
ORDER BY owner;
```

Magyarázat: minden tulajdonoshoz két feltételt vizsgálunk:

1. Legalább egy `TRIGGER` objektummal rendelkezik.
2. Legalább egy `VIEW` objektummal rendelkezik.

A két feltételt az `AND` kapcsolja össze, így csak azok a tulajdonosok jelennek meg, akik mindkettőnek megfelelnek.

Az objektumtípusoknál a nagybetűs `'TRIGGER'` és `'VIEW'` értékeket használjuk, mert az Oracle az objektumtípusokat ilyen formában tárolja az adatszótárban.

# 8. feladat – Kiknek van nézetük, de nincs triggerük?

sql
```
SELECT owner
FROM dba_objects
GROUP BY owner
HAVING SUM(CASE WHEN object_type = 'VIEW'
                THEN 1 ELSE 0 END) > 0
   AND SUM(CASE WHEN object_type = 'TRIGGER'
                THEN 1 ELSE 0 END) = 0
ORDER BY owner;
```

Magyarázat: az előző feladat logikáját fordítjuk meg:

- Legalább egy nézet szükséges.
- Egyetlen trigger sem lehet az adott tulajdonoshoz rendelve.

A `SUM(CASE ...)` kifejezéssel megszámoljuk a megfelelő típusú objektumokat. Ha nincs trigger, az összeg nulla lesz.

# 9. feladat – Több mint `n` tábla, de legfeljebb `m` index

Például legyen $n=20$, $m=15$.

sql
```
SELECT owner
FROM dba_objects
GROUP BY owner
HAVING SUM(CASE WHEN object_type = 'TABLE'
                THEN 1 ELSE 0 END) > 20
   AND SUM(CASE WHEN object_type = 'INDEX'
                THEN 1 ELSE 0 END) <= 15
ORDER BY owner;
```

Magyarázat:

- A táblák száma szigorúan nagyobb 20-nál, tehát legalább 21.
- Az indexek száma legfeljebb 15, tehát a 15 is elfogadható.
- Mindkét feltételnek egyszerre kell teljesülnie.

A feladatban szereplő `n` és `m` értékeket tetszőlegesen módosíthatod. Ha kevés vagy túl sok sort kapsz, próbálkozz más küszöbértékekkel.

Fontos: itt a `DBA_OBJECTS` objektumtípus szerint számol. Ha kifejezetten a táblák és indexek adatszótári sorait szeretnéd külön vizsgálni, használhatod a `DBA_TABLES` és `DBA_INDEXES` nézeteket is.

# 10–12. feladat – Fizikai tárolást igénylő objektumtípusok

Ezeknél a feladatoknál a `DATA_OBJECT_ID` oszlopot vizsgáljuk a `DBA_OBJECTS` nézetben.

A `DATA_OBJECT_ID` az objektum adatszegmenséhez kapcsolódó azonosító. Ha értéke nem `NULL`, az objektumhoz tartozik ilyen adatszegmens. Az értelmezés azonban nem teljesen azonos azzal, hogy az objektum biztosan önálló, nem partícionált tárolással rendelkezik.

## 10. feladat – Objektumtípusok, amelyekhez van adatszegmens

sql
```
SELECT DISTINCT object_type
FROM dba_objects
WHERE data_object_id IS NOT NULL
ORDER BY object_type;
```

Magyarázat: a `IS NOT NULL` feltétellel azokat az objektumokat választjuk ki, amelyeknek van `DATA_OBJECT_ID` értékük. A `DISTINCT` minden ilyen objektumtípust csak egyszer jelenít meg.

Ilyenek között szerepelhetnek például bizonyos `TABLE` és `INDEX` objektumok.

## 11. feladat – Objektumtípusok, amelyekhez nincs adatszegmens

sql
```
SELECT DISTINCT object_type
FROM dba_objects
WHERE data_object_id IS NULL
ORDER BY object_type;
```

Magyarázat: most azokat az objektumokat keressük, amelyekhez nem tartozik `DATA_OBJECT_ID`.

Például a nézetek és szinonimák általában nem rendelkeznek saját adatszegmenssel, mivel a nézet definícióját, illetve a szinonima hivatkozását tárolják az adatszótárban.

A 10. és 11. feladat eredménye nem feltétlenül lesz egymás komplementere objektumtípusok szintjén: ugyanazon típus különböző példányai eltérően viselkedhetnek.

## 12. feladat – A két halmaz metszete

sql
```
SELECT DISTINCT object_type
FROM dba_objects
WHERE data_object_id IS NOT NULL

INTERSECT

SELECT DISTINCT object_type
FROM dba_objects
WHERE data_object_id IS NULL

ORDER BY object_type;
```

Magyarázat: az `INTERSECT` két lekérdezés közös sorait adja vissza.

A keresett típusokból tehát van legalább egy olyan objektum, amely rendelkezik `DATA_OBJECT_ID` értékkel, és legalább egy olyan is, amelyik nem.

Ez például partícionált objektumoknál, speciális tárolási helyzeteknél vagy az objektumok eltérő állapotainál fordulhat elő. A tényleges eredmény az adatbázis tartalmától függ.

# 13–17. feladat – Táblák és oszlopaik (`DBA_TAB_COLUMNS`)

A `DBA_TAB_COLUMNS` nézet az adatbázis tábláinak és nézeteinek oszlopairól tartalmaz információkat. Többek között az oszlop nevét, sorszámát és adattípusát.

## 13. feladat – Hány oszlopa van a `NIKOVITS.EMP` táblának?

sql
```
SELECT COUNT(*) AS darab
FROM dba_tab_columns
WHERE owner = 'NIKOVITS'
  AND table_name = 'EMP';
```

Magyarázat: minden oszlophoz egy sor tartozik a `DBA_TAB_COLUMNS` nézetben. Ezért elegendő megszámolni a `NIKOVITS.EMP` oszlopaihoz tartozó sorokat.

A táblanév és a tulajdonos nevét nagybetűsen adjuk meg, mivel az Oracle a nem idézőjelezett azonosítókat alapértelmezés szerint nagybetűsen tárolja.

## 14. feladat – Milyen típusú a `NIKOVITS.EMP` tábla 6. oszlopa?

sql
```
SELECT data_type
FROM dba_tab_columns
WHERE owner = 'NIKOVITS'
  AND table_name = 'EMP'
  AND column_id = 6;
```

Magyarázat: a `COLUMN_ID` az oszlop sorszámát jelöli. A `DATA_TYPE` pedig az adattípus nevét adja vissza, például `VARCHAR2`, `NUMBER` vagy `DATE`.

A szokásos SCOTT-féle EMP táblában a hatodik oszlop a `HIREDATE`, amelynek típusa `DATE`. Ha a tananyagban használt EMP tábla eltér ettől, a lekérdezés a tényleges adattípust adja vissza.

## 15. feladat – Táblák, amelyeknek van `Z` betűvel kezdődő oszlopuk

sql
```
SELECT DISTINCT owner, table_name
FROM dba_tab_columns
WHERE column_name LIKE 'Z%'
ORDER BY owner, table_name;
```

Magyarázat:

- A `LIKE 'Z%'` azt jelenti, hogy az oszlop neve `Z` betűvel kezdődik.
- A `%` nulla vagy több tetszőleges karaktert helyettesít.
- A `DISTINCT` miatt egy tábla csak egyszer jelenik meg akkor is, ha több `Z`-vel kezdődő oszlopa van.

Az oszlopnév az adatszótárban általában nagybetűs, ezért elegendő a `Z%` feltétel.

## 16. feladat – Legalább 8 darab `DATE` típusú oszloppal rendelkező táblák

sql
```
SELECT owner, table_name
FROM dba_tab_columns
GROUP BY owner, table_name
HAVING SUM(CASE WHEN data_type = 'DATE'
                THEN 1 ELSE 0 END) >= 8
ORDER BY owner, table_name;
```

Magyarázat:

- A `GROUP BY owner, table_name` táblánként csoportosítja az oszlopokat.
- A `CASE` minden `DATE` típusú oszlopra 1-et, minden másra 0-t ad.
- A `SUM` összeszámolja a dátum típusú oszlopokat.
- A `HAVING ... >= 8` csak azokat a táblákat tartja meg, amelyeknek legalább nyolc ilyen oszlopuk van.

Azért használunk `HAVING`-et, mert a feltétel a csoportosítás után számított értékre vonatkozik.

## 17. feladat – Az 1. és 4. oszlop is `VARCHAR2` típusú

sql
```
SELECT owner, table_name
FROM dba_tab_columns
GROUP BY owner, table_name
HAVING SUM(
         CASE
           WHEN column_id = 1 AND data_type = 'VARCHAR2'
           THEN 1 ELSE 0
         END
       ) = 1
   AND SUM(
         CASE
           WHEN column_id = 4 AND data_type = 'VARCHAR2'
           THEN 1 ELSE 0
         END
       ) = 1
ORDER BY owner, table_name;
```

Magyarázat: a két feltételt külön-külön ellenőrizzük minden táblára:

- Az 1. oszlop típusa `VARCHAR2`.
- A 4. oszlop típusa szintén `VARCHAR2`.

A két feltétel közötti `AND` miatt mindkettőnek teljesülnie kell. Az oszlop hosszát nem vizsgáljuk, ezért például a `VARCHAR2(10)` és a `VARCHAR2(100)` egyaránt megfelel.

# 18. feladat – PL/SQL eljárás, amely kiírja a megadott karakterrel kezdődő táblák nevét

A feladat szerint a procedúra egy karakterláncot kap paraméterként, és kiírja azoknak a tábláknak a nevét és tulajdonosát, amelyek neve ezzel a karakterlánccal kezdődik. A paraméter kis- és nagybetűs változatát egyaránt kezelnie kell.

## Megoldás

sql
```

CREATE OR REPLACE PROCEDURE table_print(p_kar VARCHAR2)
IS
BEGIN
    FOR rec IN (
        SELECT owner, table_name
        FROM dba_tables
        WHERE UPPER(table_name) LIKE UPPER(p_kar) || '%'
        ORDER BY owner, table_name
    )
    LOOP
        DBMS_OUTPUT.PUT_LINE(
            rec.owner || '.' || rec.table_name
        );
    END LOOP;
END;
/
```

## A megoldás magyarázata

1. A `CREATE OR REPLACE PROCEDURE` létrehozza az eljárást, illetve lecseréli a már létező, azonos nevű eljárást.
2. A `p_kar VARCHAR2` a bemeneti paraméter.
3. A `FOR rec IN (...) LOOP` automatikusan végigjárja a lekérdezés eredményének sorait.
4. Az `UPPER(table_name)` és az `UPPER(p_kar)` biztosítja, hogy a kis- és nagybetűs eltérések ne számítsanak.
5. A `|| '%'` a paraméterhez hozzáfűzi a helyettesítő karaktert, így például a `Z` paraméter a `Z` betűvel kezdődő neveket találja meg.
6. A `DBMS_OUTPUT.PUT_LINE` kiírja a tulajdonost és a tábla nevét.

Futtatás:

sql
```
SET SERVEROUTPUT ON;

EXECUTE table_print('Z');
```

Kisbetűs paraméterrel is működik:

sql
```
EXECUTE table_print('z');
```

Ha csak a saját felhasználó számára elérhető táblákra van jogosultságod, és a `DBA_TABLES` nézet nem érhető el, a `DBA_TABLES` helyett használd az `ALL_TABLES` nézetet. Ekkor természetesen csak az elérhető táblák jelennek meg.

# 19. feladat – PL/SQL függvény: az első megfelelő tábla vagy nézet

A függvény paramétere egy felhasználónév. Az adott felhasználó táblái és nézetei közül azt keressük, amelyik:

- rendelkezik legalább egy `DATE` típusú oszloppal;
- egyetlen `NUMBER` típusú oszlopa sincs;
- a megfelelő objektumok közül ábécérendben az első.

Emellett minimális hibakezelést is megvalósítunk: külön üzenetet adunk nem létező felhasználó és megfelelő tábla vagy nézet hiánya esetén.

## Megoldás

sql
```

CREATE OR REPLACE FUNCTION first_tab_view(
    p_owner VARCHAR2
)
RETURN VARCHAR2
IS
    v_owner VARCHAR2(128);
    v_count NUMBER;
    v_name  VARCHAR2(128);
BEGIN
    v_owner := UPPER(TRIM(p_owner));

    -- Létezik-e a felhasználó?
    SELECT COUNT(*)
    INTO v_count
    FROM dba_users
    WHERE username = v_owner;

    IF v_count = 0 THEN
        RETURN 'non-existing user';
    END IF;

    -- Az első megfelelő tábla vagy nézet keresése
    BEGIN
        SELECT object_name
        INTO v_name
        FROM (
            SELECT c.table_name AS object_name
            FROM dba_tab_columns c
            JOIN dba_objects o
              ON o.owner = c.owner
             AND o.object_name = c.table_name
            WHERE c.owner = v_owner
              AND o.object_type IN ('TABLE', 'VIEW')
            GROUP BY c.table_name
            HAVING SUM(
                       CASE
                           WHEN c.data_type = 'DATE'
                           THEN 1 ELSE 0
                       END
                   ) > 0
               AND SUM(
                       CASE
                           WHEN c.data_type = 'NUMBER'
                           THEN 1 ELSE 0
                       END
                   ) = 0
            ORDER BY c.table_name
        )
        WHERE ROWNUM = 1;

        RETURN v_name;

    EXCEPTION
        WHEN NO_DATA_FOUND THEN
            RETURN 'no such table or view';
    END;
END;
/
```

## A megoldás magyarázata

### 1. A felhasználónév normalizálása

sql
```
v_owner := UPPER(TRIM(p_owner));
```

A `TRIM` eltávolítja a karakterlánc elején és végén lévő szóközöket, az `UPPER` pedig nagybetűssé alakítja a felhasználónevet. Így a `nikovits` és a `NIKOVITS` paraméter ugyanazt jelenti.

### 2. A felhasználó létezésének ellenőrzése

sql
```
SELECT COUNT(*)
INTO v_count
FROM dba_users
WHERE username = v_owner;
```

A `DBA_USERS` az adatbázis felhasználóit tartalmazza. Ha nincs találat, a függvény visszaadja a `non-existing user` szöveget.

### 3. A megfelelő objektumok kiválasztása

sql
```
o.object_type IN ('TABLE', 'VIEW')
```

Ez kizárja például az indexeket, szinonimákat és szekvenciákat. Csak táblákat és nézeteket vizsgálunk.

A `DBA_TAB_COLUMNS` nézetből összeszámoljuk a két fontos adattípus előfordulását:

- Legalább egy `DATE` típusú oszlop szükséges.
- A `NUMBER` típusú oszlopok száma pontosan nulla kell legyen.

Ezért használjuk a következő feltételeket:

sql
```
HAVING SUM(
           CASE WHEN c.data_type = 'DATE'
                THEN 1 ELSE 0 END
       ) > 0
   AND SUM(
           CASE WHEN c.data_type = 'NUMBER'
                THEN 1 ELSE 0 END
       ) = 0
```

### 4. Az első név kiválasztása

sql
```
ORDER BY c.table_name
```

A nevek ábécérendbe kerülnek. A külső lekérdezés `ROWNUM = 1` feltétele csak az első sort adja vissza.

A `NO_DATA_FOUND` kivétel akkor következik be, ha létezik a felhasználó, de egyetlen tábla vagy nézet sem felel meg a feltételeknek. Ilyenkor a függvény a `no such table or view` üzenetet adja vissza.

## Futtatás

sql
```
SELECT first_tab_view('nikovits') FROM dual;

SELECT first_tab_view('bubu') FROM dual;
```

Ha a `NIKOVITS` felhasználó létezik, a függvény a megfelelő objektumok közül az első nevét adja vissza. Ha a `BUBU` felhasználó nem létezik, akkor `non-existing user` lesz az eredmény.

Jogosultsági megjegyzés: a fenti függvény létrehozásához és futtatásához megfelelő hozzáférés kell a `DBA_USERS`, `DBA_TAB_COLUMNS` és `DBA_OBJECTS` nézetekhez. A `DBA_` nézetekhez szükséges jogosultságot a rendszergazdától kell kérni; a saját sémádra korlátozott megoldás nem képes minden felhasználót ellenőrizni.

# Példa – tábla, szekvencia és trigger működése

A példa célja annak megértése, hogyan működik együtt az Oracle-ben a tábla, a szekvencia és a `BEFORE INSERT` trigger.

## 1. A tábla létrehozása

sql
```
CREATE TABLE test1 (
    col1 INTEGER PRIMARY KEY,
    col2 VARCHAR2(20)
);
```

- A `col1` egész szám típusú elsődleges kulcs, tehát nem lehet `NULL`, és nem lehet két azonos értéke.
- A `col2` legfeljebb 20 karakteres szöveget tárol.

## 2. A szekvencia létrehozása

sql
```
CREATE SEQUENCE seq1
MINVALUE 1
MAXVALUE 100
INCREMENT BY 5
START WITH 50
CYCLE;
```

A szekvencia értékei:

- Kezdőérték: `50`.
- Növekmény: `5`.
- Maximális érték: `100`.
- Ha a következő növelés túllépné a maximumot, a `CYCLE` miatt a szekvencia visszatér a minimumhoz, vagyis `1`-hez.

Az első értékek tehát:

`50, 55, 60, 65, 70, 75, 80, 85, 90, 95, 100, 1, 6, 11, ...`

## 3. A trigger létrehozása

sql
```
CREATE OR REPLACE TRIGGER test1_bir
BEFORE INSERT ON test1
FOR EACH ROW
WHEN (new.col1 IS NULL)
BEGIN
    :new.col1 := seq1.NEXTVAL;
END;
/
```

Mit csinál a trigger?

- A `BEFORE INSERT` azt jelenti, hogy beszúrás előtt fut le.
- A `FOR EACH ROW` miatt minden beszúrt sorra külön lefut.
- A `WHEN (new.col1 IS NULL)` feltétel miatt csak akkor módosítja a sort, ha a `col1` értéke `NULL`.
- A `seq1.NEXTVAL` lekéri a szekvencia következő értékét.
- A `:new.col1` az éppen beszúrandó sor `col1` mezőjét jelöli.

## 4. A beszúrások végrehajtása

sql
```
BEGIN
    FOR i IN 1..14 LOOP
        INSERT INTO test1
        VALUES (
            NULL,
            'trigger' || TO_CHAR(i, 'FM09')
        );
    END LOOP;

    INSERT INTO test1
    VALUES (seq1.CURRVAL + 1, 'sequence + 1');

    COMMIT;
END;
/
```

Az első 14 beszúrásnál a `col1` értéke `NULL`, ezért a trigger tölti ki a szekvencia következő értékével.

A 14 szekvenciaérték:

| Beszúrás | `col1` értéke | `col2` értéke |
| --- | --- | --- |
| 1 | 50 | trigger01 |
| 2 | 55 | trigger02 |
| 3 | 60 | trigger03 |
| 4 | 65 | trigger04 |
| 5 | 70 | trigger05 |
| 6 | 75 | trigger06 |
| 7 | 80 | trigger07 |
| 8 | 85 | trigger08 |
| 9 | 90 | trigger09 |
| 10 | 95 | trigger10 |
| 11 | 100 | trigger11 |
| 12 | 1 | trigger12 |
| 13 | 6 | trigger13 |
| 14 | 11 | trigger14 |

A 14. beszúrás után a `seq1.CURRVAL` értéke `11`, ezért a következő beszúrás:

sql
```
INSERT INTO test1
VALUES (seq1.CURRVAL + 1, 'sequence + 1');
```

a `col1 = 12` értéket szúrja be.

A trigger ennél a sornál nem írja felül a `col1` értékét, mivel az nem `NULL`. A szekvencia aktuális értéke továbbra is `11` marad, mert a `CURRVAL` nem lépteti a szekvenciát.

## 5. Az eredmény lekérdezése

sql
```
SELECT *
FROM test1
ORDER BY col2;
```

A `col2` szerinti rendezés lexikografikus, azaz szöveges sorrend. A várható eredmény:

| `COL1` | `COL2` |
| --- | --- |
| 50 | trigger01 |
| 55 | trigger02 |
| 60 | trigger03 |
| 65 | trigger04 |
| 70 | trigger05 |
| 75 | trigger06 |
| 80 | trigger07 |
| 85 | trigger08 |
| 90 | trigger09 |
| 95 | trigger10 |
| 100 | trigger11 |
| 1 | trigger12 |
| 6 | trigger13 |
| 11 | trigger14 |
| 12 | sequence + 1 |

A `trigger01`–`trigger14` sorok a trigger segítségével kaptak értéket. A `sequence + 1` sor viszont közvetlenül a `seq1.CURRVAL + 1` kifejezést használta.

## 6. Az objektumok törlése

sql
```
DROP TABLE test1;

DROP SEQUENCE seq1;
```

A tábla törlése a hozzá tartozó triggert is törli. A szekvencia viszont önálló adatbázis-objektum, ezért külön kell törölni.

## Fontos összefoglaló – mire érdemes emlékezni?

| Fogalom | Mire való? |
| --- | --- |
| `USER_...` | A saját séma objektumairól ad információt. |
| `ALL_...` | Az aktuális felhasználó számára elérhető objektumokat mutatja. |
| `DBA_...` | Az adatbázis objektumairól ad átfogó képet, megfelelő jogosultsággal. |
| `DBA_OBJECTS` | Objektumok neve, tulajdonosa és típusa. |
| `DBA_TAB_COLUMNS` | Táblák és nézetek oszlopai, adattípusai és sorszámai. |
| `GROUP BY` | Sorok csoportosítása, például tulajdonosonként. |
| `HAVING` | Feltétel megadása az összesített csoportokra. |
| `COUNT(DISTINCT ...)` | Különböző értékek megszámlálása. |
| `INTERSECT` | Két lekérdezés közös sorainak meghatározása. |
| `NEXTVAL` | A szekvencia következő értékét kéri le. |
| `CURRVAL` | Az adott munkamenetben legutóbb lekért szekvenciaértéket adja vissza. |
| `DBMS_OUTPUT.PUT_LINE` | Szöveg kiírása PL/SQL-ből. |

Gyakorlati tipp: a 3–17. feladatok eredménye függ az adatbázis tartalmától és a jogosultságoktól. Ha egy `DBA_` nézet nem érhető el, először ellenőrizd, hogy a gyakorlatvezető biztosított-e megfelelő jogosultságot; ne tekintsd automatikusan hibásnak az SQL-megoldást.