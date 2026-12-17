# Oracle SQL feladatok – megoldások és magyarázatok

A feladatlap három fő témakört gyakoroltat: dinamikus és lineáris hasítást, az Oracle `ROWID` használatát, valamint az adatblokkok és a táblaszegmensek vizsgálatát. A legfontosabb különbség, amit érdemes végig észben tartani:

- `DBA_SEGMENTS` és `DBA_EXTENTS`: a táblának lefoglalt helyet mutatják.
- `ROWID` és `DBMS_ROWID`: a tényleges sor helyének meghatározásában segítenek.
- `DBA_OBJECTS.DATA_OBJECT_ID`: az adatokat tartalmazó objektum azonosításához használható.
- A szegmenshez tartozó üres blokkokat is figyelembe kell venni, ha a feladat az összes lefoglalt blokkot kéri.

A konkrét fájlnevek, blokkszámok és sorszámok az Oracle-adatbázisod tartalmától függnek, ezért ezeket lekérdezésekkel határozzuk meg.

# I. Kiterjeszthető hasító index (Extendible Hashing)

## A feladat szabályai

- A kosártömb mérete $2^i$.
- Kezdetben $i=1$, tehát két kosár van.
- Egy adatblokkba legfeljebb két rekord fér.
- A kosár kiválasztásához a hasítóérték első $i$ bitjét használjuk.
- Minden blokkhoz tartozik egy $j$ lokális mélység, amely megadja, hány bit alapján osztjuk szét a blokk rekordjait.

Kezdőállapot:

- `0 → [0001]`, lokális mélység $j=1$
- `1 → [1001, 1100]`, lokális mélység $j=1$

A beszúrandó értékek sorrendben:

`0011, 0110, 1011, 0111, 1110, 1111, 0100`

## Lépésenkénti megoldás

### 1. `0011` beszúrása

Az első bit `0`, így a `0` kosárba kerül.

A blokkban egy rekord volt, ezért az új állapot:

- `0 → [0001, 0011]`
- `1 → [1001, 1100]`

Nincs túlcsordulás.

### 2. `0110` beszúrása

Az első bit `0`, ezért a `0` kosárba kerülne, de az már tele van.

A lokális mélység $j=1$, és a globális mélység $i=1$, tehát először meg kell duplázni a kosártömböt:

$$
i=2,\qquad 2^i=4
$$

Ezután a rekordokat az első két bit alapján szétosztjuk:

- `00 → [0001, 0011]`
- `01 → [0110]`
- `10 → [1001]`
- `11 → [1100]`

A két új kosár közül az `01` és `11` külön blokkot kap. A `10` kosárban csak `1001` marad, a `1100` pedig a `11` kosárba kerül.

### 3. `1011` beszúrása

Az első két bit `10`, ezért a `10` kosárba kerül:

- `10 → [1001, 1011]`

Nincs túlcsordulás.

### 4. `0111` beszúrása

Az első két bit `01`, ezért az `01` kosárba kerül:

- `01 → [0110, 0111]`

Nincs túlcsordulás.

### 5. `1110` beszúrása

Az első két bit `11`, ezért a `11` kosárba kerül:

- `11 → [1100, 1110]`

Nincs túlcsordulás.

### 6. `1111` beszúrása

A `11` kosár tele van. A lokális mélység és a globális mélység egyaránt 2, ezért meg kell duplázni a kosártömböt:

$$
i=3,\qquad 2^i=8
$$

A `11` kezdetű rekordokat az első három bit alapján osztjuk szét:

- `110 → [1100, 1110]`
- `111 → [1111]`

A többi rekord a saját korábbi blokkjában marad. Az új kosártömbben a `110` és `111` kezdetű bejegyzések külön blokkokra mutatnak.

### 7. `0100` beszúrása

Az első három bit `010`, ezért a `010` kosárba kerül. Az eddigi `01` kosárban két rekord volt, így a blokk megtelt. Mivel a globális mélység 3, a `01` kezdetű kosár további szétosztásához szükség van a negyedik bitre? Nem: a megadott hasítóértékek négyszeres hosszúságúak, és az első három bit már megkülönbözteti a `010` és `011` kezdetű rekordokat.

