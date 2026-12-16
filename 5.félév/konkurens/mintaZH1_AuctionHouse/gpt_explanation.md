# **1. ZH – Aukciós ház (AuctionHouse)**

Elkészítettem mindhárom részfeladat teljes megoldását az eredeti skeleton alapján, részletes **magyar nyelvű magyarázó kommentekkel**.

javac AuctionHouse.java
java AuctionHouse

**AuctionHouse.java**

Teljes, kommentelt, lefordított és tesztelt megoldás

&#x20;Mind a 10 tesztfuttatás sikeres

&#x20;Java-fájl letöltése

AuctionHouse.java letöltése

Megtartottam az eredeti osztályszerkezetet, metódusneveket, konstansokat és a `runChecks()` tesztelő teljes implementációját.

## **1. Tesztelési eredmények**

Lefedett részfeladatok

# **3/3**

Összesen 35 pontos feladatsor

Sikeres futtatások

# **10/10**

Átlagos futásidő

# **4,25 mp**

Fordítási figyelmeztetések

# **0**

Java 21, -Xlint:all

Az egyik tényleges futtatás eredménye:

```
GOOD Only the current thread is running
GOOD nftIdx > 0
GOOD Money is not lost: 999901 + 99 = 1000000
GOOD [Only Task 2] Total commission not zero: 67665 > 0
GOOD [Only Task 3] Sold item count not zero: 303 > 0
GOOD [Only Task 3] Some collectors have become owners of NFTs: 5 > 0
GOOD [Only Task 3] Sometimes, collectors found no auction: 958 > 0
GOOD Altogether 0 conditions failed
```

Mind a tíz futtatás során minden beépített ellenőrzés sikeres volt. Ez természetesen nem garantálja a hivatalos maximális pontszámot vagy az összes lehetséges szálütemezés helyességét.

## **2. Alkalmazott konkurens programozási eszközök**

| Eszköz                           | Felhasználás                                     |
| -------------------------------- | ------------------------------------------------ |
| `Thread`                         | Művészek, árverésvezető, gyűjtők                 |
| `Runnable` lambda                | Szálak viselkedésének meghatározása              |
| `synchronized`                   | Megosztott adatok és összetett műveletek védelme |
| `ArrayBlockingQueue`             | Licitek fogadása                                 |
| `poll(1, TimeUnit.MILLISECONDS)` | Időkorlátos várakozás a licitekre                |
| `offer()`                        | Licit beadása kapacitásra várakozás nélkül       |
| `ConcurrentHashMap.newKeySet()`  | Egyedi nyertesek tárolása                        |
| `isAlive()`                      | Szereplők működésének ellenőrzése                |
| `start()`                        | Szálak elindítása                                |
| `join()`                         | Szálak befejeződésének megvárása                 |
| `wait()`                         | Az első NFT elkészülésének megvárása             |
| `notifyAll()`                    | Az árverésvezető értesítése                      |
| `ThreadLocalRandom`              | Véletlenszám-generálás                           |
| `InterruptedException`           | Szabályos megszakításkezelés                     |

## **3. A program architektúrája**

16 külön elindított szereplőszál és a Main.

## **4. A megoldás legfontosabb részei**

### **1. feladat – Művész (10 pont)**

A legfontosabb, hogy a következő három változót együtt kell védenünk:

- `nftIdx`
- `remainingNftPrice`
- `nfts`

Ezért létrehoztam egy közös monitort.

```
private static final Object nftLock = new Object();
```

A művészek kritikus szakasza:

```
synchronized (nftLock) {
    if (nftIdx >= nfts.length || price > remainingNftPrice) {
        break;
    }

    nfts[nftIdx] = new NFT(artistIdx, price);
    nftIdx++;
    remainingNftPrice -= price;

    if (nftIdx == 1) {
        nftLock.notifyAll();
    }
}
```

**Miért nem elegendő két AtomicInteger?**

Mert az index ellenőrzése, a rendelkezésre álló pénz ellenőrzése, a tömb módosítása és a két számláló frissítése együtt alkotnak egy összetett műveletet.

A 20 ms-os várakozás és a véletlen ár generálása a synchronized blokkon kívül történik, így nem akadályozzuk feleslegesen a többi művészt.

### **2. feladat – Árverésvezető (15 pont)**

Az árverésvezető minden aukcióhoz új queue-t hoz létre.

```
BlockingQueue<AuctionOffer> currentAuction =
    new ArrayBlockingQueue<>(MAX_AUCTION_OFFERS);
```

A licitek fogadásának kulcsa:

```
AuctionOffer offer =
    currentAuction.poll(1, TimeUnit.MILLISECONDS);
```

