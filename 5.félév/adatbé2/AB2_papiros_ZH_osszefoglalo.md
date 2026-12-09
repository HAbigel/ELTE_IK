# Adatbázisok II. – Papíros ZH előtti összefoglaló

A minta ZH első négy feladata 34 pont. Az első négy fejezetet tanuld meg legelőször; a többi a 9–10. gyakorlat lehetséges cserefeladatait fedi le. Ez felkészülési anyag, a papíros ZH közben nem használható.

## 0. Egyperces ismétlés

| Feladattípus | Kulcsszabály |
|---|---|
| UNDO helyreállítás | Nincs COMMIT/ABORT → régi érték, hátulról előre, ABORT |
| REDO helyreállítás | COMMIT van, END nincs → új érték, elölről hátra, END |
| UNDO/REDO | Aktívak UNDO, commitolt de nem END-esek REDO; mindkét érték adott |
| Lemezre írás | WRITE pufferbe, OUTPUT lemezre, FLUSH LOG napló lemezre |
| Összes ütemezés | `(n1+...+nk)!/(n1!·...·nk!)` |
| Soros ütemezések | `k!` |
| Konfliktus | Külön tranzakció, azonos elem, legalább egy W |
| Megelőzési gráf | Korábbi művelet → későbbi művelet tranzakciója |
| Konfliktus-sorbarendezhetőség | Akkor és csak akkor, ha a gráf körmentes |
| Ekvivalens soros sorrendek | A gráf összes topologikus sorrendje |
| Hiányzó művelet | Olyan élt adj, amely egy meglévő utat körré zár |
| Konzisztens tranzakció (záras modell) | Minden R/W a saját megfelelő lock/unlock között |
| Jogszerű ütemezés | Különböző tranzakciók inkompatibilis zárakat nem tarthatnak egyszerre |
| Kétfázisúság (2PL) | Az első unlock után nincs új lock |
| Várakozási gráf | Várakozó → blokkoló; kör = holtpont |
| Ellenőrzőpont | UNDO: aktívak végét várjuk; REDO: korábban commitoltakat írjuk ki; vegyes: piszkos pufferek |

## 1. Naplózás és helyreállítás – minta 1. (5 perc)

### Fogalmak

- `<START T>`: tranzakció elkezdődött.
- `<COMMIT T>`: véglegesítés.
- `<ABORT T>`: visszavonás befejeződött (a kurzus modelljében).
- `<END T>`: a REDO/UNDO-REDO modellben a szükséges módosítások lemezre kerültek, a tranzakció teljesen lezárt.
- `WRITE(A,5)` a memóriapufferbe ír, `OUTPUT(A)` a lemezre, `<ABORT T>` a memóriabeli naplóba, `FLUSH LOG` a naplót lemezre írja.

### Lemezre írás szabályai

| Típus | Bejegyzés | Lemezre kerülés sorrendje |
|---|---|---|
| UNDO | `<T,A,régi>` | változás naplója → módosított adat → COMMIT |
| REDO | `<T,A,új>` | változás naplója → COMMIT → módosított adat → END |
| UNDO/REDO | `<T,A,régi,új>` | változás naplója az adat előtt; COMMIT-ot azonnal flush; adat COMMIT előtt vagy után is lehet |

UNDO: befejezetlen tranzakció adatai már lemezen lehetnek, ezért vissza kell állítani őket. REDO: befejezetlen módosítások nem kerülhetnek lemezre, viszont a commitolt adatok még lehetnek csak memóriában.

### Helyreállítás algoritmusa

1. Csak az utolsó lemezre került naplóbejegyzésig vedd figyelembe a naplót.
2. Írd ki tranzakciónként a START, COMMIT, ABORT, END státuszokat.
3. UNDO: a se COMMIT, se ABORT állapotúak rekordjait globálisan fordított sorrendben járd be. Minden rekord: `WRITE(X,régi)`, `OUTPUT(X)`; végül `<ABORT T>` minden érintettre és `FLUSH LOG`.
4. REDO: a COMMIT-os, de END nélküli tranzakciók rekordjait globálisan előrefelé járd be. `WRITE(X,új)`, `OUTPUT(X)`; végül `<END T>` minden érintettre és `FLUSH LOG`. A kurzusban az aktívak ABORT-ja opcionális.
5. UNDO/REDO: először UNDO az aktívakra, utána REDO a commitolt, END nélküli tranzakciókra, a megfelelő régi/új mezővel; a két fázis végén a megfelelő lezáró naplórekordok és FLUSH LOG.

