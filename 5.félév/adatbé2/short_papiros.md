## **1. lecke – UNDO és REDO naplózás**
### REDO:
- T: nincs COMMIT, ezért kihagyjuk. 
- V: COMMIT és END van, ezért kihagyjuk. 
- U: COMMIT van, END nincs, tehát előrefelé újrajátsszuk **az összes** U-módosítást.
```
WRITE(D,51)
OUTPUT(D)
...
<END U>    
FLUSH LOG
```
### UNDO:
- T már ABORT, ezért kihagyjuk. 
- V COMMIT, ezért kihagyjuk. 
- U aktív volt a hibakor. Hátulról előre haladunk, kizárólag U rekordjain.

```
WRITE(A,17)
OUTPUT(A)
... (visszafele hátulról haladva)
<ABORT U>
FLUSH LOG
```

## Konfliktus
Két művelet akkor konfliktusos, ha egyszerre teljesül három feltétel:
1. Különböző tranzakcióhoz tartoznak.
2. Ugyanazon az adatbáziselemen dolgoznak.
3. Legalább az egyik írási művelet.

## 2. Ütemezések száma (8 pont)
### a) Összes ütemezés
(n1+n2+..+nk)! / n1! * n2! \*..\* nk!
### b) Soros ütemezések
k!
### c) T1,T2-vel konfliktus-ekvivalens ütemezések száma
1. Írd fel az összes konfliktusos műveletpárt.
2. Határozd meg a kötelező sorrendeket.
3. Keresd meg a rögzített kezdő és befejező műveleteket.
4. Számold meg a fennmaradó műveletek lehetséges összefésüléseit.
5. A sorbarendezhető ütemezések számához vizsgáld meg a fordított tranzakciós sorrendet is. Ha nincs köztük konfliktus, ne számold kétszer ugyanazokat az ütemezéseket.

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

Felír lehetőségek (itt 4 db)

### d) Konfliktus-sorbarendezhető ütemezések
Megszámoljuk a T1,T2 sorrenddel konfliktus-ekvivalens ütemezéseket, majd a T2,T1 sorrenddel konfliktus-ekvivalenseket.
pl 3 + 1 = 4

## 3. Megelőzési gráf (8 pont)
1. Minden tranzakcióhoz rajzolj egy csúcsot.
2. Csoportosítsd a műveleteket adatbáziselemenként, az eredeti sorrendet megtartva.
3. Keresd meg a konfliktusos műveletpárokat.
4. Rajzolj nyilat a korábbi művelet tranzakciójától a későbbi felé.
5. Ellenőrizd, van-e irányított kör.

A soros sorrendek meghatározásánál mindig olyan csúcsot válassz következőnek, amelynek már nincs bejövő éle.

**Tétel:** egy ütemezés akkor és csak akkor konfliktus-sorbarendezhető, ha a megelőzési gráfja körmentes.

# **Lehetséges cserefeladatok**

## **5. lecke – Zárkezelés és kétfázisúság**
| Fogalom                                   | Jelentése                                                          |
| ----------------------------------------- | ------------------------------------------------------------------ |
| Konzisztens tranzakció (záras értelemben) | A tranzakció rendelkezik a szükséges zárral, amikor olvas vagy ír. |
| Jogszerű ütemezés                         | Nem adunk ki egyszerre egymással inkompatibilis zárakat.           |
| Kétfázisú tranzakció                      | Az első unlock után már nem lehet új lock művelet.                 |


| Állítás                                                                              | Igaz? |
| ------------------------------------------------------------------------------------ | ----- |
| Konzisztens, kétfázisú tranzakciók jogszerű ütemezése konfliktus-sorbarendezhető.    | Igaz  |
| Minden jogszerű ütemezés konfliktus-sorbarendezhető, ha a tranzakciók konzisztensek. | Hamis |
| Kétfázisú tranzakcióknál nem alakulhat ki holtpont.                                  | Hamis |

## **5. Zárkezelés**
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

Kétfázisú ha monotonak:
- Növekedési fázis: zárakat szerzünk.
- Zsugorodási fázis: zárakat oldunk fel.

## **6. lecke – Ellenőrzőpontok és UNDO/REDO**

## **7. lecke – Konzisztencia és naplóbejegyzések előállítása**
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
<T,A,7>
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

## **8. lecke - Memória- és lemezértékek lépésenkénti meghatározására**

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
