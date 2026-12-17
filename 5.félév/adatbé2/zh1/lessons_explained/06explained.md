# Adatbázisok – ZH-felkészítő: az összes feladat megoldása

A számításoknál a blokkműveletek (I/O) számát becsüljük. Fontos különbséget tenni a tárolási méret, az eredmény sorainak száma és a lekérdezés végrehajtási költsége között.

## 1. feladat – Egyszintű sűrű és ritka index mérete

Adatok:

- $T(R)=10\,000$ sor
- $bf(R)=20$ sor/blokk
- $bf(I_1)=bf(I_2)=100$ indexbejegyzés/blokk
- $I_1$: sűrű index, $I_2$: ritka index

A tábla blokkjainak száma:

$$
B(R)=\left\lceil\frac{T(R)}{bf(R)}\right\rceil
=\frac{10\,000}{20}=\boxed{500}
$$

### Sűrű index: $I_1$

A sűrű index minden táblasorhoz egy indexbejegyzést tartalmaz.

$$
B(I_1)=\left\lceil\frac{T(R)}{bf(I_1)}\right\rceil
=\frac{10\,000}{100}=\boxed{100}
$$

### Ritka index: $I_2$

A ritka indexben általában minden adatblokkhoz egy bejegyzés tartozik.

$$
B(I_2)=\left\lceil\frac{B(R)}{bf(I_2)}\right\rceil
=\left\lceil\frac{500}{100}\right\rceil
=\boxed{5}
$$

Eredmények:

| Mennyiség | Érték |
| --- | --- |
| $B(R)$ | 500 blokk |
| $B(I_1)$ | 100 blokk |
| $B(I_2)$ | 5 blokk |

Lényeg: a ritka index kisebb, mert nem minden rekordhoz tárol külön bejegyzést, csak az adatblokkokhoz.

## 2. feladat – A blokkok legfeljebb 80%-os kihasználtsága

Ha a blokkok átlagosan csak 80%-ig tölthetők meg, a tényleges kapacitás:

$$
bf_{\text{eff}}=0.8\cdot bf
$$

A táblánál:

$$
bf_{\text{eff}}(R)=0.8\cdot20=16
$$

Ezért:

$$
B(R)=\left\lceil\frac{10\,000}{16}\right\rceil
=\boxed{625}
$$

A sűrű indexnél:

$$
bf_{\text{eff}}(I_1)=80
$$

$$
B(I_1)=\left\lceil\frac{10\,000}{80}\right\rceil
=\boxed{125}
$$

A ritka indexnél:

$$
B(I_2)=\left\lceil\frac{625}{80}\right\rceil
=\boxed{8}
$$

| Mennyiség | 100%-os kihasználtság | 80%-os kihasználtság |
| --- | --- | --- |
| $B(R)$ | 500 | 625 |
| $B(I_1)$ | 100 | 125 |
| $B(I_2)$ | 5 | 8 |

Az indexek és a tábla méretét külön-külön kell kerekíteni, mert a blokkok száma egész.

## 3. feladat – B+ fa index mérete és keresési költsége

Adatok:

- $T(R)=1\,000\,000$
- $bf(R)=20$
- $bf(I)=50$

### a) A B+ fa blokkjainak száma

A B+ fa levelei a sűrű indexhez hasonlóan a rekordok kulcsait és a rekordokra mutató hivatkozásokat tartalmazzák.

Levélblokkok:

$$
L=\left\lceil\frac{1\,000\,000}{50}\right\rceil
=20\,000
$$

A következő szint blokkjainak száma:

$$
N_1=\left\lceil\frac{20\,000}{50}\right\rceil=400
$$

A következő szint:

$$
N_2=\left\lceil\frac{400}{50}\right\rceil=8
$$

Gyökérszint:

$$
N_3=\left\lceil\frac{8}{50}\right\rceil=1
$$

Összesen:

$$
B(I)=20\,000+400+8+1
=\boxed{20\,409\text{ blokk}}
$$

A fa tehát 4 szintű: levél, két köztes szint és gyökér.

### b) Egy $A=c$ keresés költsége

a) Rendezetlen tábla, index nélkül

Legrosszabb esetben minden adatblokkot végig kell olvasni:

$$
\boxed{50000\text{?}}
$$

A helyes érték a táblablokkok száma:

$$
B(R)=\frac{1\,000\,000}{20}=50\,000
$$

Tehát a költség:

$$
\boxed{50\,000\text{ blokkbeolvasás}}
$$

b) Rendezett tábla, index nélkül

Bináris keresést használhatunk a blokkok között:

$$
\left\lceil\log_2 50\,000\right\rceil
=\boxed{16\text{ blokkbeolvasás}}
$$

Ez a becslés feltételezi, hogy a rekordok a keresési kulcs szerint rendezettek, és a kereséshez blokkonkénti bináris keresés használható.

c) B+ fa index használatával

A B+ fa 4 szintű, így a gyökértől a levélig legfeljebb 4 indexblokkot olvasunk be. Ha a levél egy rekordra mutat, annak adatblokkját is be kell olvasni:

$$
\boxed{4+1=5\text{ blokkbeolvasás}}
$$

Ha a keresett értékhez több rekord tartozik, további adatblokkok olvasása szükséges.

Összehasonlítás:

| Módszer | Költség |
| --- | --- |
| Rendezetlen tábla | 50 000 |
| Rendezett tábla | 16 |
| B+ fa index | 5 |

## 4. feladat – Kiválasztás és vetítés eredményének mérete

Adatok:

- $T(R)=1\,000\,000$
- Blokkméret: 4096 byte
- $L(R)=128$ byte/sor
- $V(R,A)=500$
- $L(W)=64$ byte/sor

### a) A bemeneti tábla blokkjainak száma

$$
B(R)=\left\lceil
\frac{T(R)\cdot L(R)}{4096}
\right\rceil
$$

$$
B(R)=\frac{1\,000\,000\cdot128}{4096}
=\boxed{31\,250}
$$

### b) A lekérdezés eredményének blokkjai

A lekérdezés:

sql
```
SELECT c1, c2, c3
FROM R
WHERE A = x;
```

Az egyenletességi feltételezés szerint az $A$ oszlop 500 különböző értéke egyenletesen oszlik el.

Ezért az eredmény várható sorszáma:

$$
T(W)=\frac{T(R)}{V(R,A)}
=\frac{1\,000\,000}{500}
=2000
$$

Az eredmény mérete 64 byte soronként:

$$
B(W)=\left\lceil\frac{2000\cdot64}{4096}\right\rceil
=\left\lceil31.25\right\rceil
=\boxed{32}
$$

Eredmények:

- $B(R)=31\,250$ blokk.
- $T(W)=2\,000$ sor.
- $B(W)=32$ blokk.

A vetítés azért csökkenti a tárolási méretet, mert az eredmény sorai rövidebbek: 128 byte helyett 64 byte-osak.

## 5. feladat – Külső összefuttatásos rendezés költsége

Adatok:

- $M=101$ memóriablokk
- $B(R)=1\,000\,000$

A külső rendezés kétféle munkát végez:

1. Kezdeti rendezett futamok létrehozása.
2. A futamok összefuttatása.

### 1. Kezdeti futamok száma

A memória egyszerre 101 blokk rendezését teszi lehetővé:

$$
R_0=\left\lceil\frac{1\,000\,000}{101}\right\rceil
=\boxed{9901}
$$

### 2. Összefuttatási menetek

Egy összefuttatási menetben legfeljebb $M-1=100$ futam fűzhető össze.

$$
P=\left\lceil\log_{100}(9901)\right\rceil=2
$$

Két összefuttatási menet kell.

### 3. Teljes I/O-költség

