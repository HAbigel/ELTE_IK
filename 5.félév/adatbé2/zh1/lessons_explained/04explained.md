# Oracle SQL feladatok – megoldások és magyarázatok

Az alábbi megoldások lefedik a B+ fát, a bitmap indexeket és az Oracle-adatszótárra épülő 8 SQL/PLSQL-feladatot. Az SQL-eket Oracle szintaxisban írom, a papíron megoldandó részeknél pedig a köztes lépéseket is megmutatom.

# I. B+ fa index

A fa egy csomópontja legfeljebb 3 kulcsot és 4 mutatót tárolhat. A levelek a tényleges kulcsokat tartalmazzák, a belső csomópontokban pedig elválasztó kulcsok vannak.

A beszúrási sorrend:

`39, 15, 50, 70, 79, 83, 72, 43, 75, 45, 60, 80`

A megadott szabály szerint a levél kettéosztásakor az összes adatkulcs a levelekben marad, és a jobb oldali levél legkisebb kulcsa kerül fel a szülőbe.

## 1. Az első kettéosztás

A `39, 15, 50, 70` beszúrásakor a levél túlcsordul:

text
```
             50
          /      \
      [15,39]   [50,70]
```

A `50` elválasztókulcs, és a jobb oldali levélben is megmarad.

## 2. A második kettéosztás

A `79` beszúrásakor a jobb oldali levél túlcsordul:

text
```
                50 | 79
             /      |      \
        [15,39] [50,70] [79]
```

## 3. A harmadik kettéosztás

A `83` beszúrása után:

text
```
                50 | 79
             /      |        \
        [15,39] [50,70] [79,83]
```

Még nincs túlcsordulás, mivel a harmadik levélben két kulcs van.

## 4. A `72` beszúrása

text
```
                50 | 79
             /      |          \
        [15,39] [50,70,72] [79,83]
```

A levélben három kulcs van, ezért ez még megengedett.

## 5. A `43` beszúrása

A bal oldali levélben három kulcs lesz:

text
```
                50 | 79
             /      |          \
    [15,39,43] [50,70,72] [79,83]
```

Ez is szabályos.

## 6. A `75` beszúrása

A középső levélbe kerül:

text
```
                 50 | 79
              /      |             \
     [15,39,43] [50,70,72,75] [79,83]
```

A középső levél túlcsordul, ezért kettéosztjuk:

text
```
                   50 | 72 | 79
              /        |        |       \
     [15,39,43] [50,70] [72,75] [79,83]
```

## 7. A `45` beszúrása

text
```
                   50 | 72 | 79
              /        |        |       \
 [15,39,43,45] [50,70] [72,75] [79,83]
```

A bal oldali levél túlcsordul, kettéosztjuk:

text
```
                    43 | 50 | 72 | 79
                /      |      |      |       \
         [15,39] [43,45] [50,70] [72,75] [79,83]
```

A gyökérben négy kulcs keletkezett, ezért az is túlcsordul. A belső csomópont kettéosztásakor a középső kulcs felkerül az új gyökérbe.

text
```
                       50
                    /      \
                  43        72 | 79
                /    \     /    |    \
          [15,39] [43,45] [50,70] [72,75] [79,83]
```

## 8. A `60` beszúrása

text
```
                       50
                    /      \
                  43        72 | 79
                /    \     /       |       \
          [15,39] [43,45] [50,60,70] [72,75] [79,83]
```

## 9. A `80` beszúrása

text
```
                       50
                    /      \
                  43        72 | 79
                /    \     /       |       \
          [15,39] [43,45] [50,60,70] [72,75] [79,80,83]
```

### Megjegyzés

A B+ fa belső csomópontjainak kulcsai az adatkulcsok másolatai lehetnek. A levélcsúcsokban tárolt adatok és a belső csomópontok elválasztókulcsai ezért nem ugyanazt a szerepet töltik be.

A fenti ábrák a beszúrások fontosabb állapotait mutatják. A belső csomópont kettéosztásánál a középső elválasztókulcs felkerül a szülőbe, a levelek kulcsai pedig a levelekben maradnak.

# II. Bitmap index – 1. feladat