### Példa

```text
<START T> <T,A,10> <START U> <U,B,20> <T,A,30> <COMMIT U>
```

UNDO esetén T aktív, U commitolt:

```text
WRITE(A,30), OUTPUT(A), WRITE(A,10), OUTPUT(A), <ABORT T>, FLUSH LOG
```

REDO esetén U commitolt, END nincs:

```text
WRITE(B,20), OUTPUT(B), <END U>, FLUSH LOG
```

A két napló számainak jelentése más! UNDO-nál ha ugyanazt az A-t kétszer írták át, akkor az eredeti értéket az első módosítás előtti rekord adja, ezért kell visszafelé. REDO-nál előre, hogy a legutolsó módosítás maradjon meg. A ZH-ban ne vond össze a WRITE/OUTPUT párokat, kövesd az órai megoldásformát.

## 2. Ütemezések száma – minta 2. (5 perc)

Az ütemezésben az egyes tranzakciók saját műveleteinek sorrendje nem változhat. Soros: az egyik tranzakció összes művelete lefut, csak ezután a következő.

### Összes és soros

Ha 3 tranzakció mindegyike 3 művelet: `9!/(3!·3!·3!) = 1680`, soros `3! = 6`. Ha 4 és 3 művelet: `7!/(4!·3!)=35`, soros `2!=2`. Különböző műveletszámoknál is ugyanez a képlet. Ha csak R/W szerepel, azokat számold; ha a lokális értékadásokat is kifejezetten a műveletsor részének tekinti a kérdés, azokat is.

### Konfliktus-ekvivalensek száma

Két ütemezés akkor konfliktus-ekvivalens, ha ugyanazokból a műveletekből áll, és minden konfliktusos műveletpár relatív sorrendje azonos. Külön tranzakció, azonos elem és legalább egy W kell. A `R1(A),R2(A)` szabadon felcserélhető, `W1(A),R2(A)` nem.

Papíron jelöld a tranzakciók műveleteit betűkkel, majd írd fel a kényszersorrendeket. A nem konfliktusos, belső sorrendjüket megőrző műveletek összefésülhetők. Kis feladatnál felsorolással vagy rácsos számlálással dolgozz.

Példa (9.2.3):

```text
T1: R1(A) W1(A) R1(B) W1(B)
T2: R2(A) W2(A) R2(B) W2(B)
```

T1,T2 sorrendnél W1(A) előzi R2(A)-t, és W1(B) előzi R2(B)-t. Ezért az első két művelet biztosan T1 A-blokkja, az utolsó kettő T2 B-blokkja. A középső két-két művelet szabadon összefésülhető: `4!/(2!2!)=6`. A fordított irány is 6, összesen 12.

Ha a T2 előbb B-t, aztán A-t kezelné, akkor mindkét irányban csak a teljesen soros sorrend lehetséges (9.2.2), összesen 2.

**Dupla számolás:** két tranzakciónál, ha legalább egy konfliktus van, a két soros sorrendhez tartozó ekvivalenciaosztály nem fedi át egymást. Ha nincs konfliktus, minden ütemezés jó és mindkét soros sorrenddel ekvivalens; nem szabad kétszer számolni. Több tranzakciónál is lehet átfedés.

### Soros végérték, szemantikai ekvivalencia

T1: X+100, T2: X*2, T3: X+10, X kezdetben 100. Soros sorrendek: 123→410, 132→420, 213→310, 231→310, 312→420, 321→320. Eltérő sorrendek ugyanazt az eredményt adhatják anélkül, hogy konfliktus-ekvivalensek lennének. A konfliktus-ekvivalencia erősebb feltétel.

## 3. Megelőzési gráf – minta 3. (4 perc)

### Konfliktusok

| Pár (külön tranzakció, azonos elem) | Konfliktus? |
|---|---|
| R–R | nem |
| R–W | igen |
| W–R | igen |
| W–W | igen |

Algoritmus: csoportosíts adatelem szerint, az eredeti sorrendet megtartva. Nézd meg minden íráshoz az összes más tranzakcióbeli előtte és utána álló R/W műveletet. Korábbi → későbbi. Minden tranzakció csúcs, azonos élt egyszer rajzolj, saját tranzakcióhoz nincs él.

```text
R1(A); R2(A); W2(B); W1(A); R3(B)
A: R1 R2 W1 -> 2→1
B: W2 R3    -> 2→3
```

Gráf: T2→T1 és T2→T3. Soros konfliktus-ekvivalensek: (2,1,3), (2,3,1).

