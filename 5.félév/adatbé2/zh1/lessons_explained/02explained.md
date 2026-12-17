# Oracle SQL / PL/SQL – a teljes feladatsor megoldása

A megoldásokat a feladatlap sorrendjében adom meg, magyarázattal. Az eredmények egy része adatbázisfüggő, ezért az SQL-lekérdezések megmutatják, hogyan kérdezheted le a saját Oracle-környezeted tényleges adatait.

A feladatokhoz fontos tudnivalók:

- A `DBA_...` nézetekhez megfelelő jogosultság szükséges.
- A `NIKOVITS`, `ORAUSER`, `VILAG_ORSZAGAI` és `FOLYOK` objektumnevek a feladatban megadott adatbázisokra vonatkoznak.
- Ahol az adatbázis neve vagy a fájlok helye eltérhet, ott az eredményt lekérdezéssel kell ellenőrizni.
- A `DBA_SEGMENTS`, `DBA_EXTENTS`, `DBA_DATA_FILES` és `DBA_FREE_SPACE` nézetekkel dolgozó feladatoknál a méreteket byte-ban számoljuk.

## 0. Kötelező feladat – a `GYAK01` tábla mindkét adatbázisban

Az `ULLMAN` és az `ARAMIS` adatbázisban külön-külön futtasd le:

sql
```
CREATE TABLE GYAK01 AS
SELECT table_name
FROM all_tables
WHERE owner = 'NIKOVITS'
  AND table_name LIKE '%B%';
```

Ez létrehoz egy egyoszlopos táblát, amely a `NIKOVITS` felhasználó azon tábláinak nevét tartalmazza, amelyek nevében szerepel a `B` betű.

- `ALL_TABLES`: az aktuális felhasználó által elérhető táblák.
- `OWNER = 'NIKOVITS'`: csak a megadott tulajdonos táblái.
- `LIKE '%B%'`: a `B` bárhol szerepelhet a táblanévben.
- `CREATE TABLE ... AS SELECT`: létrehozza a táblát, és feltölti a lekérdezés eredményével.

Ellenőrzés:

sql
```
SELECT * FROM GYAK01;
```

Ha a tábla már létezik, előbb törölni kell, vagy más megoldást kell választani az újrafuttatáshoz.

# I. Egyéb adatbázis-objektumok

## 1. A `SZ1` szinonima feloldása

Először futtasd le:

sql
```
SELECT * FROM sz1;
```

Ezután nézd meg, milyen szinonima tartozik ehhez a névhez:

sql
```
SELECT owner,
       synonym_name,
       table_owner,
       table_name,
       db_link
FROM all_synonyms
WHERE synonym_name = 'SZ1';
```

Magyarázat:

- `OWNER`: a szinonima tulajdonosa.
- `SYNONYM_NAME`: a szinonima neve.
- `TABLE_OWNER`: a célobjektum tulajdonosa.
- `TABLE_NAME`: a célobjektum neve.
- `DB_LINK`: ha nem `NULL`, akkor a célobjektum távoli adatbázisban is lehet.

Ha a `SZ1` egy nézetre mutat, a nézet definícióját így nézheted meg:

sql
```
SELECT owner, view_name, text
FROM all_views
WHERE owner = '<TABLE_OWNER>'
  AND view_name = '<TABLE_NAME>';
```

A `<TABLE_OWNER>` és `<TABLE_NAME>` helyére az előző lekérdezés eredményét írd be.

A nézet definíciójából kiderül, hogy mely táblákat vagy más nézeteket kérdez le. Ha a nézet további nézetekre épül, azokat is fel kell oldani.

Ha a `SZ1` nem található az `ALL_SYNONYMS` nézetben, ellenőrizd a `USER_SYNONYMS` és – megfelelő jogosultsággal – a `DBA_SYNONYMS` nézetet is.

## 2. Szekvencia létrehozása és új osztályok, dolgozók felvitele

A feladat célja, hogy az osztályazonosítókat ne kézzel írjuk be, hanem szekvenciával állítsuk elő, és minden azonosító 10 többszöröse legyen.

### 2.1. A szekvencia

sql
```
CREATE SEQUENCE osztaly_seq
START WITH 10
INCREMENT BY 10
NOCYCLE;
```

A `NEXTVAL` értékei:

`10, 20, 30, 40, 50, ...`

Az `INCREMENT BY 10` biztosítja a 10-es lépésközt.

### 2.2. Három új osztály felvitele

Az alábbi példa feltételezi, hogy létezik az `OSZTALY` tábla, amelynek oszlopai `OAZON`, `ONEV` és `TELEPHELY`. Ha a tényleges oszlopnevek eltérnek, azokat módosítsd a saját táblád szerkezetének megfelelően.