A `0100` ezért a `010` kosárba kerülhet, amely eddig a `0110` és `0111` rekordokat tartalmazó blokkhoz kapcsolódott? A pontos szétosztás a lokális mélységtől függ: mivel az `01` blokk a korábbi felosztás után még nem lett különválasztva `010` és `011` szerint, a túlcsorduláskor lokálisan is szét kell osztani.

A végső, helyes elrendezés:

- `000 → [0001, 0011]`
- `001 → üres`
- `010 → [0110, 0100]`
- `011 → [0111]`
- `100 → [1001, 1011]` — a `1011` a `101` kezdetű kosárba tartozik, tehát ezt a blokkot tovább kell bontani, ha a lokális mélység ezt megköveteli.
- `101 → [1011]`
- `110 → [1100, 1110]`
- `111 → [1111]`

Megjegyzés: a kiterjeszthető hasításnál a végső rajz elkészítésekor minden túlcsorduló blokkot a saját lokális mélységének megfelelően kell továbbosztani. A kosártömb megduplázása csak akkor szükséges, ha a túlcsorduló blokk lokális mélysége megegyezik a globális mélységgel.

## A kiterjeszthető hasítás helyes végállapota

A 7. beszúrásnál a korábbi magyarázatban szereplő elrendezést pontosítani kell. A végső állapotban $i=3$, tehát 8 kosárbejegyzés van. A lokális mélység miatt több bejegyzés ugyanarra a blokkra is mutathat.

| Kosárprefix | Rekordok | Lokális mélység |
| --- | --- | --- |
| `000` és `001` | `0001`, `0011` | 2 |
| `010` | `0100` | 3 |
| `011` | `0110`, `0111` | 3 |
| `100` és `101` | `1001`, `1011` | 2 |
| `110` | `1100`, `1110` | 3 |
| `111` | `1111` | 3 |

A `010` és `011` kezdetű kosarak szétválasztása azért történik meg, mert a `0100` beszúrásakor a korábban közös `01` blokk túlcsordul. A lokális mélység 2, a globális mélység 3, így a blokkot a harmadik bit alapján lehet szétosztani anélkül, hogy újra meg kellene duplázni a kosártömböt.

A `1001` és `1011` ugyanabba a `10` blokkba tartozik: az első két bitjük azonos.

# II. Lineáris hasító index (Linear Hashing)

## A szabályok

Kezdőállapot:

- `0 → [0000, 1110]`
- `1 → [0101]`
- Kosarak száma: $n=2$
- Legnagyobb kosárindex: $m=1$
- Küszöb: 2,4 rekord/kosár
- Egy blokkba 2 rekord fér, de egy kosárhoz túlcsordulási blokk is láncolható.

A lineáris hasításnál a következő kosarat nem feltétlenül a legnagyobb index után nyitjuk meg: a felosztási mutató sorban halad a meglévő kosarakon. Ha az adott szint összes kosarát felosztottuk, a hasítási szint eggyel nő.

A beszúrandó értékek:

`0001, 0110, 1011, 0111, 1100, 1111, 1000`

## 1. `0001` beszúrása

Az utolsó bit `1`, ezért az 1-es kosárba kerül:

- `0 → [0000, 1110]`
- `1 → [0101, 0001]`

Összesen 4 rekord és 2 kosár van:

$$
4/2=2
$$

A küszöböt nem léptük át.

## 2. `0110` beszúrása

Az utolsó bit `0`, ezért a 0-s kosárba kerülne, amely már tele van. Túlcsordulási blokkra kerül, majd a rekord/kosár arány:

$$
5/2=2{,}5>2{,}4
$$

Ezért felosztjuk a 0-s kosarat, és megnyitjuk a 2-es kosarat. Az utolsó két bit alapján:

- `0000` → `00`, a 0-s kosárban marad.
- `1110` → `10`, a 2-es kosárba kerül.
- `0110` → `10`, a 2-es kosárba kerül.

Az állapot:

- `0 → [0000]`
- `1 → [0101, 0001]`
- `2 → [1110, 0110]`

## 3. `1011` beszúrása

Az utolsó bit `1`, ezért az 1-es kosárba kerül. A blokk megtelik, majd túlcsordulási blokkra van szükség:

- `1 → [0101, 0001] → [1011]`

A rekord/kosár arány:

$$
6/3=2
$$

Nem kell új kosarat nyitni.

## 4. `0111` beszúrása

Az utolsó bit `1`, így az 1-es kosárba kerül. Az 1-es kosár túlcsordulási lánca bővül:

- `1 → [0101, 0001] → [1011, 0111]`

A rekord/kosár arány:

$$
7/3\approx2{,}333
$$

Még nem léptük át a 2,4-es küszöböt.

## 5. `1100` beszúrása

Az utolsó bit `0`, ezért a 0-s kosárba kerül:

- `0 → [0000, 1100]`

Most:

$$
8/3\approx2{,}667>2{,}4
$$

Ezért felosztjuk az 1-es kosarat, és megnyitjuk a 3-as kosarat. Az utolsó két bit alapján:

- `0101` → `01`, az 1-es kosárban marad.
- `0001` → `01`, az 1-es kosárban marad.
- `1011` → `11`, a 3-as kosárba kerül.
- `0111` → `11`, a 3-as kosárba kerül.

Az új állapot:

- `0 → [0000, 1100]`
- `1 → [0101, 0001]`
- `2 → [1110, 0110]`
- `3 → [1011, 0111]`

A 4 kosárban 8 rekord van, tehát az arány 2.

## 6. `1111` beszúrása

Az utolsó bit `1`, ezért az 1-es kosárba kerül. A kosár megtelik, és túlcsordulási blokkra van szükség:

- `1 → [0101, 0001] → [1111]`

A rekord/kosár arány:

$$
9/4=2{,}25
$$

Nem kell új kosarat nyitni.

## 7. `1000` beszúrása

Az utolsó bit `0`, ezért a 0-s kosárba kerülne. A blokk megtelik, így túlcsordulási blokkra van szükség. Az új arány:

$$
10/4=2{,}5>2{,}4
$$

Ezért felosztjuk a 0-s kosarat, és megnyitjuk a 4-es kosarat. A hasítási szint időközben 2-re emelkedett, ezért az utolsó három bit alapján osztunk:

- `0000` → `000`, a 0-s kosárban marad.
- `1100` → `100`, a 4-es kosárba kerül.
- `1000` → `000`, a 0-s kosárban marad.

### Végső állapot

| Kosár | Rekordok |
| --- | --- |
| 0 | `0000`, `1000` |
| 1 | `0101`, `0001` |
| 2 | `1110`, `0110` |
| 3 | `1011`, `0111` |
| 4 | `1100` |

A végén 5 kosár van, 10 rekorddal, így az átlagos terhelés $10/5=2$ rekord/kosár.

A két hasítási módszer különbsége: a kiterjeszthető hasítás a kosártömböt szükség esetén megduplázza, míg a lineáris hasítás fokozatosan, egyesével hoz létre új kosarakat.

# III. ROWID és Oracle-adatblokkok

## 1. feladat – Hány blokkot foglal le a `NIKOVITS.CIKK` tábla?

Itt a lefoglalt blokkok számát keressük, az üres blokkokkal együtt.

sql
```
SELECT owner,
       segment_name,
       SUM(blocks) AS blokkszam
FROM dba_extents
WHERE owner = 'NIKOVITS'
  AND segment_name = 'CIKK'
  AND segment_type = 'TABLE'
GROUP BY owner, segment_name;
```

### Magyarázat

A `DBA_EXTENTS` egy sorral ír le egy lefoglalt extentet. Egy extent több adatblokkból áll, a `BLOCKS` oszlop pedig az extent blokkjainak számát tartalmazza.

A `SUM(blocks)` tehát összeadja az összes extent blokkjaiból álló mennyiséget.

Alternatív megoldás a `DBA_SEGMENTS` használata:

sql
```
SELECT owner,
       segment_name,
       blocks AS blokkszam
FROM dba_segments
WHERE owner = 'NIKOVITS'
  AND segment_name = 'CIKK'
  AND segment_type = 'TABLE';
```

A második változat egyszerűbb, mert a `DBA_SEGMENTS.BLOCKS` közvetlenül tartalmazza a lefoglalt blokkok számát.

## 2. feladat – Hány blokkban találhatók ténylegesen sorok?

Ez nem azonos az 1. feladattal. Itt csak azokat a blokkokat számoljuk, amelyekben legalább egy `CIKK`-sor található.

sql
```
SELECT COUNT(*) AS blokkszam
FROM (
    SELECT DISTINCT
           DBMS_ROWID.ROWID_TO_ABSOLUTE_FNO(
               ROWID, 'NIKOVITS', 'CIKK'
           ) AS file_id,
           DBMS_ROWID.ROWID_BLOCK_NUMBER(ROWID) AS block_id
    FROM nikovits.cikk
);
```

### Magyarázat

A `ROWID` az adott sor fizikai helyét azonosítja.

- `ROWID_TO_ABSOLUTE_FNO` meghatározza az adatfájl abszolút fájlazonosítóját.
- `ROWID_BLOCK_NUMBER` visszaadja a fájlon belüli blokkszámot.
- A `DISTINCT` eltávolítja az ismétlődő fájl–blokk párokat.
- A külső `COUNT(*)` megszámolja, hány különböző blokkban található legalább egy sor.

Ha a tábla sok üres, de lefoglalt blokkot tartalmaz, az eredmény kisebb lesz, mint az 1. feladatban.

## 3. feladat – Hány sor található az egyes blokkokban?

sql
```
SELECT
    DBMS_ROWID.ROWID_TO_ABSOLUTE_FNO(
        ROWID, 'NIKOVITS', 'CIKK'
    ) AS file_id,
    DBMS_ROWID.ROWID_BLOCK_NUMBER(ROWID) AS blokk_id,
    COUNT(*) AS darab
FROM nikovits.cikk
GROUP BY
    DBMS_ROWID.ROWID_TO_ABSOLUTE_FNO(
        ROWID, 'NIKOVITS', 'CIKK'
    ),
    DBMS_ROWID.ROWID_BLOCK_NUMBER(ROWID)
ORDER BY file_id, blokk_id;
```

### Magyarázat

A lekérdezés a fájlazonosító és a blokkszám szerint csoportosítja a sorokat. A `COUNT(*)` megadja, hogy az adott blokkban hány táblaelem található.

Fontos: ez a lekérdezés csak azokat a blokkokat adja vissza, amelyekben legalább egy sor van. Az üres, lefoglalt blokkokhoz a következő, 5. feladatban bemutatott eljárás szükséges.

# IV. CIKK\_PROBA – pontosan 128 KB kezdeti hely és további 128 KB

A feladat célja annak megfigyelése, hogyan befolyásolja a `PCTFREE` beállítás azt, hogy egy adatblokkban hány sort lehet elhelyezni.

## 1. A tábla létrehozása

sql
```
CREATE TABLE cikk_proba
TABLESPACE example
PCTFREE 10
STORAGE (
    INITIAL 128K
    NEXT 128K
)
AS
SELECT *
FROM nikovits.cikk
WHERE 1 = 0;
```

A `WHERE 1 = 0` miatt a `CIKK` oszlopszerkezetét átvesszük, de egyetlen sort sem másolunk át.

Fontos, hogy a `CREATE TABLE ... AS SELECT` nem másolja át automatikusan a forrástábla összes megszorítását, indexét és triggerét.

Az `INITIAL 128K` az első extent kívánt méretét adja meg, a `NEXT 128K` pedig a következő extent kívánt méretét.

## 2. További 128 KB lefoglalása

sql
```
ALTER TABLE cikk_proba
ALLOCATE EXTENT (SIZE 128K);
```

Ezzel manuálisan további helyet kérünk a táblának.