**Topologikus rendezés:** válaszd ki azokat a csúcsokat, amelyeknek nincs bejövő éle (kezdetben vagy az eddig kiválasztottak törlése után); minden lehetséges választás külön ág. Ha maradt csúcs, de egyik sem választható, kör van. Körmentes ⇔ konfliktus-sorbarendezhető. Ekvivalens sorrendekből az összeset add meg.

Példa körre: `R1(A); R2(B); W1(B); W2(A)` → B miatt 2→1, A miatt 1→2. Nincs konfliktus-ekvivalens soros ütemezés.

## 4. Hiányzó művelet – minta 4. (3 perc)

1. Rajzold meg a már ismert műveletek gráfját.
2. Keresd a meglévő utakat (nem csak közvetlen éleket!). Ha 2→3→1 van, 1→2 vagy 1→3 vagy 3→2 ciklust okoz.
3. Ha olvasást kell beszúrni, csak a már meglévő W műveleteket vizsgáld. Ha írást, akkor a meglévő R és W műveleteket is.
4. A kérdőjel előtt levő konfliktusos műveletből nyíl megy a beszúrt felé; az utána levőhöz a beszúrtból.
5. Vizsgálj minden érintett adatelemet és eltérő tranzakciót; az összes jó jelöltet add meg. Ha egy művelet több élt ad, az összeset vizsgáld. Ha eleve kör van, minden beillesztés megőrzi azt.

Órai 9.4.7: `R1(A); R2(B); ???; W1(C); W2(A)`.
Már van 1→2 az A miatt. R2(C) beszúrása 2→1-et ad. Írás esetén W2(C) és W1(B) ad 2→1-et. W2(A) vagy W1(A) nem, csak az eredeti irányt erősíti. Ezek az összes jó írásjelölt az adott két tranzakcióra és elemekre.

## 5. Zárkezelés, kétfázisúság, holtpont (5 perc)

### Három különböző tulajdonság

- Záras értelemben konzisztens tranzakció: saját minden R/W művelete előtt megszerzi az elem megfelelő zárát, utána elengedi; a lock/unlock műveletei helyesek. Ez nem ugyanaz a fogalom, mint a 7. fejezet adatinvariánsa.
- Jogszerű ütemezés: nem oszt ki egyszerre két inkompatibilis zárat. Exkluzív egyszerű modellben ugyanazt az elemet csak egy tranzakció tarthatja.
- Kétfázisú (2PL): növekedési fázisban lockok megszerzése, zsugorodási fázisban feloldás. Első unlock után tilos lock. R/W még lehet a korábban megszerzett, nem feloldott záron.

```text
l1(A); W1(A); l1(B); u1(A); R1(B); u1(B)   -> konzisztens és 2PL
l1(A); W1(A); u1(A); l1(B); R1(B); u1(B)   -> konzisztens, nem 2PL
l1(A); u1(A); W1(A)                        -> nem konzisztens, de 2PL
l1(A); l2(A); W2(A); u2(A); u1(A)          -> nem jogszerű
```

**Tétel:** konzisztens, kétfázisú tranzakciók jogszerű ütemezése konfliktus-sorbarendezhető. 2PL nélkül ez nem garantált. Ellenpélda (mindkét tranzakció záras értelemben konzisztens, jogszerű, de nem 2PL):

```text
l1(A); W1(A); u1(A);
l2(A); R2(A); u2(A);
l2(B); W2(B); u2(B);
l1(B); R1(B); u1(B);
```

A miatt 1→2, B miatt 2→1. 2PL nem zárja ki a holtpontot: T1 megkapja A-t, T2 B-t, majd T1 B-t kér és T2 A-t kér. Mindkettő még a növekvő fázisban van, de körbe várnak.

### Zárműveletek kombinatorikája – 9.3.4

Hat művelet `l(A),r(A),u(A),l(B),w(B),u(B)`; az órai feladatban a hat tetszőleges permutációjából választunk, az r és w relatív sorrendje nincs külön rögzítve.

| Kérdés | Eredmény | Indok |
|---|---:|---|
| Konzisztens | 20 | két hármas lánc: 6!/(3!3!) |
| Konzisztens, nem 2PL | 2 | teljes A majd B, illetve teljes B majd A |
| Konzisztens és 2PL | 18 | 20−2 |
| 2PL (nem feltétlen konzisztens) | 120 | lockok 2!, unlockok 2!, r,w beszúrása 5·6 |
| Egyik sem | 598 | 720−120−2 |

