# **Adatbázisok II. – Felkészülés a 2. ZH-ra**

A felkészülés során a csatolt 7–10. gyakorlati anyagokra, azok megoldásaira, a négy végrehajtási tervekkel foglalkozó állományra, a minta ZH-ra, valamint [Nikovits Tibor Adatbázisok 2. honlapjára](https://people.inf.elte.hu/nikovits/AB2/?utm_source=chatgpt.com) támaszkodom.

Mivel azt mondtad, hogy a minta ZH feladattípusainak nagy része a tényleges ZH-ban is szerepelni fog, elsősorban ezeknek a biztos megoldását fogjuk megtanulni, majd átvesszük a lehetséges cserefeladatokat is.

## **1. Mire érdemes koncentrálnod?**

## **A minta ZH ponteloszlása**

Papíros rész

# **34 pont**

Gépes rész

# **26 pont**

1\.

UNDO és REDO naplózás

10 p

2\.

Ütemezések megszámlálása

8 p

3\.

Meg­előzési gráfok

8 p

4\.

Hiányzó művelet meghatározása

8 p

5\.

Kötelező hisztogramos feladat

10 p

6\.

SQL-lekérdezés hintekkel

8 p

7\.

SQL készítése végrehajtási tervből

8 p

| Jegy | Ponthatár | Százalék  |
| ---- | --------- | --------- |
| 1    | 0–23      | 40% alatt |
| 2    | 24–32     | 40%-tól   |
| 3    | 33–41     | 55%-tól   |
| 4    | 42–50     | 70%-tól   |
| 5    | 51–60     | 85%-tól   |

A papíros részre különösen megéri felkészülni: önmagában a minta ZH pontjainak közel 57%-át adja.

**A papíros tananyag tanulási sorrendje:**

| Témakör                             | Tervezett idő | Prioritás    |
| ----------------------------------- | ------------- | ------------ |
| UNDO, REDO helyreállítás            | 5 perc        | Nagyon magas |
| Ütemezések és kombinatorika         | 5 perc        | Nagyon magas |
| Megelőzési gráf, sorbarendezhetőség | 4 perc        | Nagyon magas |
| Hiányzó műveletes feladatok         | 3 perc        | Nagyon magas |
| Zárak, kétfázisúság, holtpont       | 5 perc        | Magas        |
| Ellenőrzőpontok, UNDO/REDO          | 4 perc        | Magas        |
| Konzisztencia, memória és lemez     | 3 perc        | Kiegészítő   |

Fontos: a minta ZH szövege a gépes résznél kifejezetten az oktató honlapját és a Teams-be feltöltött megoldásokat engedélyezi. A saját Markdown-jegyzet használhatóságát a tényleges ZH szabályai szerint ellenőrizd.

## **2. Letölthető tananyagok**

**Minta ZH részletes megoldása⁠**

Mind a hét feladat, levezetések, gráfok, SQL-lekérdezések és beadási útmutató. Az 5. feladathoz egyelőre eljárásvázlat.

**Gépes ZH – kereshető Markdown-segédlet⁠**

Gyorskereső táblázat, Oracle-hintek, végrehajtási tervek, másolható SQL-sablonok, indexek, joinok, hisztogramok és speciális tárolási módok.

**Papíros ZH – tanulási összefoglaló⁠**

Az összes érintett feladattípus, megoldási algoritmusok, képletek, elméleti kérdések, példák és gyakorlófeladatok megoldókulccsal.

**Két fontos észrevétel:**

- A minta ZH 7. feladatának pontosan megfelelő végrehajtási terv és annak megoldása megtalálható a csatolt `ab2_feladat8_help(1).txt` állományban. Ezt beépítettem a megoldásba.
- Az 5. feladat részletes kiírása (`zh2_kotelezo_feladat.txt`) szerepel az oktató honlapján, de a tartalmát nem sikerült letöltenem. Ehhez készítettem egy nem tesztelt PL/SQL-eljárásvázlatot. Élő Oracle-kapcsolat hiányában a gépes feladatok tényleges futási eredményeit és végrehajtási terveit sem tudtam ellenőrizni.

# **3. Papíros ZH – intenzív felkészítés**

## **1. lecke – UNDO és REDO naplózás**

*5 perc · Minta ZH: 10 pont*

### **Miért van szükség naplózásra?**

Tegyük fel, hogy van egy bankszámlád, amelyen 10 000 Ft van. Egy tranzakció módosítani szeretné ezt 15 000 Ft-ra, de közben összeomlik a rendszer.

Két problémánk lehet:

- Olyan módosítás került a lemezre, amelyet még nem véglegesítettünk.
- Olyan módosítást véglegesítettünk, amely még nem került a lemezre.

Az UNDO az első, a REDO a második problémát oldja meg.

### **Hogyan mozognak az adatok?**

| Művelet      | Mit jelent?                               |
| ------------ | ----------------------------------------- |
| `READ(A,t)`  | A beolvasása a lokális t változóba        |
| `t:=t+10`    | Lokális változó módosítása                |
| `WRITE(A,t)` | A módosítása a memóriában                 |
| `INPUT(A)`   | Beolvasás lemezről a memóriába            |
| `OUTPUT(A)`  | Kiírás memóriából a lemezre               |
| `FLUSH LOG`  | Napló kiírása lemezre                     |
| `COMMIT`     | Véglegesítés                              |
| `ABORT`      | Visszavonás                               |
| `END`        | A REDO modellben a teljes lezárás jelzése |

### **UNDO és REDO közötti különbség**

# **UNDO**

Régi értékeket tárol.

Lemezre írás sorrendje:

Régi érték naplózása

OUTPUT

COMMIT

**Helyreállítás:**

- Nem commitolt, nem abortált tranzakciók.
- Hátulról előre.
- ABORT-tal zárjuk.

# **REDO**

Új értékeket tárol.

Lemezre írás sorrendje:

Új érték naplózása

COMMIT

OUTPUT, majd END

**Helyreállítás:**

- Commitolt, de END nélküli tranzakciók.
- Elölről hátra.
- END-del zárjuk.

### **Hogyan oldjuk meg a ZH-feladatot?**

Vegyünk egy példát:

```
<START T>
<T,A,10>
<START U>
<U,B,20>
<T,A,30>
<COMMIT U>
```

Először mindig készíts fejben egy tranzakciós táblázatot:

| Tranzakció | COMMIT | ABORT | END |
| ---------- | ------ | ----- | --- |
| T          | Nem    | Nem   | Nem |
| U          | Igen   | Nem   | Nem |

**Ha UNDO típusú a napló**, akkor T módosításait kell visszavonni, fordított sorrendben.

```
WRITE(A,30)
OUTPUT(A)
WRITE(A,10)
OUTPUT(A)
<ABORT T>
FLUSH LOG
```

**Ha REDO típusú a napló**, akkor U módosításait kell újra végrehajtani.

```
WRITE(B,20)
OUTPUT(B)
<END U>
FLUSH LOG
```

Az órai konvenció szerint REDO esetén opcionálisan az `<ABORT T>` bejegyzést is megadhatjuk.

A legfontosabb, hogy ha egy adatbáziselemet többször módosítottak, akkor a helyes sorrend döntő jelentőségű.

### **Ellenőrizd a tudásodat!**

1\. UNDO naplózásnál mit tárolunk?

Régi értéket

Új értéket

Mindkettőt

Helyes! A módosítás előtti értékre van szükség a visszavonáshoz.

2\. REDO esetén mely tranzakciókat kell helyreállítani?

Amelyeknek nincs COMMIT-juk

Amelyeknek van COMMIT-juk, de nincs END-jük

Az összeset

Helyes! A véglegesített, de még nem biztosan lemezre írt módosításokat kell újrajátszani.

3\. UNDO helyreállításnál milyen irányban járjuk be a naplót?

Elölről hátra

Hátulról előre

Helyes! A legutóbbi módosítás visszavonásával kezdünk.

Helyes válaszok: 3/3

## **2. lecke – Ütemezések megszámlálása**

*5 perc · Minta ZH: 8 pont*

Egy tranzakció több egymás után végrehajtandó műveletből állhat. Különböző tranzakciók műveleteit össze lehet fésülni, de az egyes tranzakciók belső sorrendjét nem változtathatjuk meg.

Például:

```
T1: R1(A); W1(A);
T2: R2(B); W2(B);
```

**Soros ütemezés**

R1(A)

W1(A)

R2(B)

W2(B)

T1 teljesen lefut T2 előtt.

**Nem soros ütemezés**

R1(A)

R2(B)

W1(A)

W2(B)

A műveletek összefésülhetők.

### **A) Hány összes ütemezés van?**

Ezt a képletet kell megjegyezned:

\\[ \boxed{\frac{(n_1+n_2+\dots+n_k)!}{n_1!\cdot n_2!\cdots n_k!}} \\]

Ahol az egyes n-ek az egyes tranzakciók műveleteinek számát jelölik.

A minta ZH-ban T1 négy, T2 három művelettel rendelkezik.

\\[ \frac{7!}{4!\cdot3!}=35 \\]

### **B) Hány soros ütemezés van?**

Csak a tranzakciók száma számít.

\\[ \boxed{k!} \\]

Két tranzakció esetén 2, három tranzakció esetén 6, négy tranzakció esetén 24.

### **Ütemezések kalkulátora – gyakorláshoz**

2 tranzakció3 tranzakció4 tranzakció

T1 műveletei

### **3**

T2 műveletei

### **4**

Összes ütemezés

# **35**

\\(\frac{7!}{3!\cdot4!}\\)

Soros ütemezés

# **2**

\\(2!\\)

### **C) Konfliktus-ekvivalens ütemezések száma**

Ez a nehezebb rész. Először meg kell érteni, hogy mi számít konfliktusnak.

Két művelet akkor konfliktusos, ha egyszerre teljesül három feltétel:

1. Különböző tranzakcióhoz tartoznak.
2. Ugyanazon az adatbáziselemen dolgoznak.
3. Legalább az egyik írási művelet.

| Műveletpár   | Konfliktus?            |
| ------------ | ---------------------- |
| R1(A), R2(A) | Nem                    |
| R1(A), W2(A) | Igen                   |
| W1(A), R2(A) | Igen                   |
| W1(A), W2(A) | Igen                   |
| W1(A), W2(B) | Nem                    |
| R1(A), W1(A) | Nem, azonos tranzakció |

Két ütemezés konfliktus-ekvivalens, ha minden konfliktusos műveletpár sorrendje megegyezik bennük.

Nézzük a gyakorlat egyik feladatát:

```
T1: R1(A); W1(A); R1(B); W1(B);
T2: R2(A); W2(A); R2(B); W2(B);
```

A T1,T2 soros sorrenddel konfliktus-ekvivalens ütemezéseknél:

- A teljes T1-es A-blokk megelőzi a T2-es A-blokkot.
- A teljes T1-es B-blokk megelőzi a T2-es B-blokkot.

Viszont a T1-es B műveletek és a T2-es A műveletek nem konfliktusosak.

### **A hat konfliktus-ekvivalens ütemezés**

Az első és utolsó két művelet helye rögzített, a középső négy változhat.

R1(A)

W1(A)

Rögzített kezdet

R2(A)

W2(A)

R1(B)

W1(B)

R2(B)

W2(B)

Rögzített befejezés

6\. ütemezés / 6

\\[ \frac{4!}{2!\cdot2!}=6 \\]

### **D) Konfliktus-sorbarendezhető ütemezések száma**

Megszámoljuk a T1,T2 sorrenddel konfliktus-ekvivalens ütemezéseket, majd a T2,T1 sorrenddel konfliktus-ekvivalenseket.

A fenti példában:

\\[ 6+6=12 \\]

**Vigyázat:** ha egyáltalán nincs konfliktus a két tranzakció között, akkor minden ütemezés megfelelő, és nem szabad kétszer számolni őket.

A tényleges minta ZH 2. feladatának megoldásai: **35, 2, 3, 4**. A részletes kombinatorikai levezetés megtalálható a mintamegoldásban.

## **3. lecke – Megelőzési gráf**

*4 perc · Minta ZH: 8 pont*

Szerintem ez az egyik legkönnyebben megtanulható feladattípus, mert ugyanazt az algoritmust kell mindig alkalmazni.

### **A megoldási algoritmus**

1. Minden tranzakcióhoz rajzolj egy csúcsot.
2. Csoportosítsd a műveleteket adatbáziselemenként, az eredeti sorrendet megtartva.
3. Keresd meg a konfliktusos műveletpárokat.
4. Rajzolj nyilat a korábbi művelet tranzakciójától a későbbi felé.
5. Ellenőrizd, van-e irányított kör.

Példa:

```
R1(A); R2(A); W2(B); W1(A); R3(B)
```

Az A elemhez tartozó műveletek:

```
R1(A); R2(A); W1(A)
```

R2(A) és W1(A) konfliktusosak, ezért 2 → 1.

A B elemhez tartozó műveletek:

```
W2(B); R3(B)
```

Ezért 2 → 3.

Konfliktus-sorbarendezhető

Összes konfliktus-ekvivalens soros sorrend:

T2

T1

T3

T2

T3

T1

A soros sorrendek meghatározásánál mindig olyan csúcsot válassz következőnek, amelynek már nincs bejövő éle.

### **Mi történik, ha van kör?**

Nem konfliktus-sorbarendezhető

T1-nek T2 előtt és T2-nek T1 előtt is kellene lennie.

**Tétel:** egy ütemezés akkor és csak akkor konfliktus-sorbarendezhető, ha a megelőzési gráfja körmentes.

## **4. lecke – Hiányzó művelet meghatározása**

*3 perc · Minta ZH: 8 pont*

Ez valójában az előző feladattípus fordítottja. Most neked kell olyan műveletet találni, amely konfliktusokat és ezzel irányított kört hoz létre.

Példa az órai anyagból:

```
R1(A); R2(B); ???; W1(C); W2(A)
```

**Első lépés:** rajzold fel a már meglévő gráfot.

R1(A) és W2(A) miatt már van 1 → 2 él.

Ahhoz, hogy kör legyen, szükségünk van egy 2 → 1 élre.

**Második lépés:** keress olyan műveletet, amely létrehozza ezt az élt.

### **Próbálj ki különböző műveleteket!**

R1(A); R2(B);

R2(C)

W1(C); W2(A)

Kör keletkezett!

R2(C) megelőzi W1(C)-t. Ezért létrejön a 2 → 1 él.

**Gyors megoldási trükk:**

Ha a feladat olvasási műveletet kér, akkor csak a meglévő W műveleteket kell vizsgálnod. Ha írási műveletet kér, akkor az R és W műveleteket is.

Nemcsak kétcsúcsú kör létezhet. Ha már van 1 → 2 → 3 út, akkor egy 3 → 1 él is elegendő.

# **Lehetséges cserefeladatok**

Eddig a minta ZH teljes papíros részének feladattípusait átvettük. Most következnek azok, amelyek a 9–10. gyakorlati anyag alapján bekerülhetnek valamelyik mintafeladat helyére.

## **5. lecke – Zárkezelés és kétfázisúság**

*5 perc*

Három különálló fogalmat kell megtanulnod:

| Fogalom                                   | Jelentése                                                          |
| ----------------------------------------- | ------------------------------------------------------------------ |
| Konzisztens tranzakció (záras értelemben) | A tranzakció rendelkezik a szükséges zárral, amikor olvas vagy ír. |
| Jogszerű ütemezés                         | Nem adunk ki egyszerre egymással inkompatibilis zárakat.           |
| Kétfázisú tranzakció                      | Az első unlock után már nem lehet új lock művelet.                 |

### **Kétfázisúság (2PL)**

A függőleges tengely a birtokolt zárak száma. Az első feloldás után már nem szerezhető új zár.

Például:

```
l1(A); R1(A); l1(B); u1(A); W1(B); u1(B)
```

Ez kétfázisú, mert az első unlock után nincs több lock. Attól még lehet olvasni vagy írni egy korábban megszerzett záron.

```
l1(A); R1(A); u1(A); l1(B); W1(B); u1(B)
```

Ez már nem kétfázisú.

### **A legfontosabb elméleti állítások**

| Állítás                                                                              | Igaz? |
| ------------------------------------------------------------------------------------ | ----- |
| Konzisztens, kétfázisú tranzakciók jogszerű ütemezése konfliktus-sorbarendezhető.    | Igaz  |
| Minden jogszerű ütemezés konfliktus-sorbarendezhető, ha a tranzakciók konzisztensek. | Hamis |
| Kétfázisú tranzakcióknál nem alakulhat ki holtpont.                                  | Hamis |

### **Várakozási gráf és holtpont**

T1 zárolja A-t, T2 zárolja B-t. Ezután T1 szeretné zárolni B-t, T2 pedig A-t.

A várakozási gráfban a várakozó tranzakciótól mutat a nyíl a blokkoló tranzakció felé.

Ez nem ugyanaz, mint a megelőzési gráf!

S/X zármodell esetén ezt a táblázatot jegyezd meg:

| Meglévő / igényelt zár | S – olvasási | X – írási |
| ---------------------- | ------------ | --------- |
| S                      | Kompatibilis | Várakozás |
| X                      | Várakozás    | Várakozás |

Csak két megosztott (S) zár fér össze.

## **6. lecke – Ellenőrzőpontok és UNDO/REDO**

*4 perc*

Az ellenőrzőpont (checkpoint) célja, hogy rendszerhiba után ne kelljen a teljes naplót feldolgozni.

Három különböző működés közbeni ellenőrzőpont-képzést kell ismerned.

### **UNDO**

START CKPT(T1,...,Tk) + FLUSH LOG

Megvárjuk a checkpoint kezdetekor aktív tranzakciók befejezését.

END CKPT + FLUSH LOG

### **REDO**

START CKPT(T1,...,Tk) + FLUSH LOG

Lemezre írjuk a checkpoint előtt commitolt tranzakciók még ki nem írt módosításait.

END CKPT + FLUSH LOG

### **UNDO/REDO**

START CKPT(T1,...,Tk) + FLUSH LOG

Lemezre írjuk az összes piszkos puffert.

END CKPT + FLUSH LOG

Az egyszerű ellenőrzőpont-képzésnél nem engedünk új tranzakciót indulni, megvárjuk az aktívak végét, majd `<CKPT>` és `FLUSH LOG` következik.

### **UNDO/REDO naplózás**

Ez a két módszer kombinációja. A naplóban mindkét értéket eltároljuk.

```
<T,A,10,20>
```

A régi érték 10, az új érték 20.

| Tranzakció állapota   | Teendő       |
| --------------------- | ------------ |
| Nincs COMMIT és ABORT | UNDO         |
| COMMIT van, END nincs | REDO         |
| END van               | Nincs teendő |
| ABORT van             | Nincs teendő |

Az ellenőrzőpontok esetén a napló bejárási határait és a befejezetlen checkpoint kezelését is megtalálod a papíros összefoglalóban.

**Memorizáld:** UNDO vár; REDO a korábbi commitoltakat írja ki; UNDO/REDO a piszkos puffereket írja ki.

## **7. lecke – Konzisztencia és naplóbejegyzések előállítása**

*3 perc*

Itt a konzisztencia az adatokra vonatkozó megszorítás teljesülését jelenti.

Például az adatbázisnak mindig teljesítenie kell a következő feltételt:

\\[ 0\leq A\leq B \\]

A tranzakció:

```
A := B+1;
B := A+2;
A := A+1;
```

Kezdetben jelöljük az értékeket a-val és b-vel.

| Művelet   | A   | B   |
| --------- | --- | --- |
| Kezdetben | a   | b   |
| A := B+1  | b+1 | b   |
| B := A+2  | b+1 | b+3 |
| A := A+1  | b+2 | b+3 |

Végül:

\\[ 0\leq b+2\leq b+3 \\]

Tehát a tranzakció megőrzi a konzisztenciát.

Fontos, hogy minden kezdetben szabályos értékre bizonyítani kell a feltételt. Ha azt akarjuk bizonyítani, hogy nem őrzi meg a konzisztenciát, egyetlen ellenpélda is elegendő.

### **Napló előállítása**

Legyen kezdetben A=5 és B=10, a tranzakció pedig:

```
A := A+B;
B := A+B;
A := A-8;
```

UNDO napló:

```
<START T>
<T,A,5>
<T,B,10>
<T,A,15>
<COMMIT T>
```

REDO napló:

```
<START T>
<T,A,15>
<T,B,25>
<T,A,7>
<COMMIT T>
<END T>
```

UNDO/REDO napló:

```
<START T>
<T,A,5,15>
<T,B,10,25>
<T,A,15,7>
<COMMIT T>
<END T>
```

Ezekkel átvettük a csatolt 9–10. gyakorlat papíros témaköreit.

Valószínűleg a **memória- és lemezértékek lépésenkénti meghatározására** gondolsz. Ez a 9. gyakorlatban szereplő **8.1.2. feladat (Ullman könyv, 463. oldal)**.

Ebben egy tranzakció végrehajtását kell követned táblázatos formában, megkülönböztetve a lokális változókat, a memóriapufferben tárolt értékeket és a lemezen tárolt értékeket.

## **Az eredeti órai feladat**

Kezdetben `A = 5`, `B = 10`.

A tranzakció:

```
A := A+B;
B := A+B;
A := A-8;
```

A feladat, hogy egészítsük ki a tranzakciót READ, WRITE, OUTPUT műveletekkel és mutassuk be lépésenként az értékek változását.

### **Az oszlopok jelentése**

| Oszlop | Jelentés                       |
| ------ | ------------------------------ |
| t      | A-hoz használt lokális változó |
| s      | B-hez használt lokális változó |
| M-A    | A értéke a memóriában          |
| M-B    | B értéke a memóriában          |
| D-A    | A értéke a lemezen             |
| D-B    | B értéke a lemezen             |

### **Az órai megoldás**

A félkövér értékek jelzik, hogy az adott lépésben mi változott meg.

| Művelet    | t      | s      | M-A    | M-B    | D-A   | D-B    |
| ---------- | ------ | ------ | ------ | ------ | ----- | ------ |
| Kezdet     | –      | –      | –      | –      | 5     | 10     |
| READ(A,t)  | **5**  | –      | **5**  | –      | 5     | 10     |
| READ(B,s)  | 5      | **10** | 5      | **10** | 5     | 10     |
| t:=t+s     | **15** | 10     | 5      | 10     | 5     | 10     |
| WRITE(A,t) | 15     | 10     | **15** | 10     | 5     | 10     |
| s:=t+s     | 15     | **25** | 15     | 10     | 5     | 10     |
| WRITE(B,s) | 15     | 25     | 15     | **25** | 5     | 10     |
| t:=t-8     | **7**  | 25     | 15     | 25     | 5     | 10     |
| WRITE(A,t) | 7      | 25     | **7**  | 25     | 5     | 10     |
| OUTPUT(A)  | 7      | 25     | 7      | 25     | **7** | 10     |
| OUTPUT(B)  | 7      | 25     | 7      | 25     | 7     | **25** |

Forrás: ab2_feladat9_mo(1).txt, 8.1.2. feladat.&#x20;

ab2_feladat9_mo(1).txt

## **Hogyan kell megoldani?**

Mindössze azt kell tudnod, hogy melyik művelet melyik oszlopot változtatja meg.

| Művelet      | Melyik oszlop változik?                       |
| ------------ | --------------------------------------------- |
| `INPUT(A)`   | M-A                                           |
| `READ(A,t)`  | t (és M-A, ha még be kell olvasni a lemezről) |
| `t:=t+s`     | Csak t                                        |
| `WRITE(A,t)` | Csak M-A                                      |
| `OUTPUT(A)`  | Csak D-A                                      |

**A leggyakoribb hiba:** amikor kiszámolod `t:=t+s` értékét, még sem a memória, sem a lemez nem változik. A WRITE és az OUTPUT külön műveletek!

## **Próbáld meg önállóan!**

Ez is az eredeti órai feladatból származik, a T2 tranzakció:

```
B := A+B;
A := A+B;
B := B+10;
```

Kezdetben ismét A=5 és B=10.

### **Kitölthető gyakorlótáblázat**

Írj minden cellába értéket! A nem definiált értékhez használj kötőjelet.

| Művelet    | t | s | M-A | M-B | D-A | D-B |
| ---------- | - | - | --- | --- | --- | --- |
| READ(A,t)  |   |   |     |     |     |     |
| READ(B,s)  |   |   |     |     |     |     |
| s:=t+s     |   |   |     |     |     |     |
| WRITE(B,s) |   |   |     |     |     |     |
| t:=t+s     |   |   |     |     |     |     |
| WRITE(A,t) |   |   |     |     |     |     |
| s:=s+10    |   |   |     |     |     |     |
| WRITE(B,s) |   |   |     |     |     |     |
| OUTPUT(A)  |   |   |     |     |     |     |
| OUTPUT(B)  |   |   |     |     |     |     |

Ellenőrzés

Ez a feladattípus nem szerepel a minta ZH-ban, viszont az órai anyagban igen, ezért a lehetséges cserefeladatok között mindenképpen számolnék vele. Viszonylag könnyű, szabályalapú feladat, érdemes begyakorolni.

---

# **Mini ZH – javítás és magyarázat**

A válaszaid alapján a **naplózást és a megelőzési gráfokat már jól érted**. Az ütemezések megszámlálását még gyakorolnod kell, a zárkezelésnél két fogalmat felcseréltél, az ellenőrzőpont-képzést pedig még meg kell tanulnod.

## **Eredményed**

Becsült pontszám

## **20 / 30**

66,7% – közepes (3)

1\. UNDO és REDO

5/5

2\. Ütemezések száma

2/5

3\. Megelőzési gráf

5/5

4\. Hiányzó művelet

5/5

5\. Zárkezelés

1/5

6\. Ellenőrzőpontok

0/5

Gyakorlási célú, saját pontozás, nem hivatalos oktatói értékelés. Minden feladatot azonos súllyal számítva.

## **1. UNDO és REDO**

Helyes

Mindkét tranzakció állapotát és mindkét helyreállítási sorrendet helyesen határoztad meg.

### **REDO**

T-t újra végre kell hajtani, mert van COMMIT, de nincs END.

```
WRITE(A,10)
OUTPUT(A)
WRITE(A,15)
OUTPUT(A)
<END T>
FLUSH LOG
```

### **UNDO**

U-t vissza kell vonni, mert nincs COMMIT és ABORT sem.

```
WRITE(B,20)
OUTPUT(B)
<ABORT U>
FLUSH LOG
```

Különösen jó, hogy REDO esetén A mindkét módosítását a megfelelő sorrendben hajtottad végre.

Ez a feladattípus már megy, nem szükséges újratanulnod. A naplózáshoz kapcsolódó elméleti szabályokat viszont még érdemes átismételned.

A REDO-nál az órai megoldás szerint opcionálisan az `<ABORT U>` bejegyzést is hozzáadhatod a `FLUSH LOG` előtt, de ennek hiánya nem hiba.

*Pontszám-pontosítás: a fenti részpontszámok összege 18/30, azaz 60%. Ez továbbra is közepes (3).*

## **2. Ütemezések száma**

Részben helyes

| Részfeladat                    | Válaszod      | Helyes válasz |
| ------------------------------ | ------------- | ------------- |
| a) Összes ütemezés             | Helyes képlet | 35            |
| b) Soros ütemezések            | 2             | 2             |
| c) Konfliktus-ekvivalensek     | 2             | 4             |
| d) Konfliktus-sorbarendezhetők | ?             | 10            |