Minden menetben egyszer beolvassuk és egyszer kiírjuk az összes blokkot:

$$
C=2B(R)(1+P)
$$

$$
C=2\cdot1\,000\,000\cdot(1+2)
$$

$$
\boxed{C=6\,000\,000\text{ I/O művelet}}
$$

Ez a szokásos becslés, amely a kezdeti futamok létrehozását is egy teljes beolvasási és kiírási menetként számolja, és a végső rendezett eredmény kiírását is beleszámítja.

## 6. feladat – Összetett kiválasztás eredményének becslése

Adatok:

- $T(R)=1\,000\,000$
- $V(R,A)=500$
- $V(R,B)=1000$

Feltételezzük, hogy az oszlopértékek egyenletesen oszlanak el, és az $A$, $B$ feltételek függetlenek.

### a) $A=x$

sql
```
SELECT *
FROM R
WHERE A = x;
```

$$
T(W)=\frac{T(R)}{V(R,A)}
=\frac{1\,000\,000}{500}
=\boxed{2000}
$$

### b) $A=x$ és $B=y$

sql
```
SELECT *
FROM R
WHERE A = x
  AND B = y;
```

Független feltételeknél a szelektivitások összeszorzódnak:

$$
T(W)=\frac{T(R)}{V(R,A)\cdot V(R,B)}
$$

$$
T(W)=\frac{1\,000\,000}{500\cdot1000}
=\boxed{2}
$$

### c) $A=x$ vagy $B=y$

sql
```
SELECT *
FROM R
WHERE A = x
   OR B = y;
```

A két feltétel uniójának becslése:

$$
T(W)=T(A=x)+T(B=y)-T(A=x\land B=y)
$$

Az egyes részek:

$$
T(A=x)=2000
$$

$$
T(B=y)=\frac{1\,000\,000}{1000}=1000
$$

$$
T(A=x\land B=y)=2
$$

Ezért:

$$
T(W)=2000+1000-2=\boxed{2998}
$$

Az átfedést azért kell levonni, mert az `AND` feltételt teljesítő sorokat az `OR` esetében csak egyszer számoljuk.

## 7. feladat – JOIN eredményének mérete

Adatok:

- $T(R)=10\,000$
- $T(S)=4000$
- $V(R,A)=V(S,A)=500$

### a) CROSS JOIN

sql
```
SELECT *
FROM R CROSS JOIN S;
```

A kartézián szorzat minden $R$-beli sort minden $S$-beli sorral párosít:

$$
T(W)=T(R)\cdot T(S)
$$

$$
T(W)=10\,000\cdot4000
=\boxed{40\,000\,000}
$$

### b) NATURAL JOIN

sql
```
SELECT *
FROM R NATURAL JOIN S;
```

A `NATURAL JOIN` automatikusan összekapcsolja az azonos nevű oszlopokat, itt az $A$ oszlop alapján.

A szokásos becslési képlet:

$$
T(W)=\frac{T(R)\cdot T(S)}
{\max(V(R,A),V(S,A))}
$$

$$
T(W)=\frac{10\,000\cdot4000}{500}
=\boxed{80\,000}
$$

Ez a becslés feltételezi, hogy a két táblában az $A$ oszlop értékkészlete megegyezik, és az értékek egyenletesen oszlanak el.

## 8. feladat – JOIN végrehajtási költsége

Adatok:

| Paraméter | R tábla | S tábla |
| --- | --- | --- |
| Sorok száma $T$ | 1 000 000 | 60 000 |
| Sor/blokk $bf$ | 10 | 12 |
| Blokkok száma $B$ | 100 000 | 5 000 |

A memória mérete $M=101$ blokk.

A cél az $R.A=S.A$ feltétel szerinti összekapcsolás. Az alábbi alapképletek a bemeneti táblák olvasási és a köztes adatok írási/olvasási költségét becsülik; a végső eredmény kiírásának költségét nem számítják külön.