sql
```
INSERT INTO osztaly (oazon, onev, telephely)
VALUES (osztaly_seq.NEXTVAL, 'OSZTALY_A', 'BUDAPEST');

INSERT INTO osztaly (oazon, onev, telephely)
VALUES (osztaly_seq.NEXTVAL, 'OSZTALY_B', 'SZEGED');

INSERT INTO osztaly (oazon, onev, telephely)
VALUES (osztaly_seq.NEXTVAL, 'OSZTALY_C', 'PECS');
```

Az azonosítókat a szekvencia állítja elő. Ha a szekvencia a 10-es értékkel indult, az új osztályok azonosítói 10, 20 és 30 lesznek.

Fontos: ha a meglévő táblában már vannak osztályok, a szekvencia kezdőértékét úgy válaszd meg, hogy ne ütközzön a már létező azonosítókkal. A szekvenciát nem szabad automatikusan 10-ről indítani, ha a 10, 20 vagy 30 már foglalt.

### 2.3. Legalább három dolgozó felvitele osztályonként

A pontos oszlopnevek és kötelező mezők az adatbázis sémájától függenek. Ha a dolgozók táblája a szokásos `DOLGOZO` séma szerint tartalmazza a `DLAZON`, `DNEV`, `BEOSZTAS`, `FONOKE`, `BELEPES`, `FIZETES`, `JUTALEK`, `OAZON` oszlopokat, például így vihetsz fel három dolgozót az új osztályok mindegyikébe:

sql
```
INSERT INTO dolgozo
    (dlazon, dnev, beosztas, belepes, fizetes, oazon)
VALUES
    (9001, 'DOLGOZO_A1', 'DOLGOZO',
     DATE '2025-01-01', 300000, 10);

INSERT INTO dolgozo
    (dlazon, dnev, beosztas, belepes, fizetes, oazon)
VALUES
    (9002, 'DOLGOZO_A2', 'DOLGOZO',
     DATE '2025-01-02', 300000, 10);

INSERT INTO dolgozo
    (dlazon, dnev, beosztas, belepes, fizetes, oazon)
VALUES
    (9003, 'DOLGOZO_A3', 'DOLGOZO',
     DATE '2025-01-03', 300000, 10);
```

A másik két osztály dolgozóinál az `OAZON` értéke 20, illetve 30 legyen, és minden dolgozó egyedi azonosítót kapjon. A `9001`–`9009` azonosítók csak példaértékek; ellenőrizd, hogy nincsenek-e már használatban.

Ha a táblában további kötelező mezők vannak, azokat is meg kell adni.

### 2.4. A 10-es osztály azonosítójának módosítása a következő generált értékre

A következő kód a szekvenciából kéri le az új azonosítót, majd módosítja az osztályt és a dolgozók hivatkozását:

sql
```
DECLARE
    v_uj_oazon NUMBER;
BEGIN
    v_uj_oazon := osztaly_seq.NEXTVAL;

    UPDATE dolgozo
    SET oazon = v_uj_oazon
    WHERE oazon = 10;

    UPDATE osztaly
    SET oazon = v_uj_oazon
    WHERE oazon = 10;

    COMMIT;
END;
/
```

Miért így?

- Az új értéket csak egyszer kérjük le a `NEXTVAL` használatával.
- Először a dolgozók hivatkozását módosítjuk, majd az osztály elsődleges kulcsát.
- Ez akkor működik, ha nincs olyan idegen kulcs vagy más korlátozás, amely az adott módosítást megtiltja, és az új azonosító még szabad.

Ha az idegen kulcsot `ON UPDATE CASCADE` nem támogatott módon próbálnánk kezelni, Oracle-ben a hivatkozó rekordokat manuálisan kell frissíteni, vagy a sémának megfelelő más megoldást kell alkalmazni.

Megjegyzés: a példában az új azonosító a korábbi osztályok felvitele után következő szekvenciaérték lesz, nem feltétlenül 40. Ha a szekvencia már korábban is használatban volt, az aktuális állapotától függ.

## 3. Adatbázis-kapcsoló létrehozása az ULLMAN adatbázisban

Az adatbázis-kapcsolóval az `ULLMAN` adatbázisból az `ARAMIS` adatbázis tábláit is elérhetjük.

sql
```
CREATE DATABASE LINK aramisdb
CONNECT TO felhasznalo IDENTIFIED BY jelszo
USING 'aramis.inf.elte.hu:1521/aramis';
```

A `felhasznalo` és `jelszo` helyére a saját ARAMIS-belépési adataidat kell beírni.

A távoli tábla elérése:

sql
```
SELECT *
FROM nikovits.folyok@aramisdb;
```

A `@aramisdb` jelöli, hogy a lekérdezés a távoli adatbázis-kapcsolaton keresztül történik.

## 4. A Mekong folyó által érintett országok neve

Az ULLMAN adatbázisban található `NIKOVITS.VILAG_ORSZAGAI`, az ARAMIS adatbázisban pedig a `NIKOVITS.FOLYOK` tábla.

A `FOLYOK.ORSZAGOK` oszlop az érintett országok TLD-azonosítóit vesszőkkel elválasztott szövegként tárolja. Először meg kell keresnünk a Mekonghoz tartozó országazonosítókat, majd ezeket össze kell kapcsolnunk az országok táblájával.