Az a) részben figyelj a nevező zárójelezésére!

\\[ \frac{(3+4)!}{3!\cdot4!}=35 \\]

### **Tanuljuk újra a c) és d) feladattípust!**

Adott:

### **T1**

R1(A)

W1(A)

R1(B)

### **T2**

R2(A)

W2(A)

R2(B)

W2(B)

**c) A T1,T2 sorrenddel konfliktus-ekvivalens ütemezések**

A lényeg, hogy T1 minden konfliktusos műveletének meg kell előznie T2 megfelelő műveletét.

Keressük meg az összes konfliktust:

| T1 művelete | T2 művelete | Elvárt sorrend |
| ----------- | ----------- | -------------- |
| R1(A)       | W2(A)       | R1(A) → W2(A)  |
| W1(A)       | R2(A)       | W1(A) → R2(A)  |
| W1(A)       | W2(A)       | W1(A) → W2(A)  |
| R1(B)       | W2(B)       | R1(B) → W2(B)  |

Ebből következik:

- Az első két művelet mindenképpen `R1(A); W1(A)`.
- T2 műveletei ezek után következhetnek, a saját sorrendjükben.
- Az `R1(B)` bárhová kerülhet, amíg megelőzi a `W2(B)` műveletet.

### **Mind a négy lehetséges ütemezés**