Az adatokban 14 dolgozó szerepel, ezért minden bitvektor 14 bites. Az első bit az 1-es dolgozóhoz (`SMITH`), a 14. bit a 14-es dolgozóhoz (`MILLER`) tartozik.

## a) Bitmap index az `OAZON` oszlopra

A bitvektorban az adott osztályhoz tartozó dolgozókat `1`, az összes többit `0` jelöli.

| Osztályazonosító | Dolgozók | Bitvektor |
| --- | --- | --- |
| 10 | CLARK, KING, MILLER | `00000010100001` |
| 20 | SMITH, JONES, SCOTT, ADAMS, FORD | `10010001001010` |
| 30 | ALLEN, WARD, MARTIN, BLAKE, TURNER, JAMES | `01101100010100` |

Ellenőrzésként minden bitvektorban a `1`-esek számának összege $3+5+6=14$, vagyis minden dolgozó pontosan egy osztályhoz tartozik.

## b) Bitmap műveletek

### Lekérdezés 1

A keresett feltétel:

$$
(\text{BELEPES}=1981 \land \text{FOGLALKOZAS}=\text{CLERK})
$$

$$
\lor\;(\text{OAZON}=20 \land \text{FOGLALKOZAS}=\text{MANAGER})
$$

Az első részben csak `JAMES` (DKOD 12) felel meg mindkét feltételnek. A második részben csak `JONES` (DKOD 4) felel meg mindkettőnek.

A műveletek:

- 1981-es belépés ÉS CLERK bitmap: `AND`
- 20-as osztály ÉS MANAGER bitmap: `AND`
- A két eredmény egyesítése: `OR`

A végső bitvektor:

`00010000000100`

A megfelelő nevek: JONES, JAMES.

### Lekérdezés 2

A feltétel:

$$
(\text{BELEPES}\ne1981)
\land(\text{OAZON}=10\lor\text{OAZON}=30)
$$

A nem 1981-ben belépett dolgozók: SMITH, SCOTT, ADAMS és MILLER. Ezek közül csak MILLER dolgozik a 10-es vagy 30-as osztályban.

A végső bitvektor:

`00000000000001`

A megfelelő név: MILLER.

# III. Bitmap index – 2. feladat: szakaszhossz-kódolás

A szakaszhossz-kódolás (run-length encoding, RLE) az egymást követő azonos bitek hosszát tárolja ahelyett, hogy minden bitet külön tárolna.

Például:

`0000111100`

szakaszai:

- négy darab `0`
- négy darab `1`
- két darab `0`

A pontos tömörített kód azonban a feladatban hivatkozott kódolási szabálytól függ: a szakasz hosszát binárisan, unárisan vagy egy külön bitjelöléssel is lehet tárolni.

A megadott `1111010101001011` kódot ezért csak az `UW_szakaszhossz_kodolas.docx` kódolási szabályának ismeretében lehet egyértelműen visszafejteni. Nem lenne helyes találomra feltételezni a bitcsoportok jelentését.

# IV. Bitmap index – 3. feladat

Minden bitpozíció egy dolgozónak felel meg, összesen 10 dolgozóval.

## a) Hány dolgozó van a 10-es osztályon?

A 10-es osztály bitvektora:

`1000100001`

A benne található `1`-esek száma 3.

Válasz: 3 dolgozó.

## b) Hány dolgozónak magasabb a fizetése 2500-nál a 30-as osztályon?

A 2500-nál nagyobb fizetések a 3000-es és 4000-es fizetéshez tartoznak.

A két bitmap `OR` művelete:

text
```
3000: 1000001100
4000: 0001000010
OR:   1001001110
```

Ezt össze kell metszeni a 30-as osztály bitmapjével:

text
```
Fizetés > 2500: 1001001110
OAZON = 30:     0001010110
AND:            0001000110
```

Az eredményben három `1` szerepel.

Válasz: 3 dolgozó.

## c) Mennyi az átlagfizetés a 10-es osztályon?

A 10-es osztály bitmapje:

`1000100001`

Ez az 1., 5. és 10. dolgozót jelöli. A fizetési bitmapek alapján:

- 1. dolgozó: 3000
- 5. dolgozó: 2000
- 10. dolgozó: 2000

Így az átlag:

$$
\frac{3000+2000+2000}{3}=2333{,}33
$$

Válasz: 2333,33.

# V. Bitmap index – 4. feladat

Adatok:

- $T(R)=1000$: a tábla 1000 sort tartalmaz.
- $V(R,A)=20$: az `A` oszlopban 20 különböző érték fordul elő.

## a) Hány bitvektor van az indexben?

Egy különböző oszlopértékhez egy bitvektor tartozik.

$$
\boxed{20}
$$

## b) Hány darab `1`-es van összesen?

Minden sor pontosan egy értéket vesz fel az `A` oszlopban, ezért minden sorhoz pontosan egy bitmapben tartozik `1`.

$$
\boxed{1000}
$$

## c) Átlagosan hány `0`-ás bit van egy bitvektorban?

A teljes bitmap index bitjeinek száma:

$$
20\cdot1000=20000
$$

Ebből 1000 darab `1`-es, tehát:

$$
20000-1000=19000
$$

Egy bitvektorra átlagosan:

$$
\frac{19000}{20}=\boxed{950}
$$

Válasz: átlagosan 950 darab nulla bitvektoronként.

# VI. Oracle indexek – előkészítés

A következő feladatok az Oracle adatszótárának nézeteit használják:

- `DBA_INDEXES`: indexek tulajdonságai, típusa, tulajdonosa.
- `DBA_IND_COLUMNS`: az indexelt oszlopok sorrendje és neve.
- `DBA_IND_EXPRESSIONS`: a függvényalapú indexek kifejezései.
- `DBA_TAB_COLUMNS`: a táblák oszlopai.
- `DBA_EXTENTS`: a lefoglalt extentek.
- `DBA_SEGMENTS`: a szegmensek mérete.

A `DBA_` nézetekhez megfelelő jogosultság kell. Ha nincs ilyen hozzáférésed, a saját objektumaidhoz tartozó `USER_` nézetek, illetve a hozzáférhető objektumokra vonatkozó `ALL_` nézetek használhatók, de ezek nem feltétlenül adják vissza az egész adatbázis adatait.

## **Szakaszhossz-kódolás (tömörített bittérkép)**

**Lényege:** ahelyett, hogy minden egyes 0-t eltárolnánk, csak azt tároljuk, hogy két 1-es között hány darab 0 található. Így a sok nullát tartalmazó bitvektorok kevesebb helyet foglalhatnak.

### **1. Kódolás szabályai**

Minden szakasz esetén:

1. Megszámoljuk az 1-es előtti nullákat (`i`).
2. Átváltjuk `i`-t bináris számrendszerbe.
3. Megnézzük, hány bitből áll a bináris alak (`j`).
4. Leírunk `j−1` darab 1-est, majd egy 0-t.
5. Utánaírjuk `i` bináris alakját.

UW_szakaszhossz_kodolas.docx

| Nullák száma (i) | Bináris alak | Előtag | Kód        |
| ---------------- | ------------ | ------ | ---------- |
| 0                | 0            | 0      | `00`       |
| 1                | 1            | 0      | `01`       |
| 2                | 10           | 10     | `1010`     |
| 3                | 11           | 10     | `1011`     |
| 4                | 100          | 110    | `110100`   |
| 7                | 111          | 110    | `110111`   |
| 13               | 1101         | 1110   | `11101101` |

### **2. Példa – kódolás**

Legyen az eredeti bitvektor: `000000010001100`

Felosztjuk 1-esekkel végződő szakaszokra:

00000001

7 db 0

0001

3 db 0

1

0 db 0

00

Elhagyjuk

## **7, 3, 0**

**110**

111

**10**

11

**0**

0

Színes: előtag · Fekete: bináris értékVégeredmény

# **110111101100**

15 bit → 12 bit

A bitvektor végén található nullákat nem kell kódolni, mert a rekordok számának ismeretében visszaállíthatók.

### **3. Példa – visszafejtés**

Kódolt bitvektor: `110111101100`

Mindig az első 0-ig olvasunk, **azt is beleszámítva**. Ez megadja, hogy hány következő bitet kell értelmeznünk.