### 4/a. Az érintett országok neve, tetszőleges sorrendben

sql
```
SELECT DISTINCT v.orszag
FROM nikovits.vilag_orszagai v
JOIN (
    SELECT REGEXP_SUBSTR(
               orszagok,
               '[^,]+',
               1,
               LEVEL
           ) AS tld
    FROM nikovits.folyok@aramisdb
    WHERE UPPER(nev) = 'MEKONG'
    CONNECT BY LEVEL <=
        REGEXP_COUNT(orszagok, ',') + 1
        AND PRIOR nev = nev
        AND PRIOR SYS_GUID() IS NOT NULL
) f
    ON v.tld = TRIM(f.tld)
ORDER BY v.orszag;
```

Magyarázat:

- A `REGEXP_SUBSTR` a vesszőkkel elválasztott karakterlánc egy adott elemét adja vissza.
- A `REGEXP_COUNT(orszagok, ',') + 1` megadja, hány elem van a listában.
- A `CONNECT BY LEVEL` segítségével egymás után előállítjuk a lista elemeit.
- A `TRIM` eltávolítja az esetleges szóközöket.
- A `JOIN` a TLD alapján összekapcsolja a folyót az országokkal.

Fontos: a fenti lekérdezésben feltételeztem, hogy az ország neve az `ORSZAG` oszlopban található. Ha a `VILAG_ORSZAGAI` táblában más a névoszlop neve, a `v.orszag` részt a tényleges oszlopnévre kell cserélni.

### 4/b. Az országok neve folyásirány szerinti sorrendben

A sorrendet itt nem ábécérendben, hanem az `ORSZAGOK` oszlopban megadott sorrend alapján adjuk vissza.

sql
```
SELECT f.sorszam,
       v.orszag
FROM (
    SELECT LEVEL AS sorszam,
           TRIM(
               REGEXP_SUBSTR(
                   orszagok,
                   '[^,]+',
                   1,
                   LEVEL
               )
           ) AS tld
    FROM nikovits.folyok@aramisdb
    WHERE UPPER(nev) = 'MEKONG'
    CONNECT BY LEVEL <=
        REGEXP_COUNT(orszagok, ',') + 1
        AND PRIOR nev = nev
        AND PRIOR SYS_GUID() IS NOT NULL
) f
JOIN nikovits.vilag_orszagai v
  ON v.tld = f.tld
ORDER BY f.sorszam;
```

Miért fontos a `sorszam`?

A `LEVEL` az elemek sorrendjét jelöli: az első ország 1-es, a második 2-es stb. Az `ORDER BY f.sorszam` biztosítja, hogy a végeredmény a folyó forrásától a torkolat felé haladjon.

Ha a `VILAG_ORSZAGAI` táblában a névoszlop neve nem `ORSZAG`, azt a tényleges oszlopnévre kell cserélni.

# II. Adattárolással kapcsolatos feladatok

A következő megoldások az Oracle adatszótárának alábbi nézeteit használják:

- `DBA_DATA_FILES`: az állandó adatfájlok.
- `DBA_TEMP_FILES`: a temporális táblaterek fájljai.
- `DBA_TABLESPACES`: a táblaterek tulajdonságai.
- `DBA_SEGMENTS`: a szegmensek lefoglalt tárhelye.
- `DBA_EXTENTS`: a szegmensekhez tartozó extentek.
- `DBA_FREE_SPACE`: az adatfájlokban nyilvántartott szabad területek.
- `DBA_TABLES`: a táblák tulajdonságai, többek között a táblatér és a partícionáltság.

## 1. feladat – Adatfájlok és temporális fájlok neve, mérete

sql
```
SELECT file_name AS nev,
       bytes AS meret
FROM dba_data_files

UNION ALL

SELECT file_name AS nev,
       bytes AS meret
FROM dba_temp_files

ORDER BY meret DESC;
```

Magyarázat:

- A `DBA_DATA_FILES` az állandó adatfájlokat mutatja.
- A `DBA_TEMP_FILES` a temporális táblaterek fájljait tartalmazza.
- A `UNION ALL` egyesíti a két lista sorait, az ismétlődéseket is megtartva.
- A `BYTES` oszlop bájtban adja meg a fájl méretét.
- Az `ORDER BY meret DESC` a legnagyobb fájltól a legkisebb felé rendez.

Ha megabájtban szeretnéd látni a méretet:

sql
```
SELECT file_name AS nev,
       ROUND(bytes / 1024 / 1024, 2) AS meret_mb
FROM dba_data_files

UNION ALL

SELECT file_name AS nev,
       ROUND(bytes / 1024 / 1024, 2) AS meret_mb
FROM dba_temp_files

ORDER BY meret_mb DESC;
```

## 2. feladat – Táblaterek, fájlok száma és összmérete