1\. lehetőség

R1(A)

W1(A)

**R1(B)**

R2(A)

W2(A)

R2(B)

W2(B)

2\. lehetőség

R1(A)

W1(A)

R2(A)

**R1(B)**

W2(A)

R2(B)

W2(B)

3\. lehetőség

R1(A)

W1(A)

R2(A)

W2(A)

**R1(B)**

R2(B)

W2(B)

4\. lehetőség

R1(A)

W1(A)

R2(A)

W2(A)

R2(B)

**R1(B)**

W2(B)

A kiemelt R1(B) művelet helye változik.

Tehát **4 lehetőség** van.

**d) Az összes konfliktus-sorbarendezhető ütemezés**

Most meg kell vizsgálnunk a fordított, T2,T1 sorrendet is.

A konfliktusok ugyanazok, csak az irányuk fordított.

Ebben az esetben a `W2(A)` megelőzi az `R1(A)` műveletet, a `W2(B)` pedig az `R1(B)` műveletet.

Ezért az első két és az utolsó művelet rögzített. A középső négy művelet szabadon összefésülhető a tranzakciók belső sorrendjének megtartásával.

### **T2,T1-gyel konfliktus-ekvivalens ütemezések**

Rögzített kezdet

R2(A)

W2(A)

Szabadon összefésülhető középső rész