### a) Beágyazott ciklusú blokkos algoritmus (Block Nested Loop Join)

A kisebb, $S$ táblát választjuk külső táblának.

A memória $M-2=99$ blokkot biztosít a külső tábla egy adagjához; egy blokkot a belső tábla olvasására és egyet a kimenetre tartunk fenn.

A külső tábla adagjainak száma:

$$
\left\lceil\frac{B(S)}{M-2}\right\rceil
=\left\lceil\frac{5000}{99}\right\rceil
=51
$$

Minden adaghoz egyszer végigolvassuk az $R$ táblát:

$$
C=B(S)+
\left\lceil\frac{B(S)}{M-2}\right\rceil B(R)
$$

$$
C=5000+51\cdot100\,000
$$

$$
\boxed{C=5\,105\,000\text{ I/O}}
$$

Miért ilyen drága? Az $R$ táblát 51-szer kell végigolvasni.

### b) Hash join

A hash join két menetben hajtja végre az összekapcsolást:

1. Particionálja mindkét táblát a kapcsolókulcs hash értéke szerint.
2. A megfelelő partíciópárokat összekapcsolja.

A szokásos kétmenetes becslés:

$$
C=3(B(R)+B(S))
$$

$$
C=3(100\,000+5000)
$$

$$
\boxed{C=315\,000\text{ I/O}}
$$

Ez a képlet akkor érvényes, ha a partíciók mérete és a rendelkezésre álló memória lehetővé teszi a kétmenetes hash join végrehajtását. A feladat szokásos modelljében ezt feltételezzük.

### c) Rendezés alapú összekapcsolás (Sort-Merge Join)

Mindkét táblát rendezzük a kapcsolókulcs szerint, majd egyetlen összefuttatási menettel összekapcsoljuk őket.

Az 5. feladat képletét használjuk:

$$
C_{\text{sort}}(X)=
2B(X)\left(1+
\left\lceil\log_{M-1}
\left\lceil\frac{B(X)}{M}\right\rceil
\right\rceil\right)
$$

Az $R$ tábla rendezése:

$$
\left\lceil\frac{100\,000}{101}\right\rceil=991
$$

$$
P_R=\lceil\log_{100}(991)\rceil=2
$$

$$
C_{\text{sort}}(R)=2\cdot100\,000\cdot(1+2)
=600\,000
$$

Az $S$ tábla rendezése:

$$
\left\lceil\frac{5000}{101}\right\rceil=50
$$

$$
P_S=\lceil\log_{100}(50)\rceil=1
$$

$$
C_{\text{sort}}(S)=2\cdot5000\cdot(1+1)
=20\,000
$$

A két rendezett tábla összefuttatása:

Mindkét táblát egyszer beolvassuk:

$$
C_{\text{merge}}=100\,000+5000=105\,000
$$

Teljes költség:

$$
C=600\,000+20\,000+105\,000
$$

$$
\boxed{C=725\,000\text{ I/O}}
$$

### Összehasonlítás

| Algoritmus | Becsült I/O-költség |
| --- | --- |
| Block Nested Loop Join | 5 105 000 |
| Hash Join | 315 000 |
| Sort-Merge Join | 725 000 |

Ebben a példában a hash join a legolcsóbb. A blokkos beágyazott ciklus sokszor újraolvassa az egyik táblát, a rendezés pedig további beolvasásokat és kiírásokat igényel.

## 9. feladat – Index alapú összekapcsolás (Index Join)

Adatok az előző feladatból:

- $B(R)=100\,000$
- $B(S)=5000$
- $T(S)=60\,000$
- Az $R$ táblán van index, amelyet végig a memóriában tartunk.
- Az $R$ tábla nem klaszterezett (nem nyalábolt).
- Két esetet vizsgálunk: $V(R,A)=1\,000\,000$, illetve $V(R,A)=10\,000$.