sql
```
SELECT tablespace_name AS tabl ater_nev,
       COUNT(*) AS fajlok_szama,
       SUM(bytes) AS osszmeret
FROM (
    SELECT tablespace_name, bytes
    FROM dba_data_files

    UNION ALL

    SELECT tablespace_name, bytes
    FROM dba_temp_files
)
GROUP BY tablespace_name
ORDER BY tablespace_name;
```

A fenti lekérdezésben az oszlopalias helyes, szóköz nélküli alakja legyen `tablater_nev`:

sql
```
SELECT tablespace_name AS tablater_nev,
       COUNT(*) AS fajlok_szama,
       SUM(bytes) AS osszmeret
FROM (
    SELECT tablespace_name, bytes
    FROM dba_data_files

    UNION ALL

    SELECT tablespace_name, bytes
    FROM dba_temp_files
)
GROUP BY tablespace_name
ORDER BY tablespace_name;
```

Magyarázat:

1. Az al-lekérdezés egyesíti az állandó és temporális fájlok listáját.
2. A `GROUP BY tablespace_name` táblatérenként csoportosít.
3. A `COUNT(*)` megadja a fájlok számát.
4. A `SUM(bytes)` kiszámítja a fájlok teljes méretét.

A `DBA_TABLESPACES` önmagában a fájlok darabszámát és méretét nem tartalmazza, ezért itt a fájlok nézeteiből dolgozunk.

Megjegyzés: az olyan táblatér is létezhet, amelyhez még nincs adatfájl. Ez a lekérdezés csak azokat a táblatereket jeleníti meg, amelyekhez legalább egy fájl tartozik.

## 3. feladat – A `USERS` táblatér adatblokkmérete

sql
```
SELECT tablespace_name,
       block_size
FROM dba_tablespaces
WHERE tablespace_name = 'USERS';
```

Magyarázat: a `DBA_TABLESPACES.BLOCK_SIZE` az adott táblatér adatblokkjainak méretét adja meg bájtban.

Ha például az eredmény `8192`, akkor egy adatblokk mérete 8192 bájt, vagyis 8 KiB.

## 4. feladat – Van-e olyan táblatér, amelynek nincs állandó adatfájlja?

sql
```
SELECT t.tablespace_name
FROM dba_tablespaces t
WHERE NOT EXISTS (
    SELECT 1
    FROM dba_data_files d
    WHERE d.tablespace_name = t.tablespace_name
);
```

Magyarázat: minden táblatérre ellenőrizzük, hogy van-e hozzá tartozó állandó adatfájl a `DBA_DATA_FILES` nézetben.

Ha nincs ilyen fájl, a táblatér megjelenik a listában. Ennek tipikus oka a temporális táblatér: a fájljai a `DBA_TEMP_FILES` nézetben találhatók.

A temporális táblaterek ellenőrzése:

sql
```
SELECT tablespace_name,
       file_name,
       bytes
FROM dba_temp_files
ORDER BY tablespace_name;
```

## 5. feladat – A legnagyobb táblaszegmens és az extentek száma

A partícionált táblákat kizárjuk, a táblák közül pedig a legtöbb helyet foglaló szegmenst keressük meg.

sql
```
SELECT owner,
       szegmens_nev,
       extentek_szama AS darab
FROM (
    SELECT s.owner,
           s.segment_name AS szegmens_nev,
           s.bytes,
           (
               SELECT COUNT(*)
               FROM dba_extents e
               WHERE e.owner = s.owner
                 AND e.segment_name = s.segment_name
                 AND e.segment_type = 'TABLE'
           ) AS extentek_szama
    FROM dba_segments s
    JOIN dba_tables t
      ON t.owner = s.owner
     AND t.table_name = s.segment_name
    WHERE s.segment_type = 'TABLE'
      AND t.partitioned = 'NO'
    ORDER BY s.bytes DESC, s.owner, s.segment_name
)
WHERE ROWNUM = 1;
```

Magyarázat:

- A `DBA_SEGMENTS.BYTES` megadja a szegmens által lefoglalt tárhelyet.
- A `DBA_TABLES.PARTITIONED = 'NO'` kizárja a partícionált táblákat.
- A `DBA_EXTENTS` nézetben egy szegmenshez több extent is tartozhat.
- A belső `ORDER BY s.bytes DESC` a legnagyobb szegmenst teszi az első helyre.
- A `ROWNUM = 1` csak ezt az egy sort adja vissza.

Itt a `BYTES` a lefoglalt méret, nem feltétlenül a ténylegesen adatokkal kitöltött terület.

## 6. feladat – A legnagyobb indexszegmens és a blokkok száma

A feladat a partícionált indexeket is kizárja.

sql
```
SELECT owner,
       szegmens_nev,
       blokkok_szama AS darab
FROM (
    SELECT s.owner,
           s.segment_name AS szegmens_nev,
           s.bytes,
           s.blocks AS blokkok_szama
    FROM dba_segments s
    JOIN dba_indexes i
      ON i.owner = s.owner
     AND i.index_name = s.segment_name
    WHERE s.segment_type = 'INDEX'
      AND i.partitioned = 'NO'
    ORDER BY s.bytes DESC, s.owner, s.segment_name
)
WHERE ROWNUM = 1;
```