Itt nem használhatunk egyszerű `take()`-et, mert ha senki sem licitál, az árverésvezető határozatlan ideig várakozhatna.

A legjobb ajánlat kiválasztása:

```
if (winningOffer == null ||
        offer.offeredSum > winningOffer.offeredSum) {

    winningOffer = offer;
}
```

Az aukció lezárása után az `auctionQueue` értéke `null`, majd következik a 3 ms-os szünet.

### **3. feladat – Gyűjtő (10 pont)**

A feladat egyik legérdekesebb része annak biztosítása, hogy egy gyűjtő csak egyszer licitáljon ugyanazon az aukción.

Ehhez nincs szükség külön aukcióazonosítóra vagy mapre.

Mivel minden aukcióhoz új queue objektumot hozunk létre, elegendő eltárolni az utolsó aukció referenciáját:

```
BlockingQueue<AuctionOffer> lastAuction = null;
```

Majd:

```
if (currentAuction != lastAuction) {
    if (currentAuction.offer(offer)) {
        lastAuction = currentAuction;
    }
}
```

A `!=` itt referenciaazonosságot ellenőriz. Ha különböző queue objektumokról van szó, akkor különböző aukciókról beszélünk.

## **5. Egy különösen fontos race condition**

Ezt a hibát könnyű lenne elkövetni a ZH-n:

```
// Hibás megoldás
if (auctionQueue != null) {
    auctionQueue.add(offer);
}
```

Az ellenőrzés és a beszúrás között az árverésvezető lezárhatja az aukciót.

| **Gyűjtő**                    | **Árverésvezető**     |
| ----------------------------- | --------------------- |
| `auctionQueue != null` → true | –                     |
| –                             | `auctionQueue = null` |
| `auctionQueue.add(offer)`     | –                     |

Eredmény: NullPointerException

Ezért a megoldásomban külön monitort használok az aukció megnyitásához, lezárásához és a licitek beadásához.

```
private static final Object auctionLock = new Object();
```

Ez nemcsak a `NullPointerException` lehetőségét szünteti meg, hanem megakadályozza a már lezárt aukcióra történő licitálást is.

Egy egyszerű `volatile` referencia önmagában nem oldaná meg a teljes ellenőrzés–módosítás problémát.

## **6. Miért nem alakul ki holtpont a normál működésben?**

Két külön monitort használunk.

| Monitor       | Védett adatok                                                  |
| ------------- | -------------------------------------------------------------- |
| `nftLock`     | NFT-tömb, index, pénzügyi keret                                |
| `auctionLock` | Aktuális aukció, licit beadása, sikertelen próbálkozások száma |

A megoldásban egyik monitort sem próbáljuk megszerezni a másik birtokában.

A következő műveletek is a megfelelő monitorokon kívül történnek:

- `Thread.sleep()`
- időkorlátos `poll()`
- `Thread.join()`

Az első NFT-re várakozó `wait()` pedig elengedi a hozzá tartozó monitort.

Így nem akadályozzuk meg a várakozás feloldásához szükséges szereplők működését.

## **7. A feladatleírás eltérései és értelmezése**

A skeleton és a szöveges feladatleírás között találtam néhány eltérést. Ezeket a következőképpen kezeltem.

| Kérdés                   | Választott implementáció                                  |
| ------------------------ | --------------------------------------------------------- |
| Gyűjtők várakozása       | 10–20 ezredmásodperc, a skeleton alapján                  |
| NFT ára                  | 100–1000, mindkét leírás alapján                          |
| `MAX_NFT_PRICE = 100`    | Eredeti konstans változatlanul hagyva                     |
| Eladásszámláló növelése  | Csak akkor, ha érkezett licit                             |
| Jutalék                  | Az NFT alapárának és a nyertes licitnek az összegéből 10% |
| Eladott NFT eltávolítása | Nem távolítjuk el, mert a skeleton ezt nem kéri           |

Az időkorlátos `poll()` után egy azonnali, nem blokkoló ellenőrzést is beépítettem a lezárással versengő licitek kezelésére. Emiatt az egy ezredmásodperces határ pillanatában érkező licit még elfogadható, ha az aukció lezárása előtt sikeresen bekerült a sorba.

Az eredeti tesztelő `System.exit(42)` hívását szándékosan meghagytam. A 42-es kilépési kód tehát ebben a programban nem futási hibát jelent.

**Az első ZH megoldása elkészült.** A letölthető Java-fájlban minden fontos kiegészítés mellett szerepel, hogy mit csinál, hogyan működik, illetve miért szükséges konkurens programozási szempontból.

Küldheted a második ZH leírását és skeletonját. Ugyanilyen módon egészítem ki, kommentálom és tesztelem.