| Előtag | Következő bitek száma | Bináris érték | Visszaállított szakasz |
| ------ | --------------------- | ------------- | ---------------------- |
| `110`  | 3                     | 111 = 7       | `00000001`             |
| `10`   | 2                     | 11 = 3        | `0001`                 |
| `0`    | 1                     | 0 = 0         | `1`                    |

Összefűzzük a szakaszokat, majd szükség esetén kipótoljuk a végén nullákkal.&#x20;

UW_szakaszhossz_kodolas.docx



Eredmény: `000000010001100`

### **Amit a ZH-ra jegyezz meg**

- **Kódolás:** nullák száma → bináris alak → előtag hozzáadása.
- **Dekódolás:** első nulláig olvasás → ugyanannyi további bit beolvasása → ennyi nulla, majd egy 1-es.
- A záró nullákat nem kódoljuk.
- Akkor igazán hatékony, ha sok a nulla és kevés az egyes.

## 1. Mely tábláknak van csökkenő sorrendben indexelt oszlopuk?

sql
```
SELECT DISTINCT
       table_owner AS owner,
       table_name
FROM dba_ind_columns
WHERE descend = 'DESC'
ORDER BY table_owner, table_name;
```

### Magyarázat

A `DESCEND` oszlop értéke `DESC`, ha az indexelt oszlop csökkenő sorrendű.

A `DISTINCT` azért szükséges, mert ugyanahhoz a táblához több ilyen index vagy oszlop is tartozhat.

### Miért furcsa az oszlopnév?

Csökkenő sorrendű és függvényalapú indexek esetén az Oracle belső, generált oszlopnevet is mutathat, például `SYS_NC00007$`.

A tényleges kifejezés megkeresése:

sql
```
SELECT index_owner,
       index_name,
       table_owner,
       table_name,
       column_position,
       column_expression
FROM dba_ind_expressions
WHERE index_owner = 'NIKOVITS'
ORDER BY index_name, column_position;
```

A `DBA_IND_EXPRESSIONS.COLUMN_EXPRESSION` tartalmazza az indexelt kifejezést, amennyiben az index függvényalapú.

## 2. Mely indexek legalább 9 oszloposak?

sql
```
SELECT owner,
       index_name,
       table_owner,
       table_name,
       COUNT(*) AS oszlopok_szama
FROM dba_ind_columns
GROUP BY owner, index_name, table_owner, table_name
HAVING COUNT(*) >= 9
ORDER BY owner, index_name;
```

### Magyarázat

Az index minden oszlopához vagy indexelt kifejezéséhez tartozik egy bejegyzés a `DBA_IND_COLUMNS` nézetben.

A `GROUP BY` indexenként csoportosít, a `HAVING COUNT(*) >= 9` pedig csak azokat hagyja meg, amelyek legalább kilenc indexelt oszlopot tartalmaznak.

## 3. A `NIKOVITS.CUSTOMERS` bitmap indexei

sql
```
SELECT owner,
       index_name,
       table_name,
       index_type
FROM dba_indexes
WHERE table_owner = 'NIKOVITS'
  AND table_name = 'CUSTOMERS'
  AND index_type = 'BITMAP'
ORDER BY index_name;
```

### Magyarázat

A `DBA_INDEXES.INDEX_TYPE` oszlopban a bitmap index típusa `BITMAP`. A táblatulajdonos és táblanév alapján csak a keresett tábla indexeit vizsgáljuk.

## 4. Kétoszlopos indexek, amelyek legalább egy függvényalapú kifejezést tartalmaznak

sql
```
SELECT i.owner,
       i.index_name,
       i.table_owner,
       i.table_name
FROM dba_indexes i
JOIN dba_ind_columns c
  ON c.index_owner = i.owner
 AND c.index_name = i.index_name
GROUP BY i.owner, i.index_name, i.table_owner, i.table_name
HAVING COUNT(*) = 2
   AND EXISTS (
       SELECT 1
       FROM dba_ind_expressions e
       WHERE e.index_owner = i.owner
         AND e.index_name = i.index_name
   )
ORDER BY i.owner, i.index_name;
```

### Magyarázat

- A `COUNT(*) = 2` két indexelt oszlopot vagy kifejezést követel meg.
- Az `EXISTS` ellenőrzi, hogy a `DBA_IND_EXPRESSIONS` nézetben van-e bejegyzés az indexhez.
- Így csak a kétoszlopos, legalább egy függvényalapú kifejezést tartalmazó indexek maradnak meg.