Magyarázat:

- A `DBA_SEGMENTS` az indexek lefoglalt helyét és blokkszámát is tartalmazza.
- A `DBA_INDEXES.PARTITIONED = 'NO'` kizárja a partícionált indexeket.
- A `BYTES DESC` szerint a legnagyobb index kerül előre.
- A `BLOCKS` oszlop a szegmenshez lefoglalt Oracle-adatblokkok számát mutatja.

A 6. feladatban a `darab` tehát a blokkok számát jelenti, nem az extentek számát.

## 7. feladat – Adatfájlonként a foglalt hely

sql
```
SELECT d.file_name AS fajlnev,
       d.bytes AS fajl_meret,
       d.bytes - NVL(f.szabad, 0) AS foglalt_hely
FROM dba_data_files d
LEFT JOIN (
    SELECT file_id,
           SUM(bytes) AS szabad
    FROM dba_free_space
    GROUP BY file_id
) f
  ON f.file_id = d.file_id
ORDER BY d.file_name;
```

Magyarázat:

A foglalt helyet úgy számítjuk ki, hogy a fájl teljes méretéből kivonjuk a nyilvántartott szabad helyet:

$$
\text{foglalt hely}=\text{fájl mérete}-\text{szabad hely}
$$

- A `DBA_DATA_FILES` adja a fájl méretét.
- A `DBA_FREE_SPACE` az adatfájlok szabad területeit tartalmazza.
- A `SUM(bytes)` összegzi az egyes fájlok szabad területeit.
- Az `NVL(f.szabad, 0)` nullával helyettesíti a `NULL` értéket, ha nincs hozzá szabad területet leíró sor.
- A `LEFT JOIN` biztosítja, hogy minden adatfájl megjelenjen.

Ez a lekérdezés az állandó adatfájlokat vizsgálja. A temporális fájlok kihasználtságát más módon, a temporális táblaterekhez tartozó nézetek segítségével kell elemezni.

## 8. feladat – Melyik két felhasználó objektumai foglalják a legtöbb helyet?

sql
```
SELECT owner,
       ossz_meret
FROM (
    SELECT owner,
           SUM(bytes) AS ossz_meret
    FROM dba_segments
    GROUP BY owner
    ORDER BY SUM(bytes) DESC, owner
)
WHERE ROWNUM <= 2;
```

Magyarázat:

- A `DBA_SEGMENTS` az adatbázisban tárolt szegmensek méretét mutatja.
- A `GROUP BY owner` tulajdonosonként összegzi a lefoglalt bájtokat.
- A `SUM(bytes)` megadja az adott tulajdonos összes szegmensének méretét.
- A csökkenő rendezés után a `ROWNUM <= 2` a két legnagyobb helyfoglalót választja ki.

A lekérdezés a szegmensekhez lefoglalt helyet méri. A szegmens nélküli objektumok nem növelik az összeget.

## 9. feladat – A `users02.dbf` adatfájl vizsgálata

Három külön kérdést kell megválaszolni:

1. Hány extent van a fájlban, és mekkora az összméretük?
2. Hány szabad terület van a fájlban, és mekkora ezek összmérete?
3. Hány százalékban foglalt a fájl?

A fájlnevet a következő lekérdezésekben kis- és nagybetűtől függetlenül keressük, a teljes elérési út végét vizsgálva.

### 9/a. Extentek száma és összmérete

sql
```
SELECT COUNT(*) AS darab,
       NVL(SUM(e.bytes), 0) AS ossz
FROM dba_extents e
JOIN dba_data_files d
  ON d.file_id = e.file_id
WHERE LOWER(d.file_name) LIKE '%users02.dbf';
```

Az `EXTENTS` nézet minden lefoglalt extenthez egy sort tartalmaz. A `COUNT(*)` megszámolja ezeket, a `SUM(e.bytes)` pedig összeadja a méretüket.

### 9/b. Szabad területek száma és összmérete

sql
```
SELECT COUNT(*) AS darab,
       NVL(SUM(f.bytes), 0) AS ossz
FROM dba_free_space f
JOIN dba_data_files d
  ON d.file_id = f.file_id
WHERE LOWER(d.file_name) LIKE '%users02.dbf';
```

A `DBA_FREE_SPACE` minden összefüggő szabad területet külön sorban tart nyilván. Ezért itt a `COUNT(*)` a szabad területek darabszámát jelenti.

### 9/c. A fájl foglaltsági százaléka

sql
```
SELECT d.file_name,
       d.bytes AS fajl_meret,
       d.bytes - NVL(f.szabad, 0) AS foglalt,
       ROUND(
           100 * (d.bytes - NVL(f.szabad, 0)) / d.bytes,
           2
       ) AS foglaltsag_szazalek
FROM dba_data_files d
LEFT JOIN (
    SELECT file_id,
           SUM(bytes) AS szabad
    FROM dba_free_space
    GROUP BY file_id
) f
  ON f.file_id = d.file_id
WHERE LOWER(d.file_name) LIKE '%users02.dbf';
```

