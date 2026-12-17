Papíron megoldandó feladat
==========================
# 03.

## Kiterjeszthető hasító index (segítség: UW_dinamikus_tordeles.docx)
-----
A kosártömb mérete mindig pontosan 2**i.
Tegyük fel, hogy egy blokkba 2 rekord fér el, j értéke (a blokkok jobb oldalán) azt jelzi, 
hogy hány bit használatos a blokkhoz tartozás eldöntésére.

i=1
  ----       
0 | -|-->  [0001](1) 
  |  |             
1 | -|-->  [1001,1100](1) 
  ----                  
kosártömb  adatblokkok

Szúrjuk be az alábbi hasító értékkel rendelkező sorokat egymás után, és minden 
újabb blokk létrehozása után rajzoljuk újra a kosártömböt és a blokkokat. 

0011, 0110, 1011, 0111, 1110, 1111, 0100


Egy kis segítség:
A K kulcsú rekordot h(K) első i bitje alapján helyezzük el úgy, hogy követjük 
a kosártömb ezen bejegyzéséhez tartozó mutatót.
Ha nincs hely a megtalált blokkban akkor a következőt tesszük:
1. Ha j < i akkor újabb blokkot hozunk létre és a j+1-edik bit alapján kettéosztjuk a 
   rekordokat a két blokk között (mindkét blokkra j+1 lesz az új érték), majd 
   a kosártömb szükséges mutatóit az új blokkra irányítjuk.
2. Ha j = i akkor először i-t növeljük 1-gyel, megduplázzuk a kosártömböt, új mutatókat
   teszünk bele, majd alkalmazzuk 1.-et.


## Lineáris hasító index 

Tegyük fel, hogy egy blokkba 2 rekord fér el és a kosarak az alábbi rekordokat tartalmazzák:

0 --> [0000,1110]
1 --> [0101]

Az előre megadott küszöbszám (rekordok száma/kosarak száma) legyen 2,4.
Jelenleg i=1, n=2 (n: a kosarak száma), m=1 (m: a legnagyobb használt kosárindex)

Szúrjuk be az alábbi hasító értékkel rendelkező sorokat egymás után, és minden 
újabb kosár megnyitás után rajzoljuk újra a kosarakat. 

0001, 0110, 1011, 0111, 1100, 1111, 1000

A kosarakat 0-tól indexeljük, és a kosár sorszámát binárisan ábrázoljuk, vagyis
majd a 2. kosár -> 10, 3. kosár -> 11, 9. kosár -> 1001 stb.
Az előre megadott küszöbszám (rekordok száma/kosarak száma) legyen 2,4.
Jelenleg m = 1 (a legnagyobb használt kosárindex)

Szúrjuk be az alábbi hasító értékkel rendelkező sorokat egymás után, és minden 
újabb kosár megnyitás után rajzoljuk újra a kosarakat. 

0001, 0110, 1011, 0111, 1100, 1111, 1000


Egy kis segítség:
Ha n kosarunk van, akkor a K kulcsú rekordot h(K) utolsó i bitje alapján tesszük a 
megfelelő kosárba (i=log2n, illetve annak felső egész része). 
Ha nincs benne hely, akkor újabb blokkot láncolunk ehhez a kosárhoz.
Ha nincs ilyen kosár, akkor az első bitben különböző kosárba tesszük. (1xxxx helyett 0xxxx-be)
Ha az előre megadott küszöböt átléptük, akkor új kosarat nyitunk és esetlegesen 
 átpakoljuk a szükséges rekordokat az új kosárba.
Szükség esetén növeljük i-t. A kosarak sorszáma: 0,1,2,3,4 ... (binárisan ábrázolva).

---
---

Papíron megoldandó feladat
==========================
# 04.

## B+ fa index

Az alábbi feladatban a tankönyben leírt algoritmussal építsünk fel egy B+ fát!