R2(B)

W2(B)

R1(A)

W1(A)

Rögzített befejezés

R1(B)

6\. lehetőség / 6

\\[ \frac{4!}{2!\cdot2!}=6 \\]

Így a végső eredmény:

\\[ \boxed{4+6=10} \\]

**ZH-n alkalmazandó módszer:**

1. Írd fel az összes konfliktusos műveletpárt.
2. Határozd meg a kötelező sorrendeket.
3. Keresd meg a rögzített kezdő és befejező műveleteket.
4. Számold meg a fennmaradó műveletek lehetséges összefésüléseit.
5. A sorbarendezhető ütemezések számához vizsgáld meg a fordított tranzakciós sorrendet is. Ha nincs köztük konfliktus, ne számold kétszer ugyanazokat az ütemezéseket.

## **3. Megelőzési gráf**

Teljesen helyes

Az összes élt és az összes soros sorrendet megtaláltad.

| Adatbáziselem | Konfliktus   | Él    |
| ------------- | ------------ | ----- |
| A             | R2(A), W1(A) | 2 → 1 |
| B             | W3(B), R2(B) | 3 → 2 |
| C             | W4(C), R1(C) | 4 → 1 |

T3

T2

T4

T1

T3

T4

T2

T1

T4

T3

T2

T1