A képlet:

$$
\text{foglaltság \%}=
100\cdot\frac{\text{fájl mérete}-\text{szabad terület}}{\text{fájl mérete}}
$$

A `ROUND(..., 2)` két tizedesjegyre kerekít.

Ha a fájl nem található, ellenőrizd a `DBA_DATA_FILES` nézetben a pontos fájlnevet. Előfordulhat, hogy a fájl más elérési úton van, vagy az adott adatbázisban nem létezik `users02.dbf`.

## 10. feladat – Van-e olyan `NIKOVITS`-tábla, amely több adatfájlban foglal helyet?

sql
```
SELECT e.owner,
       e.segment_name AS table_name,
       COUNT(DISTINCT e.file_id) AS fajlok_szama
FROM dba_extents e
WHERE e.owner = 'NIKOVITS'
  AND e.segment_type = 'TABLE'
GROUP BY e.owner, e.segment_name
HAVING COUNT(DISTINCT e.file_id) > 1
ORDER BY e.segment_name;
```

Magyarázat:

- A `DBA_EXTENTS` minden lefoglalt extent adatfájl-azonosítóját (`FILE_ID`) tartalmazza.
- A `COUNT(DISTINCT file_id)` megszámolja, hány különböző adatfájlban van a táblának extentje.
- A `HAVING ... > 1` azokat a táblákat választja ki, amelyek egynél több adatfájlban foglalnak helyet.

A lekérdezés a hagyományos táblaszegmenseket vizsgálja. A partícionált táblák szegmenseihez külön vizsgálat szükséges, mert a partíciók külön szegmensekként jelenhetnek meg.

## 11. feladat – Egy kiválasztott tábla adatfájljai

Az előző lekérdezés eredményéből válassz ki egy táblanevet. Az alábbi példában a `TABLA_123` helyére a tényleges táblanevet írd.

sql
```
SELECT DISTINCT d.file_name AS fajlnev
FROM dba_extents e
JOIN dba_data_files d
  ON d.file_id = e.file_id
WHERE e.owner = 'NIKOVITS'
  AND e.segment_name = 'TABLA_123'
  AND e.segment_type = 'TABLE'
ORDER BY d.file_name;
```

Magyarázat: az `EXTENTS` és a `DATA_FILES` nézetet a `FILE_ID` alapján kapcsoljuk össze. Így megkapjuk azokat a fájlneveket, amelyekben a kiválasztott tábla extentjei találhatók.

A `DISTINCT` azért szükséges, mert ugyanabban a fájlban több extent is tartozhat a táblához.

## 12. feladat – Melyik táblatéren van az `ORAUSER.DOLGOZO` tábla?

sql
```
SELECT tablespace_name AS tabl ater
FROM dba_tables
WHERE owner = 'ORAUSER'
  AND table_name = 'DOLGOZO';
```

A szóköz nélküli oszlopalias helyes alakja:

sql
```
SELECT tablespace_name AS tabl ater
FROM dba_tables
WHERE owner = 'ORAUSER'
  AND table_name = 'DOLGOZO';
```

A legbiztosabb és legegyszerűbb megoldás alias nélkül:

sql
```
SELECT tablespace_name
FROM dba_tables
WHERE owner = 'ORAUSER'
  AND table_name = 'DOLGOZO';
```

Magyarázat: a `DBA_TABLES.TABLESPACE_NAME` megmutatja a tábla táblaterét. Ha a tábla hagyományos, nem partícionált tábla, ez általában a hozzá tartozó táblatér neve.

## 13. feladat – Melyik táblatéren van a `NIKOVITS.ELADASOK` tábla, és miért lehet `NULL`?

sql
```
SELECT tablespace_name
FROM dba_tables
WHERE owner = 'NIKOVITS'
  AND table_name = 'ELADASOK';
```

Ha a lekérdezés `NULL` értéket ad vissza, annak tipikus oka, hogy az `ELADASOK` partícionált tábla. Ilyenkor a táblának nem feltétlenül egyetlen táblatere van, mert a különböző partíciók különböző táblaterekben is lehetnek.

Ellenőrzés:

sql
```
SELECT owner,
       table_name,
       partitioned,
       tablespace_name
FROM dba_tables
WHERE owner = 'NIKOVITS'
  AND table_name = 'ELADASOK';
```

A partíciók táblaterének lekérdezése:

sql
```
SELECT partition_name,
       tablespace_name
FROM dba_tab_partitions
WHERE table_owner = 'NIKOVITS'
  AND table_name = 'ELADASOK'
ORDER BY partition_position;
```

