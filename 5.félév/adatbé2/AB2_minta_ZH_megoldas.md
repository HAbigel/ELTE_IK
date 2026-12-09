# Adatbázisok II. – 2. minta ZH megoldása

Forrás: `zh2_minta.pdf`, `ab2_feladat8_help(1).txt`, `ab2_feladat9_mo(1).txt`, `ab2_feladat10_mo(1).txt`, `tervek3.txt`, [oktatói honlap](https://people.inf.elte.hu/nikovits/AB2/).

**Státusz:** az 1–4. feladat teljes megoldása ellenőrizve, a 6–7. feladat SQL-je és célterve megadva. Az Oracle-adatbázist innen nem tudom futtatni, ezért a tényleges eredményeket és generált terveket neked kell kimásolni. Az 5. feladat eredeti részletes kiírása nem volt letölthető; az alábbi eljárás működésre szánt, de nem tesztelt kiindulás, nem igazolt teljes megoldás.

## 1. Naplózás (10 pont)

### a) REDO
```text
<start T>
<T,A,11>
<start U>
<U,B,21>
<T,A,31>
<start V>
<U,D,81>
<T,C,51>
<U,B,41>
<V,E,51>
<U,D,51>
<COMMIT V>
<COMMIT U>
<T,A,51>
<END V>
<T,C,61>
```

A számok új értékek. T: nincs COMMIT, ezért kihagyjuk. V: COMMIT és END van, ezért kihagyjuk. U: COMMIT van, END nincs, tehát előrefelé újrajátsszuk **az összes** U-módosítást.

```text
WRITE(B,21)   <- <U,B,21>
OUTPUT(B)
WRITE(D,81)   <- <U,D,81>
OUTPUT(D)
WRITE(B,41)   <- <U,B,41>
OUTPUT(B)
WRITE(D,51)   <- <U,D,51>
OUTPUT(D)
<END U>       <- <COMMIT U>
FLUSH LOG
```

A kurzus megoldása szerint a `<ABORT T>` opcionálisan beírható a FLUSH LOG elé. V-re nincs teendő. U végleges B=41, D=51. Nem csak az utolsó két módosítást írjuk le, mert a feladat a napló szerinti műveleteket kéri.

### b) UNDO
```
<start T>
<T,E,52>
<abort T>
<start U>
<U,A,17>
<start V>
<V,B,23>
<U,A,37>
<V,D,85>
<U,C,44>
<V,B,43>
<V,D,55>
<COMMIT V>
<U,A,57>
<U,C,64>
```

A számok régi értékek. T már ABORT, V COMMIT; egyikhez sem nyúlunk. U aktív volt a hibakor. Hátulról előre haladunk, kizárólag U rekordjain.

```text
WRITE(C,64)   <- <U,C,64>
OUTPUT(C)
WRITE(A,57)   <- <U,A,57>
OUTPUT(A)
WRITE(C,44)   <- <U,C,44>
OUTPUT(C)
WRITE(A,37)   <- <U,A,37>
OUTPUT(A)
WRITE(A,17)   <- <U,A,17>
OUTPUT(A)
<ABORT U>     <- <start U>
FLUSH LOG
```

U módosításai előtti értékek: A=17, C=44.

## 2. Ütemezések száma (8 pont)

Jelölés: `a=R1(A), b=W1(A), c=W1(C), d=R1(B)`; `e=R2(A), f=W2(B), g=W2(A)`.

### a) Összes ütemezés

A két tranzakció belső sorrendjét meg kell őrizni: `7!/(4!·3!) = 35`.

### b) Soros ütemezések

`2! = 2` (T1,T2 és T2,T1).

### c) T1,T2-vel konfliktus-ekvivalensek

A tranzakción belüli sorrenden kívül a keresztkonfliktusok: `a<g`, `b<e`, `b<g`, `d<f`. Az első és harmadik feltétel következik a `b<e` és belső sorrendekből. Az első két helyen a,b kell álljon; f csak d után, g csak f után jöhet. Az e művelet a c,d pár előtt, között vagy után lehet.

```text
abcd efg   (1111222)
abce dfg   (1112122)
abec dfg   (1121122)
```

**3 ütemezés.**

### d) Konfliktus-sorbarendezhetők

A fordított irányban `g<a`, `e<b`, `g<b`, `f<d` kell. Mivel e<f<g<a<b<c<d, csak az `efgabcd` lehet jó. Ez 1 darab, az előző 3-mal nem fed át, mert van konfliktus.

**3+1=4.** A másik 31 ütemezésben mindkét irányú él létezik. A számokat az összes 35 interleaving programozott felsorolásával is ellenőriztem.

## 3. Megelőzési gráf (8 pont)

Szabály: eltérő tranzakció, azonos elem, legalább az egyik WRITE. Nyíl a korábbi művelet tranzakciójától a későbbi felé.

### a)

| Él | Indok |
|---|---|
| 2→3 | R2(C)–W3(C), R2(D)–W3(D) |
| 4→3 | R4(D)–W3(D) |
| 3→1 | W3(C)–R1(C) |

```text
T2 ──┐
     ├──> T3 ──> T1
T4 ──┘
```

Összes topologikus sorrend: **(T2,T4,T3,T1), (T4,T2,T3,T1)**.

### b)

| Él | Indok |
|---|---|
| 4→1 | R4(A)–W1(A) |
| 1→3 | W1(B)–R3(B) |
| 4→2 | W4(C)–R2(C) |
| 4→3 | R4(D)–W3(D) |

```text
T4 ──> T1 ──> T3
 │            ↑
 ├────────────┘
 └──> T2
```

T4 mindenképpen első, utána T1 előzi T3-at, T2 szabadon helyezhető. **(T4,T1,T2,T3), (T4,T1,T3,T2), (T4,T2,T1,T3).** A 4→3 tranzitív, de az eredeti gráfban is szerepelnie kell.

## 4. Hiányzó olvasási művelet (8 pont)

`R2(C); W3(D); R3(B); ???; W2(E); R1(D); W3(C); W1(B)`

Már létező élek: 2→3 (C), 3→1 (D). Tehát `2→3→1`. Kört ad bármely új 1→2, 1→3 vagy 3→2 él. Az új olvasás csak írással konfliktusos.

| Írás a meglévő sorban | Helye a ???-hoz képest | Ciklust adó olvasás | Új él |
|---|---|---|---|
| W3(D) | előtte | R2(D) | 3→2 |
| W2(E) | utána | R1(E), R3(E) | 1→2, 3→2 |
| W3(C) | utána | R1(C) | 1→3 |
| W1(B) | utána | nincs | csak 2→1 vagy 3→1 |

**Megoldás: R2(D), R1(E), R3(E), R1(C).** Az A vagy bármely más nem írt elem olvasása nem képez új élt; azonos tranzakció olvasása sem. Az összes jelöltet programmal is ellenőriztem.

## 5. Kötelező feladat – PRINT_HISTOGRAM (10 pont)

A minta előírja a `CALL print_histogram('nikovits','customers','cust_credit_limit');` futtatását és a forráskód + output elküldését. Az eredeti [zh2_kotelezo_feladat.txt](https://people.inf.elte.hu/nikovits/AB2/zh2_kotelezo_feladat.txt) fájl tartalmát nem sikerült elérni; az oszlopdiagram pontos formátuma, előírt skálája, hisztogramtípusok kezelése ezért nem ismert. **A következő vázlatot ne tekintsd a hivatalos feladat teljes megoldásának.** A tananyag `tervek3.txt` alapján endpoint_number kumulatív, különbségeket kell képezni. FREQUENCY hisztogramnál ezek gyakoriságok; más típusoknál nem általánosan pontos sorszámok (pl. HEIGHT BALANCED esetén bucket-egység). Az alábbi egyszerű ASCII-ábra numerikus endpointokat jelenít meg és az adott egységben skáláz.

```sql
SET SERVEROUTPUT ON SIZE UNLIMITED
CREATE OR REPLACE PROCEDURE print_histogram(
    p_owner IN VARCHAR2,
    p_table IN VARCHAR2,
    p_column IN VARCHAR2
) IS
    v_type VARCHAR2(30);
    v_max NUMBER;
    v_found BOOLEAN := FALSE;
BEGIN
    SELECT histogram INTO v_type
    FROM all_tab_col_statistics
    WHERE owner=UPPER(p_owner) AND table_name=UPPER(p_table)
      AND column_name=UPPER(p_column);
    IF v_type = 'NONE' THEN
        DBMS_OUTPUT.PUT_LINE('Nincs hisztogram.');
        RETURN;
    END IF;
    SELECT MAX(delta) INTO v_max FROM (
        SELECT endpoint_number - LAG(endpoint_number,1,0)
                   OVER (ORDER BY endpoint_number) delta
        FROM all_tab_histograms
        WHERE owner=UPPER(p_owner) AND table_name=UPPER(p_table)
          AND column_name=UPPER(p_column)
    );
    DBMS_OUTPUT.PUT_LINE('Histogram: ' || v_type || ' (endpoint delta)');
    FOR r IN (
        SELECT endpoint_value, endpoint_number,
               endpoint_number - LAG(endpoint_number,1,0)
                   OVER (ORDER BY endpoint_number) delta
        FROM all_tab_histograms
        WHERE owner=UPPER(p_owner) AND table_name=UPPER(p_table)
          AND column_name=UPPER(p_column)
        ORDER BY endpoint_number
    ) LOOP
        v_found := TRUE;
        DBMS_OUTPUT.PUT_LINE(TO_CHAR(r.endpoint_value) || ' | ' ||
            RPAD('*', CASE WHEN r.delta > 0 THEN
                 GREATEST(1, ROUND(50*r.delta/NULLIF(v_max,0)))
                 ELSE 0 END, '*') || ' ' || TO_CHAR(r.delta));
    END LOOP;
    IF NOT v_found THEN DBMS_OUTPUT.PUT_LINE('Nincs elerheto endpoint.'); END IF;
EXCEPTION
    WHEN NO_DATA_FOUND THEN DBMS_OUTPUT.PUT_LINE('Oszlop vagy statisztika nem erheto el.');
END;
/
CALL print_histogram('nikovits','customers','cust_credit_limit');
```

SQL Developerben Script futtatás (F5) vagy DBMS Output bekapcsolása. A hivatalos fájl alapján ellenőrizd és módosítsd; a futtatás tényleges kimenetét külön TXT-be másold. Ne módosítsd a NIKOVITS sémájának statisztikáit.

## 6. Hintek (8 pont)

Kapcsolatok: SZALLIT.szkod=SZALLITO.szkod, SZALLIT.pkod=PROJEKT.pkod és SZALLITO.telephely=PROJEKT.helyszin. Nem kell CIKK, a mennyiség a szallit táblában van.

### a) Minden join sort-merge, index nélkül

```sql
SELECT /*+ LEADING(t p s) USE_MERGE(p s) FULL(t) FULL(p) FULL(s) */
       SUM(s.mennyiseg)
FROM nikovits.szallito t, nikovits.projekt p, nikovits.szallit s
WHERE t.telephely=p.helyszin
  AND s.szkod=t.szkod AND s.pkod=p.pkod;
```

Elvárt szerkezet (szemléltetés, SORT JOIN és FILTER helye eltérhet):

```text
SELECT STATEMENT
  SORT AGGREGATE
    MERGE JOIN
      SORT JOIN
        MERGE JOIN
          SORT JOIN
            TABLE ACCESS FULL SZALLITO
          SORT JOIN
            TABLE ACCESS FULL PROJEKT
      SORT JOIN
        TABLE ACCESS FULL SZALLIT
```

### b) Nested loops és hash join, index nélkül

```sql
SELECT /*+ LEADING(t p s) USE_NL(p) USE_HASH(s) FULL(t) FULL(p) FULL(s) */
       SUM(s.mennyiseg)
FROM nikovits.szallito t, nikovits.projekt p, nikovits.szallit s
WHERE t.telephely=p.helyszin
  AND s.szkod=t.szkod AND s.pkod=p.pkod;
```

Elvárt tervvázlat:

```text
SELECT STATEMENT
  SORT AGGREGATE
    HASH JOIN
      NESTED LOOPS
        TABLE ACCESS FULL SZALLITO
        TABLE ACCESS FULL PROJEKT
      TABLE ACCESS FULL SZALLIT
```

Ha a HASH JOIN oldalai felcserélődnek, ez még teljesíti a 6b követelményét. A hint nem feltétlenül érvényesül: a tényleges tervből ellenőrizd. Mindkét SELECT eredményének azonosnak kell lennie.

## 7. SQL előállítása tervből (8 pont)

**Pontosan ez a terv szerepel a csatolt `ab2_feladat8_help(1).txt` 4. feladatában!** Az ott megadott megoldás:

```sql
SELECT /*+ FULL(sz) */ SUM(mennyiseg), ckod
FROM nikovits.szallit sz, nikovits.szallito szto, nikovits.projekt p
WHERE sz.pkod=p.pkod AND sz.szkod=szto.szkod AND szto.szkod=15
  AND helyszin='Szeged' AND telephely='Pecs'
GROUP BY ckod HAVING ckod>100;
```

Ha a fenti nem ad megfelelő tervet a jelenlegi Oracle-ben, próbálj explicit hinteket és aggregált HAVING-et (más lekérdezés is jó, itt a terv a cél):

```sql
SELECT /*+ LEADING(t p s) INDEX(t SZO_SZKOD) FULL(p) FULL(s)
           USE_NL(p) USE_HASH(s) NO_SWAP_JOIN_INPUTS(s) */
       s.ckod, SUM(s.mennyiseg)
FROM nikovits.szallito t, nikovits.projekt p, nikovits.szallit s
WHERE t.szkod=15 AND t.telephely=p.helyszin
  AND s.szkod=t.szkod AND s.pkod=p.pkod
GROUP BY s.ckod
HAVING SUM(s.mennyiseg)>100;
```

A HAVING `ckod>100` feltételét az optimalizáló korábbra tolhatja; az aggregált HAVING nagyobb eséllyel hagy FILTER-t a GROUP BY fölött.

Elvárt célterv (nem általam futtatott):

```text
SELECT STATEMENT
  FILTER
    HASH GROUP BY
      HASH JOIN
        NESTED LOOPS
          TABLE ACCESS BY INDEX ROWID SZALLITO
            INDEX UNIQUE SCAN SZO_SZKOD
          TABLE ACCESS FULL PROJEKT
        TABLE ACCESS FULL SZALLIT
```

## 6–7. feladat beadása – futtatási recept

1. Futtasd a kiválasztott SELECT-et, másold ki az eredményét.
2. A SELECT elé írd: `EXPLAIN PLAN SET STATEMENT_ID='ZH6A' FOR` (a többihez ZH6B/ZH7).
3. Futtasd a teljes EXPLAIN PLAN utasítást.
4. Futtasd ezt:

```sql
SELECT plan_table_output
FROM TABLE(DBMS_XPLAN.DISPLAY('PLAN_TABLE','ZH6A','ALL'));
```

Fa alakban csak a művelet/opció/objektumnév (ha a PLAN_TABLE tábla elérhető):

```sql
SELECT LPAD(' ',2*LEVEL-2)||operation||' + '||options||' + '||
       CASE WHEN object_owner IS NOT NULL THEN object_owner||'.' END||object_name AS terv
FROM plan_table
START WITH id=0 AND statement_id='ZH6A'
CONNECT BY PRIOR id=parent_id AND PRIOR statement_id=statement_id
           AND PRIOR plan_id=plan_id
ORDER SIBLINGS BY position;
```

Egyazon statement_id többszöri használata előtt töröld saját régi tervsorait vagy használj új azonosítót. 6a/6b-hez a SELECT + valós eredmény + terv, 7-hez SELECT + valós terv; 5 külön TXT. Ha a 7. terv nem teljesen egyezik, akkor is add be (részpont).