T1 mindenképpen utolsó, T3 pedig mindenképpen megelőzi T2-t. T4 helye egyébként szabadon változhat.

Ezt a feladattípust már biztosan érted.

## **4. Hiányzó művelet**

Teljesen helyes

Az `R3(C)` valóban az egyetlen helyes megoldás.

```
R1(A); W2(B); R3(C); W3(A); W1(C);
```

Az eredeti ütemezésben az `R1(A)` és `W3(A)` miatt már létezik az 1 → 3 él.

A beszúrt `R3(C)` és a `W1(C)` létrehozza a 3 → 1 élt.

Kör: T1 → T3 → T1

A ZH-n az indoklást is írd oda, mert önmagában a művelet megadása nem feltétlenül ér teljes pontot.

## **5. Zárkezelés**

Hibás – két fogalmat felcseréltél

| Kérdés       | Válaszod | Helyes válasz |
| ------------ | -------- | ------------- |
| Konzisztens? | Nem      | Igen          |
| Kétfázisú?   | Igen     | Nem           |

A tranzakció:

```
l1(A); W1(A); u1(A);
l1(B); R1(B); u1(B);
```

### **A konzisztencia**

Zárkezelésnél azt vizsgáljuk, hogy minden olvasás és írás a megfelelő zár birtokában történik-e, illetve a zárkezelés szabályos-e.