Tegyük fel, hogy egy B+ fa blokkjaiba 3 kulcs fér el plusz 4 mutató. A kulcsok 
különbözőek. Szúrjuk be a B+ fába az alábbi kulcsértékeket a megadott sorrendben:
39,15,50,70,79,83,72,43,75,45,60,80
Adjuk meg a B+ fa minden olyan állapotát, amikor egy csomópont kettéosztására volt szükség.
Például, az első kettéosztás utáni állapot:
                          50
                    15|39    50|70

Egy kis segítség:
-----

Levél csúcs kettéosztásakor minden kulcsot megőrzünk a régi és az új (szomszédos) csúcsban.
1 új kulcs-mutató párt küldünk felfelé a szülő csúcsba, amit ott kell elhelyezni.

Belső csúcs kettéosztásakor (N,M csúcsra) a mutatók első fele az N-be kerül, a második az M-be.
A kulcsok első fele az N-be kerül a második fele az M-be, de középen kimarad egy kulcs,
ami az M-en keresztül (első gyermekén keresztül) elérhető legkisebb kulcsot tartalmazza. 
Ez nem kerül sem N-be, sem M-be, hanem ez megy fölfelé N és M közös szülőjébe az M-re mutató
mutatóval együtt.


## Bitmap index (Feladat1)

| DKOD | DNEV   |FIZETES| FOGLALKOZAS | BELEPES | OAZON |
| -----| ------ | ----- | ----------- | ------- | ----- |
| 1    | SMITH  |   800 | CLERK       | 1980    | 20 |   
| 2    | ALLEN  |  1600 | SALESMAN    | 1981    | 30 |	   
| 3    | WARD   |  1250 | SALESMAN    | 1981    | 30 |	   
| 4    | JONES  |  2975 | MANAGER     | 1981    | 20 |	   
| 5    | MARTIN |  1250 | SALESMAN    | 1981    | 30 |	   
| 6    | BLAKE  |  2850 | MANAGER     | 1981    | 30 |	   
| 7    | CLARK  |  2450 | MANAGER     | 1981    | 10 |	   
| 8    | SCOTT  |  3000 | ANALYST     | 1982    | 20 |	   
| 9    | KING   |  5000 | PRESIDENT   | 1981    | 10 |	   
| 10   | TURNER |  1500 | SALESMAN    | 1981    | 30 |	   
| 11   | ADAMS  |  1100 | CLERK       | 1983    | 20 |	   
| 12   | JAMES  |   950 | CLERK       | 1981    | 30 |	   
| 13   | FORD   |  3000 | ANALYST     | 1981    | 20 |	   
| 14   | MILLER |  1300 | CLERK       | 1982    | 10 |	 


## a) Készítsen bitmap indexet a fenti DOLGOZO tábla OAZON oszlopára és adja meg a bitvektorokat.
-- minden sorra 0 ha nem az, 1 ha az. 14 sor van ezért 14 hosszúak lesznek a bitmap indexek
OAZON = 10
00000010100001

OAZON = 20
10010001001010

OAZON = 30
01101100010100


## b) Tegyük fel, hogy a FOGLALKOZAS, a BELEPES és az OAZON oszlopokra létezik bitmap index (3 index).Készítsük el az alábbi lekérdezésekhez szükséges bitvektorokat, majd végezzük el rajtuk a szükséges műveleteket, és adjuk meg azt az előállt bitvektort, ami alapján a végeredmény sorok megkaphatók.

Lekérdezés1 
- Adjuk meg azoknak a dolgozóknak a nevét, akik 1981-ben léptek be és a foglalkozásuk hivatalnok (CLERK),
  vagy a 20-as osztályon dolgoznak és a foglalkozásuk MANAGER.

1981
01111110110110

CLERK
10000000001101

20
10010001001010

MANAGER
00010110000000

(1981 AND CLERK) OR (20 AND MANAGER)
00000000000100 OR 00010000000000

RESULT
00010000000100

Lekérdezés2
- Adjuk meg azoknak a dolgozóknak a nevét, akik nem 1981-ben léptek be és a 10-es vagy a 30-as 
  osztályon dolgoznak.


## Bitmap index (Feladat2)
Tömörítsük a következő bitvektort a szakaszhossz kódolással. (lásd UW_szakaszhossz_kodolas.docx)
010000000000000000000000000000010000000000000000000000000000000001000000000000001