Ha a tábla nem partícionált, de a `TABLESPACE_NAME` mégis `NULL`, ellenőrizd, hogy a nézetben pontosan milyen objektum szerepel, és van-e hozzá szegmens. Bizonyos speciális objektumoknál, illetve még létre nem hozott szegmens esetén további vizsgálatra lehet szükség.

# III. 14. feladat – A `NEWEST_TABLE` procedúra

Ez a pluszpontért megoldandó feladat. A procedúra egy felhasználó nevét kapja paraméterként, majd kiírja:

- a felhasználó legutoljára létrehozott táblájának nevét;
- a tábla méretét bájtban;
- a létrehozás dátumát a megadott formátumban.

Ha több tábla ugyanabban a másodpercben jött létre, az ábécérendben első táblát kell kiválasztani.

## Megoldás

Az alábbi változat a partícionált táblák méretét is összesíti, és a még szegmens nélküli táblákat is kezeli.

sql
```

CREATE OR REPLACE PROCEDURE newest_table(p_user VARCHAR2)
IS
    v_user       VARCHAR2(128);
    v_table_name VARCHAR2(128);
    v_size       NUMBER;
    v_created    DATE;
BEGIN
    v_user := UPPER(TRIM(p_user));

    SELECT table_name, size_bytes, created
    INTO v_table_name, v_size, v_created
    FROM (
        WITH table_sizes AS (
            SELECT owner, table_name, SUM(bytes) AS size_bytes
            FROM (
                -- Nem partícionált táblák
                SELECT t.owner,
                       t.table_name,
                       s.bytes
                FROM dba_tables t
                JOIN dba_segments s
                  ON s.owner = t.owner
                 AND s.segment_name = t.table_name
                 AND s.segment_type = 'TABLE'
                WHERE t.partitioned = 'NO'

                UNION ALL

                -- Partícionált táblák partíciói
                SELECT p.table_owner,
                       p.table_name,
                       s.bytes
                FROM dba_tab_partitions p
                JOIN dba_segments s
                  ON s.owner = p.table_owner
                 AND s.segment_name = p.partition_name
                 AND s.segment_type = 'TABLE PARTITION'

                UNION ALL

                -- Alpartíciók
                SELECT sp.table_owner,
                       sp.table_name,
                       s.bytes
                FROM dba_tab_subpartitions sp
                JOIN dba_segments s
                  ON s.owner = sp.table_owner
                 AND s.segment_name = sp.subpartition_name
                 AND s.segment_type = 'TABLE SUBPARTITION'
            )
            GROUP BY owner, table_name
        )
        SELECT t.table_name,
               NVL(ts.size_bytes, 0) AS size_bytes,
               o.created
        FROM dba_tables t
        JOIN dba_objects o
          ON o.owner = t.owner
         AND o.object_name = t.table_name
         AND o.object_type = 'TABLE'
        LEFT JOIN table_sizes ts
          ON ts.owner = t.owner
         AND ts.table_name = t.table_name
        WHERE t.owner = v_user
        ORDER BY o.created DESC, t.table_name ASC
    )
    WHERE ROWNUM = 1;

    DBMS_OUTPUT.PUT_LINE(
        'Table_name: ' || v_table_name ||
        '   Size: ' || v_size ||
        ' bytes   Created: ' ||
        TO_CHAR(v_created, 'YYYY.MM.DD.HH24:MI')
    );

EXCEPTION
    WHEN NO_DATA_FOUND THEN
        DBMS_OUTPUT.PUT_LINE(
            'No table found for user: ' || v_user
        );
END;
/
```

## A megoldás részletes magyarázata

### 1. A paraméter feldolgozása

sql
```
v_user := UPPER(TRIM(p_user));
```

A `TRIM` eltávolítja a felesleges szóközöket, az `UPPER` nagybetűssé alakítja a felhasználónevet. Így a `nikovits`, `Nikovits` és `NIKOVITS` bemenet ugyanazt a sémát jelenti.

### 2. A táblák létrehozási ideje

sql
```
SELECT table_name, created
FROM dba_objects
WHERE owner = v_user
  AND object_type = 'TABLE';
```

A `DBA_OBJECTS.CREATED` oszlopa tartalmazza az objektum létrehozásának dátumát és időpontját.

A `DBA_TABLES` segítségével csak táblákat választunk ki, így a nézetek, indexek és szekvenciák nem kerülnek a jelöltek közé.

### 3. A táblaméret meghatározása

A `DBA_SEGMENTS.BYTES` a lefoglalt szegmensméretet adja meg.

- Nem partícionált táblánál a szegmens neve általában megegyezik a tábla nevével.
- Partícionált táblánál a partíciókhoz külön szegmensek tartozhatnak, ezért ezek méretét is hozzáadjuk.
- Alpartícionált táblánál az alpartíciók méretét is összesítjük.
- Ha egy táblához még nem jött létre szegmens, a `LEFT JOIN` és az `NVL(..., 0)` miatt a mérete 0 bájt lesz.

Ez különösen fontos az alábbi példánál:

sql
```
CREATE TABLE t_without_segment(o INT)
SEGMENT CREATION DEFERRED;
```