### Várakozási gráf

Ezt ne keverd a megelőzési gráffal! Itt az irány: várakozó → zárat birtokló blokkoló. Zár elengedésekor töröld az éleket, add oda a zárat a legrégebben várónak, szükség esetén a maradó várakozók élét az új birtokosra irányítsd. S/X: S–S kompatibilis, S–X, X–S, X–X nem. X kérés minden inkompatibilis birtokosra vár.

Órai egyszerű példa:
`l1(A); l2(B); l3(C); l1(D); l2(A); l3(D); l4(B); u1(A); l2(C)`.
7. lépés után: 2→1 (A), 3→1 (D), 4→2 (B).
8. lépés: T2 megkapja A-t, a 2→1 él megszűnik.
9. lépés: 3→1, 4→2, 2→3. Nincs kör.

Órai S/X példa:
`sl1(A); xl2(B); sl3(C); sl3(D); sl1(B); xl4(C); sl2(D); xl3(A); u2(B); xl2(C); u1(A); u3(C)`.
8. után: 1→2 (B), 4→3 (C), 3→1 (A).
10. után: 4→3, 3→1, 2→3 (C). FIFO esetén T2 T4 korábbi kérésére is várhat, ha a várakozási sor függőségeit is ábrázoljuk.
12. után: T3 megkapta A-t, C-t elengedte; T4 kapja C X-zárját, T2 tovább vár T4-re: 2→4. Az órai feladat lépéseit a megadott kérések/feloldások sorrendjeként kezeljük; az eltérő várakozási sor modellek jelölése változhat.

## 6. Ellenőrzőpontok (4 perc)

A kurzusban az ellenőrzőpont célja, hogy crash után ne kelljen a teljes naplót feldolgozni.

### Egyszerű UNDO CKPT

Új tranzakciót nem engedünk → megvárjuk az aktívak befejezését → `<CKPT>` → FLUSH LOG. Helyreállításnál elég eddig visszamenni.

### Működés közbeni UNDO

1. `<START CKPT(T1,...,Tk)>`, az aktuális aktívak listája, FLUSH LOG.
2. Megvárjuk, amíg az itt felsorolt összes tranzakció befejeződik; közben újak indulhatnak.
3. `<END CKPT>`, FLUSH LOG.

Példa: T aktív; START CKPT(T); U indul; T COMMIT; ekkor END CKPT, nem kell U-ra várni. Ha END már lemezre került, a hozzá tartozó START CKPT-ig kell visszamenni. Ha a legújabb START CKPT még pár nélküli, a benne felsorolt, hibakor még befejezetlen tranzakciók közül a legkorábbi START-jáig, illetve a checkpoint utáni aktívak módosításaiig kell visszamenni.

### Működés közbeni REDO

1. START CKPT aktív listával + FLUSH LOG.
2. A START CKPT előtt befejeződött (commitolt) tranzakciók még nem lemezre írt módosításait kiírjuk.
3. END CKPT + FLUSH LOG.

Helyreállítás: legutóbbi teljes checkpoint START listájából a legkorábbi tranzakció START-jáig keresünk vissza, illetve ha üres a lista, magáig a START CKPT-ig. Innen a releváns COMMIT-os, END nélküli tranzakciók módosításait előrefelé játsszuk újra. Befejezetlen checkpoint nem ad biztos határt.

### Működés közbeni UNDO/REDO

1. START CKPT aktív listával + FLUSH LOG.
2. Minden piszkos (módosított, lemezre még nem írt) puffer kiírása.
3. END CKPT + FLUSH LOG.

Legutóbbi teljes checkpoint alapján: UNDO visszafelé a listán szereplő legkorábbi releváns tranzakció START-jáig; REDO elég a START CKPT-től előre. Ha a legújabb START CKPT pár nélküli, hagyd figyelmen kívül, keresd az előző teljes párt. Ha nincs használható teljes checkpoint, a szükséges naplókezdetig kell menni.

**Memorizáld:** UNDO vár; REDO a korábbi commitoltakat írja ki; UNDO/REDO minden piszkos puffert kiír.

## 7. Adatkonzisztencia, memória/lemez, napló előállítása (3 perc)

### 7.1 Konzisztenciamegszorítás megőrzése

Az adott feltételnek minden kezdetben szabályos értékre igaznak kell maradnia a tranzakció végén. Egyetlen ellenpélda elég a cáfolathoz; egyetlen működő példa nem elég az igazoláshoz. A tranzakció közben átmenetileg sérülhet a feltétel.