A tranzakció **konzisztens**, mert A írásakor és B olvasásakor is rendelkezik a megfelelő zárral, és mindkét zárat szabályosan feloldja.

### **A kétfázisúság**

Itt teljesen más dolgot vizsgálunk: a lock és unlock műveletek sorrendjét az egész tranzakción belül.

Az olvasásokat és írásokat akár ki is törölheted a vizsgálathoz.

```
l1(A); u1(A); l1(B); u1(B);
```

Nem kétfázisú, mert `u1(A)` után ismét van egy lock, az `l1(B)`.

A kétfázisúság nem azt jelenti, hogy külön-külön zároljuk A-t és B-t. A két fázis az egész tranzakcióra vonatkozik:

- Növekedési fázis: zárakat szerzünk.
- Zsugorodási fázis: zárakat oldunk fel.

### **Négy példa, amely lefedi az összes esetet**

| Tranzakció                         | Konzisztens? | Kétfázisú? |
| ---------------------------------- | ------------ | ---------- |
| L(A), R(A), L(B), W(B), U(A), U(B) | Igen         | Igen       |
| L(A), R(A), U(A), L(B), W(B), U(B) | Igen         | Nem        |
| R(A), L(A), U(A)                   | Nem          | Igen       |
| R(A), L(A), U(A), L(B), U(B)       | Nem          | Nem        |