## 5. A `NIKOVITS` tulajdonában lévő ilyen indexek kifejezései

sql
```
SELECT i.owner,
       i.index_name,
       i.table_name,
       e.column_position,
       e.column_expression
FROM dba_indexes i
JOIN dba_ind_expressions e
  ON e.index_owner = i.owner
 AND e.index_name = i.index_name
WHERE i.owner = 'NIKOVITS'
  AND i.table_owner = 'NIKOVITS'
  AND i.index_name IN (
      SELECT c.index_name
      FROM dba_ind_columns c
      WHERE c.index_owner = 'NIKOVITS'
      GROUP BY c.index_name
      HAVING COUNT(*) = 2
  )
ORDER BY i.index_name, e.column_position;
```

### Magyarázat

A `COLUMN_EXPRESSION` megmutatja, milyen kifejezés alapján készülnek az index bejegyzései, például `UPPER(DNAME)` vagy `SUBSTR(ENAME,1,3)`.

A `COLUMN_POSITION` megadja a kifejezés helyét az összetett indexben.

A tényleges eredmény az adatbázisban létrehozott indexektől függ.

# VII. Oracle indexek – 6. feladat: `LIST_INDEXES`

A procedúra két paramétert kap:

- `p_owner`: a táblatulajdonos neve.
- `p_table`: a tábla neve.

Minden, a táblához tartozó indexet kiír ábécésorrendben, a méretet bájtban adja meg.

## Teljes PL/SQL-megoldás

sql
```

CREATE OR REPLACE PROCEDURE list_indexes(
    p_owner VARCHAR2,
    p_table VARCHAR2
)
IS
BEGIN
    FOR r IN (
        SELECT i.index_name,
               NVL(
                   (
                       SELECT SUM(s.bytes)
                       FROM dba_segments s
                       WHERE s.owner = i.owner
                         AND s.segment_name = i.index_name
                         AND s.segment_type IN (
                             'INDEX',
                             'INDEX PARTITION',
                             'INDEX SUBPARTITION'
                         )
                   ),
                   0
               ) AS meret
        FROM dba_indexes i
        WHERE i.table_owner = UPPER(p_owner)
          AND i.table_name = UPPER(p_table)
        ORDER BY i.index_name
    )
    LOOP
        DBMS_OUTPUT.PUT_LINE(
            r.index_name || ': ' || r.meret
        );
    END LOOP;
END;
/
```

## Magyarázat

1. A `DBA_INDEXES` segítségével kiválasztjuk a megadott tábla indexeit.
2. Az `UPPER()` biztosítja, hogy a kisbetűs paraméter is működjön. Az Oracle a nem idézőjeles neveket általában nagybetűsen tárolja az adatszótárban.
3. A `DBA_SEGMENTS` tartalmazza a szegmensek méretét a `BYTES` oszlopban.
4. A `SUM(s.bytes)` összeadja a méreteket. Ez a particionált indexek partícióit és alpartícióit is figyelembe veszi.
5. A `NVL(..., 0)` nulla méretet ad, ha nincs megfelelő szegmens.
6. Az `ORDER BY i.index_name` ábécésorrendet biztosít.
7. A `DBMS_OUTPUT.PUT_LINE` állítja elő a kért formátumot: `INDEX_NEV: meret`.

## Tesztelés

sql
```
SET SERVEROUTPUT ON;

EXECUTE list_indexes('nikovits', 'customers');
EXECUTE list_indexes('nikovits', 'emp');

EXECUTE check_plsql(
    'list_indexes(''nikovits'', ''customers'')'
);

EXECUTE check_plsql(
    'list_indexes(''nikovits'', ''emp'')'
);
```

A tényleges indexnevek és méretek az adatbázis tartalmától függnek.

# VIII. Oracle indexek – 7. feladat

Mely tábláknak van legalább egy `DATE` típusú oszlopa, és van rajtuk bitmap index?