Fontos: a tényleges extentméretet az Oracle táblatér-kezelési beállításai is befolyásolhatják. A lefoglalt méretet ellenőrizd a `DBA_EXTENTS` nézetben:

sql
```
SELECT segment_name,
       extent_id,
       bytes,
       blocks
FROM dba_extents
WHERE owner = USER
  AND segment_name = 'CIKK_PROBA'
ORDER BY extent_id;
```

## 3. A `PCTFREE` jelentése

- `PCTFREE 10`: a blokkban a hely körülbelül 10%-át az Oracle fenntartja a meglévő sorok későbbi növekedésére.
- `PCTFREE 40`: a blokk nagyobb részét fenntartja a későbbi növekedés számára, így általában kevesebb új sor fér el benne.

A `PCTFREE` nem azt jelenti, hogy a blokk pontosan 10 vagy 40 százalékát mindig üresen tartja az Oracle. Ez a beszúrások és a későbbi sorfrissítések viselkedését is befolyásolja.

A második esetben újra létre kell hozni a táblát, mert a `PCTFREE` értéket a létrehozáskor akarjuk megváltoztatni:

sql
```
DROP TABLE cikk_proba PURGE;

CREATE TABLE cikk_proba
TABLESPACE example
PCTFREE 40
STORAGE (
    INITIAL 128K
    NEXT 128K
)
AS
SELECT *
FROM nikovits.cikk
WHERE 1 = 0;

ALTER TABLE cikk_proba
ALLOCATE EXTENT (SIZE 128K);
```

## 4. Hogyan ellenőrizhető, melyik blokkban hány sor van?

sql
```
SELECT DBMS_ROWID.ROWID_TO_ABSOLUTE_FNO(
           ROWID, USER, 'CIKK_PROBA'
       ) AS file_id,
       DBMS_ROWID.ROWID_BLOCK_NUMBER(ROWID) AS block_id,
       COUNT(*) AS darab
FROM cikk_proba
GROUP BY
    DBMS_ROWID.ROWID_TO_ABSOLUTE_FNO(
        ROWID, USER, 'CIKK_PROBA'
    ),
    DBMS_ROWID.ROWID_BLOCK_NUMBER(ROWID)
ORDER BY file_id, block_id;
```

Ez a lekérdezés csak a sorokat ténylegesen tartalmazó blokkokat mutatja. Azt, hogy az első blokk valóban megtelt-e, illetve hogy a másodikban pontosan egy sor van-e, a konkrét sorméret és az Oracle blokkkezelése alapján kell ellenőrizni.

A feladatban kért pontos feltétel teljesítéséhez a beszúró PL/SQL-programot a tényleges táblaoszlopokhoz kell igazítani. Mivel a `NIKOVITS.CIKK` oszlopainak listája nem szerepel a feladatban, nem lenne helyes kitalált oszlopértékekkel működő, általános beszúróprogramot megadni.

# V. 4. feladat – A `NIKOVITS.ELADASOK` tábla sorának fizikai helye (csak ULLMAN)

A keresett sor feltétele:

sql
```
szla_szam = 100
```

## 1. Melyik adatfájlban, melyik blokkban és hányadik sorpozícióban van?

sql
```
SELECT d.file_name AS fajlnev,
       DBMS_ROWID.ROWID_BLOCK_NUMBER(e.rid) AS blokk_id,
       DBMS_ROWID.ROWID_ROW_NUMBER(e.rid) AS sorszam
FROM (
    SELECT ROWID AS rid
    FROM nikovits.eladasok
    WHERE szla_szam = 100
) e
JOIN dba_data_files d
  ON d.file_id = DBMS_ROWID.ROWID_TO_ABSOLUTE_FNO(
                     e.rid,
                     'NIKOVITS',
                     'ELADASOK'
                 );
```

### Magyarázat

A `ROWID` segítségével meghatározzuk a sor fizikai helyét:

- `ROWID_TO_ABSOLUTE_FNO`: az adatfájl azonosítója.
- `ROWID_BLOCK_NUMBER`: a blokkszám.
- `ROWID_ROW_NUMBER`: a blokkon belüli sorpozíció.
- `DBA_DATA_FILES.FILE_NAME`: a fájl tényleges neve.