- Megszámoljuk a nullákat az egyesek között. A szakaszhosszak:
  1, 29, 33, 14
| szam | bin    | j hossz | j-1 | előtag | szakasz      |
| ---- | ------ | ------- | --- | ------ | ------------ |
|  1   | 1      |     1   |  0  | 0      | 0 1          |
| 29   | 11101  |     5   |  4  | 11110  | 11110 11101  |
| 33   | 100001 |     6   |  5  | 111110 | 111110 100001|
| 14   | 1110   |     4   |  3  | 1110   | 1110 1110    |


Fejtsük vissza a következő, szakaszhossz kódolással tömörített bitvektort:
11110 10101 0 0 10 11

11110  -> 4 db 1 -> j hossz = 5 ----- a bin rep
-> 10101 = 21 ez az első szakaszban a 0k dbje
0  -> 0 db 1 -> j hossz = 1  - a bin rep
-> 0 = 0 ez a második szakaszban a 0k dbje
10  -> 1 db 1 -> j hossz = 2 -- a bin rep
-> 11 = 3 ez a harmadik szakaszban a 0k dbje

000000000000000000000 1 1 000 1


## Bitmap index (Feladat3)
Tegyük fel, hogy a DOLGOZO tábla FIZETÉS és OAZON (osztály azonosító) oszlopára a következő 
bitmap indexek vannak létrehozva.

Fizetés Bitvektor
------- 
1000    0010010000
2000    0100100001
3000    1000001100
4000    0001000010

Oazon  Bitvector
------ 
10     1000100001
20     0110001000
30     0001010110

a) Hány dolgozó dolgozik a 10-es osztályon?
b) Hány dolgozónak magasabb a fizetése 2500-nál a 30-as osztályon?
c) Mennyi az átlagfizetés a 10-es osztályon?


## Bitmap index (Feladat4)
Tegyük fel, hogy adottak az R relációra vonatkozóan az alábbi paraméterek:
T(R) = 1000, V(R,A) = 20.   [T(R): R tábla sorainak száma, V(R,A): R.A-ban előforduló különböző értékek száma]
a) Hány bitvektor van az 'A' oszlopra létrehozott bitmap indexben? --> ahány különböző érték van az oszlopban
b) Hány darab '1'-es van az egész bitmap indexben? --> ahány sor van a táblában
c) Átlagosan hány 0-ás bit van az egyes bitvektorokban? --> tudjuk már az 1-esek számát
      
---
---
Papíron megoldandó feladat ?
==========================
# 06.
Az alábbi feladatokban kiszámoljuk, illetve sok helyen csak megbecsüljük egy tábla sorainak
vagy adatblokkjainak a számát, egy index méretét, vagy egy lekérdezés végrehajtása során 
előálló köztes részeredmény méretét (sorainak vagy blokkjainak számát).
Vannak olyan feladatok is, ahol azt számoljuk ki (becsüljük meg), hogy milyen költséggel
lehet egy lekérdezést, vagy annak egy lépését végrehajtani.
Mindezeknek az a jelentősége, hogy megértjük, milyen nagy különbséget jelenhet futásidőben, 
ha egy lekérdezéshez például van megfelelő index létrehozva, vagy ha egy bonyolult lekérdezés
egyik lépését egy jobb algoritmussal, és így kisebb költséggel lehet végrehajtani.
A költségek tekintetében többnyire a szükséges adatblokk olvasások/írások száma a legjelentősebb.

--> A feladatokban szereplő jelöléseket lásd az előadáson, illetve optimization.pptx 10. oldal
--------

## 1. Feladat                                        <--- Egyszintű ritka és sűrű index méretének becslése
Van egy R táblánk, egy I1 sűrű és egy I2 ritka (egy szintű) indexünk az alábbi paraméterekkel:
T(R) = 10000, bf(R) = 20, bf(I1) = 100, bf(I2) = 100
Számoljuk ki a következőket:
B(R)  = ?   
B(I1) = ?   
B(I2) = ?   