sql
```
SELECT DISTINCT
       c.owner,
       c.table_name
FROM dba_tab_columns c
WHERE c.data_type = 'DATE'
  AND EXISTS (
      SELECT 1
      FROM dba_indexes i
      WHERE i.table_owner = c.owner
        AND i.table_name = c.table_name
        AND i.index_type = 'BITMAP'
  )
ORDER BY c.owner, c.table_name;
```

## Magyarázat

- A `DBA_TAB_COLUMNS` megadja az oszlopok típusát és a táblatulajdonost.
- A `DATA_TYPE = 'DATE'` csak a dátum típusú oszlopokat választja ki.
- Az `EXISTS` megvizsgálja, van-e bitmap index az adott táblán.
- A `DISTINCT` megakadályozza, hogy egy tábla többször szerepeljen, például több dátum típusú oszlop esetén.

Az `EXISTS` itt azért hasznos, mert nem az indexek számát akarjuk megadni, hanem azokat a táblákat, amelyek teljesítik a feltételt.

# IX. Oracle indexek – 8. feladat

Mely `NIKOVITS` tulajdonú tábláknak van legalább két extentjük, és nincs rajtuk index?

sql
```
SELECT e.owner,
       e.segment_name AS table_name,
       COUNT(*) AS extentek_szama
FROM dba_extents e
WHERE e.owner = 'NIKOVITS'
  AND e.segment_type = 'TABLE'
  AND NOT EXISTS (
      SELECT 1
      FROM dba_indexes i
      WHERE i.table_owner = e.owner
        AND i.table_name = e.segment_name
  )
GROUP BY e.owner, e.segment_name
HAVING COUNT(*) >= 2
ORDER BY e.segment_name;
```

## Magyarázat

- A `DBA_EXTENTS` minden lefoglalt extenthez tartalmaz egy bejegyzést.
- Az `OWNER = 'NIKOVITS'` csak a megadott felhasználó objektumait vizsgálja.
- A `SEGMENT_TYPE = 'TABLE'` kizárja az indexek és más szegmenstípusok extentjeit.
- A `NOT EXISTS` biztosítja, hogy az adott táblához ne tartozzon index a `DBA_INDEXES` nézetben.
- A `GROUP BY` táblánként csoportosít.
- A `HAVING COUNT(*) >= 2` legalább két extentet követel meg.

Ez a lekérdezés a nem particionált táblákra vonatkozó feladat szokásos megoldása. A particionált tábláknál a tábla partícióinak és alpartícióinak extentjeit is külön figyelembe kell venni.

# X. Szakaszhossz-kódolás – a pontos visszafejtéshez

A korábbi válaszban említett kódolási konvenció valóban szükséges: a `1111010101001011` bitfolyam önmagában nem határozza meg egyértelműen a visszafejtett bitvektort. A feladat a hivatkozott `UW_szakaszhossz_kodolas.docx` dokumentumban definiált kódolást használja.

Ha feltöltöd a dokumentumot vagy bemásolod belőle a szakaszhossz-kódolás szabályát, a két bitvektoros feladatot is pontosan, bitről bitre levezetem.

## Összefoglalás

| Feladat | Megoldás lényege |
| --- | --- |
| B+ fa | Levél- és belső csomópontok szétosztása, elválasztókulcsok felterjesztése |
| Bitmap 1. | Osztály- és foglalkozás-bitmapek `AND`/`OR` műveletei |
| Bitmap 2. | Szakaszhossz-kódolás a megadott kódolási konvenció alapján |
| Bitmap 3. | Bitmapek metszete és a fizetési értékek átlaga |
| Bitmap 4. | 20 vektor, 1000 darab `1`, átlagosan 950 darab `0` vektoronként |
| Indexek 1–5. | `DBA_IND_COLUMNS`, `DBA_IND_EXPRESSIONS`, `DBA_INDEXES` |
| Indexek 6. | `LIST_INDEXES` procedúra, bájtban mért szegmensmérettel |
| Indexek 7. | `DATE` oszlop és bitmap index együttes ellenőrzése |
| Indexek 8. | Legalább két extent és index nélküli `NIKOVITS` táblák |

A beadás előtt a saját Oracle-környezetedben futtasd le a lekérdezéseket, mert a katalógusfeladatok konkrét eredménye az adatbázis objektumaitól és a jogosultságaidtól függ.