**Megjegyzendő:**

- Konzisztencia → az R és W műveleteket vizsgáljuk a zárakkal együtt.
- Kétfázisúság → az L és U műveletek sorrendjét vizsgáljuk.
- Jogszerűség → különböző tranzakciók zárainak ütközését vizsgáljuk.

Ez három különböző tulajdonság!

## **6. Ellenőrzőpont-képzés**

Megtanulandó

Ez tipikusan olyan elméleti feladat, amelynél kevés tanulással sok pontot lehet szerezni, mert a három algoritmus szinte teljesen megegyezik.

### **Miért használunk ellenőrzőpontot?**

Ha az adatbázis összeomlik, nem szeretnénk az akár több hónapnyi naplóbejegyzést végignézni. Ellenőrzőpontok segítségével csökkentjük a helyreállításhoz feldolgozandó naplórész méretét.

### **A közös szerkezet**

START CKPT(T1, T2, ..., Tk)

Felsoroljuk a jelenleg aktív tranzakciókat.

FLUSH LOG

Naplózástípustól függő művelet

Csak ezt a lépést kell külön megtanulni!

END CKPT

FLUSH LOG

### **Mi a különbség a három típus között?**

**UNDO – VÁRUNK**

Megvárjuk az ellenőrzőpont kezdetekor aktív tranzakciók befejeződését. Közben indulhatnak új tranzakciók.

**REDO – BEFEJEZETTEKET ÍRUNK KI**