Az index alapú összekapcsolásnál az $S$ sorait olvassuk, majd az index segítségével megkeressük az egyező $R$-beli sorokat. Mivel az index a memóriában van, az index bejárásának blokkolvasási költségét elhanyagoljuk.

A becsléshez feltételezzük, hogy az $R$ tábla kulcsértékei egyenletesen oszlanak el, és a két tábla között elegendő egyezés van.

### a) $V(R,A)=1\,000\,000$

Az $R$ tábla egymillió különböző kulcsértéket tartalmaz egymillió sorban, így egy értékhez átlagosan:

$$
\frac{T(R)}{V(R,A)}
=\frac{1\,000\,000}{1\,000\,000}=1
$$

$R$-beli sor tartozik.

Minden $S$-beli sorhoz átlagosan egy $R$-beli rekordot kell elérni. Mivel $R$ nem klaszterezett, ez rekordkeresésenként egy adatblokk olvasását jelentheti.

$$
C=B(S)+T(S)\cdot\frac{T(R)}{V(R,A)}
$$

$$
C=5000+60\,000\cdot1
$$

$$
\boxed{C=65\,000\text{ I/O}}
$$

### b) $V(R,A)=10\,000$

Egy $R$-beli kulcsértékhez átlagosan:

$$
\frac{T(R)}{V(R,A)}
=\frac{1\,000\,000}{10\,000}=100
$$

sor tartozik.

Ezért egy $S$-beli sorhoz átlagosan 100 egyező $R$-beli rekordot kell elérni.

$$
C=5000+60\,000\cdot100
$$

$$
\boxed{C=6\,005\,000\text{ I/O}}
$$

### Összefoglalás

| $V(R,A)$ | Átlagos egyező $R$-sor/kulcs | Becsült I/O |
| --- | --- | --- |
| 1 000 000 | 1 | 65 000 |
| 10 000 | 100 | 6 005 000 |

Miért változik ennyire a költség? Ha kevés a különböző kulcsérték, sok rekord tartozik ugyanahhoz a kulcshoz. Nem klaszterezett tárolásnál az egyező rekordok különböző blokkokban lehetnek, ezért sok adatblokkot kell beolvasni.

A számítás a feladat egyszerűsített modelljét követi: az index memóriában van, és minden egyező rekord elérése egy blokkbeolvasásba kerül. A tényleges I/O a blokkok közötti átfedéstől, a gyorsítótártól, a kulcsok egyezéseitől és az index szerkezetétől is függ.

## ZH előtti képlettár

| Feladat | Képlet |
| --- | --- |
| Tábla blokkjai | $B(R)=\lceil T(R)/bf(R)\rceil$ |
| Sűrű index blokkjai | $B(I)=\lceil T(R)/bf(I)\rceil$ |
| Ritka index blokkjai | $B(I)=\lceil B(R)/bf(I)\rceil$ |
| B+ fa blokkjai | Szintenkénti blokkszámok összege |
| Egyenlőségi kiválasztás | $T(W)=T(R)/V(R,A)$ |
| Független AND | $T(W)=T(R)/(V(R,A)V(R,B))$ |
| OR | $T(A)+T(B)-T(A\land B)$ |
| CROSS JOIN | $T(R)T(S)$ |
| Egyenlőségi JOIN | $T(R)T(S)/\max(V(R,A),V(S,A))$ |
| Külső rendezés | $2B(R)(1+\text{összefuttatási menetek})$ |
| Hash join | $3(B(R)+B(S))$ |
| Block Nested Loop | $B(S)+\lceil B(S)/(M-2)\rceil B(R)$ |

A legfontosabb vizsgastratégia: először számold ki a táblák blokkszámát, majd az algoritmus által végzett beolvasásokat, kiírásokat és ismételt bejárásokat. Mindig figyelj arra, hogy a képlet milyen feltételezésekkel él, és mikor kell felfelé kerekíteni.