Órai feltétel `0 <= A <= B`:
- T1: A:=A+B; B:=A+B; A:=A−8. Végül A'=a+b−8, B'=a+2b. Ellenpélda a=b=0 → A'=-8.
- T2: B:=A+B; A:=A+B; B:=B+10. Végül A'=2a+b, B'=a+b+10. Ha a>10, A'>B', pl. a=b=11.
- T3: A:=B+1; B:=A+2; A:=A+1. A'=b+2, B'=b+3; 0<=b, tehát megőrzi.

### 7.2 Memória/lemez táblázat

Kezdetben A=5 lemezen. A művelet legyen A:=A+10.

| Művelet | Lokális t | Memória A | Lemez A |
|---|---:|---:|---:|
| INPUT(A) | – | 5 | 5 |
| READ(A,t) | 5 | 5 | 5 |
| t:=t+10 | 15 | 5 | 5 |
| WRITE(A,t) | 15 | 15 | 5 |
| OUTPUT(A) | 15 | 15 | 15 |

A READ szükség esetén implicit INPUT-ot eredményezhet (ahogy az órai táblázatban). A WRITE és OUTPUT külön művelet. A lokális számítás nem ír adatbáziselemet.

### 7.3 Napló előállítása

Kezdeti A=5, B=10. T1: A:=A+B; B:=A+B; A:=A−8. A 5→15→7, B 10→25.

```text
UNDO:      <START T> <T,A,5> <T,B,10> <T,A,15> <COMMIT T>
REDO:      <START T> <T,A,15> <T,B,25> <T,A,7> <COMMIT T> <END T>
UNDO/REDO: <START T> <T,A,5,15> <T,B,10,25> <T,A,15,7> <COMMIT T> <END T>
```

UNDO-nál a közvetlenül korábbi értéket kell felírni, nem mindig az eredeti értéket!

## 8. Gyakorló kérdések (takard le a megoldásokat)

1. REDO: `<START T> <T,A,4> <START U> <U,B,9> <T,A,8> <COMMIT T>` – írd le az összes helyreállítási műveletet.
2. Ugyanez UNDO típusban: mit kell helyreállítani?
3. T1 3 művelet, T2 2 művelet, T3 1 művelet. Hány összes és soros ütemezés?
4. `R1(A); W2(A); R3(A); W1(B); R3(B)` – élek és soros sorrendek?
5. `R1(A); ???; W1(B); W2(A)` – melyik olvasás zárja körré a gráfot?
6. `l1(A); l1(B); u1(A); W1(B); u1(B)` – 2PL? záras értelemben konzisztens?
7. T1 X(A)-t, T2 S(B)-t tart, T1 X(B)-t, T2 S(A)-t kér. Élek, holtpont?
8. Aktív T,U; START CKPT(T,U); V indul; T COMMIT; U COMMIT. UNDO esetén mikor END CKPT?
9. Ha A=5, B=10, A:=B+1; B:=A+2; A:=A+1, mi a három UNDO-rekord?

### Megoldókulcs

1. WRITE(A,4), OUTPUT(A), WRITE(A,8), OUTPUT(A), <END T>, FLUSH LOG (ABORT U opcionális).
2. WRITE(B,9), OUTPUT(B), <ABORT U>, FLUSH LOG.
3. 6!/(3!2!1!)=60, illetve 3!=6.
4. 1→2 (A), 2→3 (A), 1→3 (B); egyedül 1,2,3.
5. R2(B), ekkor 2→1 és az A miatt 1→2.
6. Igen, igen (B végig zárolva a W alatt; nem kell A-t feltétlenül olvasni). Nincs új lock az unlock után.
7. 1→2 és 2→1, holtpont.
8. U COMMIT után; V-re nem kell várni.
9. `<T,A,5>`, `<T,B,10>`, `<T,A,11>`.

## Források és prioritás

`zh2_minta.pdf`; `ab2_feladat9.txt`, `ab2_feladat9_elmelet1.txt` (azonos tartalmú csatolmány), `ab2_feladat9_mo(1).txt`, `ab2_feladat10.txt`, `ab2_feladat10_mo(1).txt`, `ab2_feladat10_help.pdf`. Oktatói honlap: https://people.inf.elte.hu/nikovits/AB2/ . A naplózást az itt használt oktatói COMMIT/END konvenció szerint írtam, nem más tankönyv vagy konkrét adatbázis recovery implementációja szerint. A kiegészítő példák saját gyakorlópéldák.