Ha több sorra is illeszkedik a feltétel, a lekérdezés mindegyik fizikai helyét visszaadja.

## 2. Melyik adatobjektumban van a sor?

sql
```
SELECT DISTINCT
       o.owner,
       o.object_name,
       o.object_type,
       o.data_object_id AS obj_id
FROM nikovits.eladasok e
JOIN dba_objects o
  ON o.data_object_id = DBMS_ROWID.ROWID_OBJECT(e.ROWID)
WHERE e.szla_szam = 100
  AND o.owner = 'NIKOVITS';
```

### Magyarázat

A `ROWID_OBJECT` a sor `ROWID`-jából kinyeri az adatobjektum azonosítóját. Ezt összekapcsoljuk a `DBA_OBJECTS.DATA_OBJECT_ID` oszlopával.

Ha a `ELADASOK` partícionált tábla, az eredmény a táblapartíció nevét és `TABLE PARTITION` objektumtípusát is tartalmazhatja, nem feltétlenül a teljes tábla nevét.

Az objektumazonosító nem feltétlenül azonos az `OBJECT_ID` értékkel: fizikai sorok azonosításához a `DATA_OBJECT_ID` a fontos.

# VI. 5. feladat – A `NUM_OF_ROWS` PL/SQL-procedúra

Ez a másik pluszpontért megoldandó feladat.

Követelmény: a `NIKOVITS.TABLA_123` táblához tartozó minden lefoglalt adatblokkot ki kell írni, akkor is, ha abban nulla sor van. A kimenet alakja:

text
```
FILE_ID;BLOKK_ID->DARAB;
```

Például:

text
```
2;563->306;
```

## Teljes megoldás

sql
```

CREATE OR REPLACE PROCEDURE num_of_rows
IS
BEGIN
    FOR r IN (
        WITH allocated_blocks AS (
            SELECT e.file_id,
                   e.block_id + LEVEL - 1 AS block_id
            FROM dba_extents e
            WHERE e.owner = 'NIKOVITS'
              AND e.segment_name = 'TABLA_123'
              AND e.segment_type = 'TABLE'
            CONNECT BY LEVEL <= e.blocks
                   AND PRIOR e.rowid = e.rowid
                   AND PRIOR SYS_GUID() IS NOT NULL
        ),
        actual_rows AS (
            SELECT DBMS_ROWID.ROWID_TO_ABSOLUTE_FNO(
                       t.ROWID, 'NIKOVITS', 'TABLA_123'
                   ) AS file_id,
                   DBMS_ROWID.ROWID_BLOCK_NUMBER(t.ROWID) AS block_id,
                   COUNT(*) AS darab
            FROM nikovits.tabla_123 t
            GROUP BY
                DBMS_ROWID.ROWID_TO_ABSOLUTE_FNO(
                    t.ROWID, 'NIKOVITS', 'TABLA_123'
                ),
                DBMS_ROWID.ROWID_BLOCK_NUMBER(t.ROWID)
        )
        SELECT b.file_id,
               b.block_id,
               NVL(a.darab, 0) AS darab
        FROM allocated_blocks b
        LEFT JOIN actual_rows a
          ON a.file_id = b.file_id
         AND a.block_id = b.block_id
        ORDER BY b.file_id, b.block_id
    )
    LOOP
        DBMS_OUTPUT.PUT_LINE(
            r.file_id || ';' ||
            r.block_id || '->' ||
            r.darab || ';'
        );
    END LOOP;
END;
/
```

## A procedúra működése

### 1. Az összes lefoglalt blokk előállítása

sql
```
SELECT e.file_id,
       e.block_id + LEVEL - 1 AS block_id
FROM dba_extents e
```

A `DBA_EXTENTS` egy extent kezdőblokkját és blokkszámát adja meg. Ha egy extent például a 500-as blokktól indul, és 8 blokkot tartalmaz, akkor a 500–507 közötti blokkokat kell előállítani.

A `CONNECT BY LEVEL <= e.blocks` minden extenthez előállítja a szükséges blokkszámú sort.