## 2. feladat
Számoljuk ki az előző feladatbeli értékeket, ha a blokkok csak 80%-ban lehetnek tele.


## 3. Feladat                                         <--- B+ fa index méretének becslése
T(R) = 1000000, bf(R) = 20, egy "A" kulcs oszlopra készítünk B+ fa indexet, amelyre bf(I) = 50. 
Számoljuk ki a következőket:
B(I) = ?    (segítség: számítsuk ki szintenként a blokkok számát, a levél szinttel kezdve)

Mennyi a műveletigénye blokkolvasásokban egy A = c típusú keresésnek (legrosszabb esetben) ha
a) a tábla sorai rendezetlenül vannak tárolva és nem használunk indexet  
b) a tábla sorai rendezetten vannak tárolva és nem használunk indexet    
c) a fenti B+ fa indexet használjuk.                                     

## 4. Feladat (optimization.pptx, 11. old.)           <--- Kiválasztás + vetítés eredmény méretének becslése
Tekintsük a következő paraméterekkel rendelkező R relációt:
T(R)=1000000, blokkméret = 4096 byte, L(R)=128 byte, V(R,A)=500, és legyen W a következő
lekérdezés eredménye:
W <-- SELECT c1,c2,c3 FROM R WHERE A=x;
Számoljuk ki B(R)-t és B(W)-t ha L(W)=64 byte.


## 5. Feladat  (optimization.pptx, 16-21. old.)        <--- Rendezés költségének becslése
Tegyük fel, hogy a memória mérete 101 blokk (M=101), és van egy R relációnk, amelyre B(R)=1000000.
Mennyi a költsége (I/O műveletekben kifejezve) a fenti reláció külső összefuttatásos rendezésének?


## 6. Feladat  (output_estimate.pptx 17. old.)         <--- Összetett kiválasztás eredmény méretének becslése
T(R) = 1000000, V(R,A) = 500, V(R,B) = 1000
Számoljuk ki T(W)-t az egyenletességi feltételezéssel élve, ha W a következő lekérdezés eredménye:
a) W <-- SELECT * FROM R WHERE A=x;           
b) W <-- SELECT * FROM R WHERE A=x AND B=y;   
c) W <-- SELECT * FROM R WHERE A=x OR B=y;    


## 7. Feladat  (output_estimate.pptx 13-16. old.)        <--- Join eredmény méretének becslése
T(R) = 10000, T(S) = 4000, a két tábla közös oszlopa: A, ahol ugyanazok az értékek fordulnak elő, vagyis:
V(R,A) = 500, V(S,A) = 500.
Számoljuk ki T(W)-t ha W a következő lekérdezés eredménye:
a) W <-- SELECT * FROM R CROSS JOIN S;    
b) W <-- SELECT * FROM R NATURAL JOIN S;  


## 8. Feladat  (optimization.pptx a) 28-29., b) 32., c) 21. és 31. old.)     <--- Join művelet költségének becslése
Tegyük fel, hogy a memóriánk 101 blokknyi (M=101), és van egy 1000000 soros R táblánk
T(R) = 1000000, amelynek 10 sora fér el egy blokkban bf(R) = 10, valamint egy 60000 soros S táblánk, 
T(S) = 60000, amelynek 12 sora fér el egy blokkban bf(S) = 12. 
Mennyi a blokkolvasási és írási költsége (I/O költsége) egy egyenlőséges összekapcsolás műveletnek 
(WHERE R.A = S.A) az alábbi algoritmusok esetén:
a) beágyazott ciklusú algoritmus (block-nested loop)  
b) HASH alapú algoritmus (hash-join)                  
c) RENDEZÉS alapú algoritmus (sort-merge join)        


## 9. Feladat  (optimization.pptx 30. old.)              <--- Index-join művelet költségének becslése
Mennyi az I/O költsége az előző feladatbeli két tábla index alapú összekapcsolásának (index-join), 
ha R-re van indexünk (amit végig a memóriában tartunk), R nem nyaláboltan van tárolva és
a) V(R,A) = 1000000    
b) V,R,A) = 10000      