Lemezre írjuk az ellenőrzőpont kezdete előtt commitolt tranzakciók még ki nem írt módosításait.

**UNDO/REDO – MINDEN PISZKOS PUFFERT KIÍRUNK**

Az összes módosított, de még lemezre nem írt puffert kiírjuk, a naplózás lemezre írási szabályait betartva.

### **Konkrét példa**

T1 már befejeződött, T2 és T3 aktív a checkpoint kezdetén, T4 később indul.

| Naplózás  | Mit kell csinálnunk?                                     |
| --------- | -------------------------------------------------------- |
| UNDO      | Megvárjuk T2 és T3 befejezését. T4-et nem kell megvárni. |
| REDO      | Kiírjuk T1 még ki nem írt módosításait.                  |
| UNDO/REDO | Kiírjuk az összes piszkos puffert.                       |

### **Ezt a három választ tanuld meg ZH-ra!**

**UNDO:**

```
<START CKPT(T1,...,Tk)>
FLUSH LOG
Megvárjuk a felsorolt tranzakciók végét.
Közben új tranzakciók indulhatnak.
<END CKPT>
FLUSH LOG
```

**REDO:**

```
<START CKPT(T1,...,Tk)>
FLUSH LOG
Kiírjuk a checkpoint előtt befejeződött
tranzakciók még ki nem írt módosításait.
<END CKPT>
FLUSH LOG
```

**UNDO/REDO:**

```
<START CKPT(T1,...,Tk)>
FLUSH LOG
Kiírjuk az összes piszkos puffert.
<END CKPT>
FLUSH LOG
```

Ez az órai megoldásokban szereplő algoritmusoknak megfelelő válasz.

A memorizáláshoz elég három kulcsszó: **VÁR – BEFEJEZETTEK – PISZKOS PUFFEREK.**

# **Második mini ZH – célzott gyakorlás**

Most csak azokból a témákból kapsz feladatokat, amelyek az első mini ZH-ban nem mentek hibátlanul.

### **Mini ZH II.**

10–15 perc

**1. Ütemezések száma**

T1: R1(A); W1(A); R1(B);\
T2: R2(A); W2(A); W2(B);

a) Hány összes ütemezés van?\
b) Hány soros ütemezés van?\
c) Hány konfliktus-ekvivalens T1,T2-vel?\
d) Hány konfliktus-sorbarendezhető?

**2. Ütemezések száma – nehezebb**

T1: R1(A); W1(A); R1(B); W1(B);\
T2: R2(B); W2(B); R2(A); W2(A);

a) Hány összes ütemezés van?\
b) Hány konfliktus-ekvivalens T1,T2-vel?\
c) Hány konfliktus-sorbarendezhető?

**3. Zárkezelés**

a) L(A); R(A); L(B); U(A); W(B); U(B);\
b) L(A); U(A); R(A); L(B); U(B);\
c) R(A); L(A); L(B); W(B); U(A); U(B);\
d) L(A); W(A); U(A); L(B); W(B); U(B);

Mindegyiknél add meg, hogy konzisztens-e és kétfázisú-e!

**4. Zárkezelési elmélet**

Igaz vagy hamis?\
a) Kétfázisú tranzakcióknál nem alakulhat ki holtpont.\
b) Konzisztens tranzakciók jogszerű ütemezése mindig konfliktus-sorbarendezhető.\
c) Konzisztens, kétfázisú tranzakciók jogszerű ütemezése mindig konfliktus-sorbarendezhető.

**5. Ellenőrzőpontok**

Sorold fel emlékezetből az UNDO, REDO és UNDO/REDO működés közbeni ellenőrzőpont-képzésének lépéseit!

**6. Ellenőrzőpontok alkalmazása**

A checkpoint kezdetén T1 és T2 már commitolt, T3 és T4 még aktív. T5 a checkpoint kezdete után indul. T4 később fejeződik be, mint T3.\
a) UNDO esetén mikor írható be az END CKPT?\
b) REDO esetén mely tranzakciók még ki nem írt módosításait kell kiírni?\
c) UNDO/REDO esetén mit kell kiírni?

Megoldások beadása

## **Jelenlegi felkészültséged**

| Témakör                                     | Tudásszint          |
| ------------------------------------------- | ------------------- |
| UNDO helyreállítás                          | Biztos              |
| REDO helyreállítás                          | Biztos              |
| Összes és soros ütemezés száma              | Biztos              |
| Konfliktus-ekvivalens ütemezések száma      | Gyakorlandó         |
| Konfliktus-sorbarendezhető ütemezések száma | Gyakorlandó         |
| Megelőzési gráf                             | Biztos              |
| Hiányzó művelet                             | Biztos              |
| Zárkezelés, kétfázisúság                    | Gyakorlandó         |
| Ellenőrzőpontok                             | Megtanulandó        |
| Várakozási gráf, holtpont                   | Még nem ellenőrzött |
| Memória- és lemezműveletek                  | Még nem ellenőrzött |
| UNDO/REDO kombinált helyreállítás           | Még nem ellenőrzött |

A minta ZH négy papíros feladattípusa közül három már jól megy. Elsősorban az ütemezések megszámlálását gyakorold, mert ez jelenti jelenleg a legnagyobb pontvesztési kockázatot.