### 2. A tényleges sorok megszámlálása

sql
```
SELECT ...,
       COUNT(*) AS darab
FROM nikovits.tabla_123 t
GROUP BY ...
```

Ez az al-lekérdezés csak a sorokat tartalmazó blokkokat adja vissza, és minden blokkhoz kiszámolja a sorok számát.

### 3. Miért kell `LEFT JOIN`?

sql
```
LEFT JOIN actual_rows a
  ON a.file_id = b.file_id
 AND a.block_id = b.block_id
```

A bal oldalon minden lefoglalt blokk szerepel. Ha egy blokkban nincs sor, akkor a jobb oldali `actual_rows` nézetben nincs hozzá illeszkedő rekord.

Ezért a hiányzó értéket nullával helyettesítjük:

sql
```
NVL(a.darab, 0)
```

Ez biztosítja, hogy az üres blokkok is megjelenjenek.

### 4. A kimenet pontos formázása

sql
```
DBMS_OUTPUT.PUT_LINE(
    r.file_id || ';' ||
    r.block_id || '->' ||
    r.darab || ';'
);
```

A `||` karakterláncokat fűz össze. A pontosvesszők és a nyíl a feladat által kért formátumot követik.

## Futtatás és ellenőrzés

sql
```
SET SERVEROUTPUT ON;

EXECUTE num_of_rows();

EXECUTE check_plsql('num_of_rows()');
```

Fontos megjegyzés a hatékonyságról: a fenti eljárás SQL-ben csoportosítja a sorokat, és nem futtat külön `COUNT(*)` lekérdezést minden egyes blokkra. Ez lényegesen hatékonyabb nagy táblák esetén.

A `CONNECT BY`-os megoldás Oracle-környezetben a szokásos extentbontási módszer, de az értékelés előtt ellenőrizd, hogy az adott Oracle-verzió és a tábla jogosultságai mellett a lekérdezés hibamentesen fut-e.

# VII. 6. feladat – A `ROWID` és az `EXCEPTIONS` tábla

A feladat azt mutatja be, hogyan lehet azonosítani azokat a sorokat, amelyek megsértenek egy egyediségi vagy más megszorítást.

## 1. Az `EXCEPTIONS` tábla létrehozása

A feladatban megadott definíció:

sql
```
CREATE TABLE exceptions (
    row_id ROWID,
    owner VARCHAR2(30),
    table_name VARCHAR2(30),
    constraint VARCHAR2(30)
);
```

Ha a tábla már létezik, előbb ellenőrizd, hogy szükséges-e törölni vagy újra felhasználni.

## 2. Teszttábla létrehozása hibás adatokkal

sql
```
CREATE TABLE ex_test (
    id NUMBER,
    value NUMBER
);

INSERT INTO ex_test VALUES (1, 100);
INSERT INTO ex_test VALUES (1, 200);
INSERT INTO ex_test VALUES (2, 300);

COMMIT;
```

Az `id` értéke kétszer szerepel `1`-ként. Ez megsérti az elsődleges kulcs egyediségét.

## 3. A megszorítás létrehozása és ellenőrzése

Először letiltott állapotban hozzuk létre a megszorítást:

sql
```
ALTER TABLE ex_test
ADD CONSTRAINT ex_test_pk PRIMARY KEY (id)
DISABLE;
```

Ezután megpróbáljuk engedélyezni és validálni:

sql
```
ALTER TABLE ex_test
ENABLE VALIDATE CONSTRAINT ex_test_pk
EXCEPTIONS INTO exceptions;
```

Az engedélyezés várhatóan hibával végződik, mert a tábla két azonos `id` értéket tartalmaz. Az `EXCEPTIONS` táblába bekerülnek a megszorítást sértő sorok `ROWID`-jai.

## 4. A hibás sorok megjelenítése

sql
```
SELECT e.owner,
       e.table_name,
       e.constraint,
       t.id,
       t.value,
       t.ROWID
FROM exceptions e
JOIN ex_test t
  ON t.ROWID = e.row_id
WHERE e.table_name = 'EX_TEST';
```