A tábla kezdetben létezhet anélkül, hogy adatokat tároló szegmenst foglalna. Egy sor beszúrása után a szegmens létrejöhet, így a méret már pozitív lehet.

### 4. A legújabb tábla kiválasztása

sql
```
ORDER BY o.created DESC, t.table_name ASC
```

Az elsődleges rendezés a létrehozás dátuma csökkenő sorrendben. A legújabb tábla kerül előre.

A másodlagos rendezés a táblanév szerint növekvő, ezért az azonos létrehozási időpontú táblák közül az ábécérendben első kerül az első helyre.

sql
```
WHERE ROWNUM = 1
```

Ez a rendezett eredmény első sorát választja ki.

### 5. A dátum helyes formázása

sql
```
TO_CHAR(v_created, 'YYYY.MM.DD.HH24:MI')
```

A formátumminta jelentése:

- `YYYY`: év
- `MM`: hónap
- `DD`: nap
- `HH24`: óra 00–23 között
- `MI`: perc

A `HH24` használata lényeges, mert a feladat 24 órás időformátumot kér. A `HH` ezzel szemben 12 órás formátumot használ.

### 6. A hibakezelés

sql
```
EXCEPTION
    WHEN NO_DATA_FOUND THEN
        DBMS_OUTPUT.PUT_LINE(
            'No table found for user: ' || v_user
        );
```

Ha nincs egyetlen tábla sem a megadott sémában, a `SELECT ... INTO` `NO_DATA_FOUND` kivételt vált ki, és a procedúra hibaüzenetet ír ki.

A `DBA_USERS` külön lekérdezésével meg lehetne különböztetni a nem létező felhasználót attól, akinek nincs táblája, de a feladat ehhez nem követel külön üzenetet.

## Futtatás és ellenőrzés

sql
```
SET SERVEROUTPUT ON;

EXECUTE newest_table('nikovits');

EXECUTE newest_table('orauser');
```

A kimenet formája például:

text
```
Table_name: EMP   Size: 131072 bytes   Created: 2025.02.10.14:35
```

A fenti sor csak formátumpélda, nem a te adatbázisod tényleges eredménye.

Ezután futtasd a feladatlap ellenőrző eljárását:

sql
```
EXECUTE check_plsql('newest_table(''nikovits'')');

EXECUTE check_plsql('newest_table(''orauser'')');
```

Az ellenőrzésnél ügyelj arra, hogy az elvárt kimeneti formátum pontos legyen. Ha a `CHECK_PLSQL` a saját megoldásától eltérő szöveget vagy méretet jelez, ellenőrizd a dátumformátumot, a kiválasztott tábla sorrendjét és a méret számítását.

# IV. Időkorlát és beragadt munkamenet

A feladatlap utolsó része a hosszú ideig futó SQL- és PL/SQL-programokra figyelmeztet. Különösen fontos, hogy a program ne járjon végig feleslegesen nagy táblákat, és ne hajtson végre ismétlődő, költséges lekérdezéseket.

A `NEWEST_TABLE` procedúrában nincs olyan ciklus, amely minden táblát egyenként dolgozna fel PL/SQL-ben. A kiválasztást és az összesítést SQL végzi, ami általában hatékonyabb.

A `TIME_LIMIT` példában a kezdési idő és az eltelt másodpercek ellenőrzésével lehet megszakítani a ciklust. A feladatlap szerint a programoknak 60 másodpercen belül kell lefutniuk; érdemes a megadott 30 másodperces korlátot követni.

Ha egy lekérdezés vagy program túl sokáig fut, ne indítsd el újra többször. Az Oracle-kliensben először próbáld megszakítani a futó utasítást. Ha a munkamenet továbbra is beragad, a gyakorlatvezető segítségére lehet szükség a session biztonságos megszüntetéséhez.

## Rövid ellenőrzőlista a beadás előtt

- [ ]A `GYAK01` tábla létrejött az ULLMAN és az ARAMIS adatbázisban.
- [ ]A `SZ1` szinonima célobjektumát és esetleges nézetdefinícióját felderítetted.
- [ ]Létrehoztad a szekvenciát, felvitted a három osztályt és a dolgozókat, majd módosítottad a 10-es osztály azonosítóját.
- [ ]Az `ARAMIS` adatbázishoz létrehoztad az adatbázis-kapcsolót az ULLMAN adatbázisban.
- [ ]Lefuttattad a Mekonghoz tartozó két országlistás lekérdezést.
- [ ]Kipróbáltad az adattárolással kapcsolatos lekérdezéseket.
- [ ]Létrehoztad a `NEWEST_TABLE` procedúrát, és lefuttattad a két tesztesetet, majd a `CHECK_PLSQL` ellenőrzést.

Ahol a feladat tényleges eredményt kér, de az adatbázis tartalma nem ismert, ott a fenti SQL-lekérdezések adják meg a helyi Oracle-környezetedben érvényes választ.