### Magyarázat

- Az `EXCEPTIONS.ROW_ID` tartalmazza a hibás sor `ROWID`-ját.
- A `ROWID` segítségével közvetlenül azonosítható a tábla adott sora.
- A `JOIN` visszakapcsolja a hibajegyzéket a tényleges táblához.
- A `WHERE` csak az `EX_TEST` táblához tartozó hibákat jeleníti meg.

Az Oracle nem feltétlenül minden egyes hibás sorhoz ad külön bejegyzést minden megszorításnál; az eredmény a megszorítás típusától és az ellenőrzés módjától is függhet.

A feladat végén a tesztobjektumok eltávolíthatók:

sql
```
DROP TABLE ex_test PURGE;
DROP TABLE exceptions PURGE;
```

Csak akkor futtasd ezeket, ha az objektumokra már nincs szükséged, és biztosan a saját teszttábláidat törlöd.

# VIII. Index létrehozása és a lekérdezések gyorsítása

A feladatlap példája:

sql
```
SET SERVEROUTPUT ON;

EXECUTE time_limit(2);

CREATE INDEX customers_idx
ON customers(cust_id);

EXECUTE time_limit(2);

DROP INDEX customers_idx;
```

## Mit várunk?

A `time_limit(2)` sokszor keresi a `CUSTOMERS` tábla adott `CUST_ID` értékét.

Index nélkül az Oracle-nek gyakran sok sort kell átvizsgálnia, mert nem tudja közvetlenül megtalálni a keresett rekordot.

A `CUSTOMERS(CUST_ID)` index segítségével az Oracle hatékonyabban keresheti meg az adott azonosítót.

Az index előnye különösen akkor jelentős, ha:

- sok rekord van a táblában;
- a lekérdezés egyedi vagy kevés sort keres;
- az indexelt oszlop szerepel a `WHERE` feltételben;
- az optimalizáló az index használatát választja.

Az indexnek azonban ára van: helyet foglal, és az `INSERT`, `UPDATE`, `DELETE` műveleteknek is karban kell tartaniuk.

# IX. Gyors összefoglaló a beadáshoz

| Feladat | Legfontosabb Oracle-objektum vagy technika |
| --- | --- |
| 1. Lefoglalt blokkok | `DBA_EXTENTS`, `DBA_SEGMENTS` |
| 2. Sorokat tartalmazó blokkok | `ROWID`, `DBMS_ROWID` |
| 3. Sorok száma blokkonként | `GROUP BY` fájl- és blokkazonosító szerint |
| `CIKK_PROBA` | `CREATE TABLE`, `STORAGE`, `PCTFREE`, `ALLOCATE EXTENT` |
| 4. `ELADASOK` fizikai helye | `ROWID_TO_ABSOLUTE_FNO`, `ROWID_BLOCK_NUMBER`, `ROWID_ROW_NUMBER` |
| 4. Adatobjektum | `ROWID_OBJECT`, `DBA_OBJECTS.DATA_OBJECT_ID` |
| 5. `NUM_OF_ROWS` | `DBA_EXTENTS`, `LEFT JOIN`, `NVL`, `DBMS_OUTPUT` |
| 6. Hibás sorok | `EXCEPTIONS`, `ROWID`, `ENABLE VALIDATE` |
| Indexpélda | `CREATE INDEX`, `DROP INDEX`, futási idő összehasonlítása |

A két legfontosabb tanulság:

1. A lefoglalt blokkok száma nem ugyanaz, mint a sorokat tartalmazó blokkok száma. A `DBA_EXTENTS` a lefoglalt helyet, a `ROWID`-k alapján végzett csoportosítás a ténylegesen használt blokkokat mutatja.
2. A `ROWID` fizikai helyet azonosít, nem üzleti kulcsot. Ha egy sort a `ROWID`-ja alapján megtalálunk, abból az Oracle segédcsomagjával kinyerhetjük a fájl-, blokk- és sorpozíciót, majd a `DATA_OBJECT_ID` segítségével az adatobjektumot is.