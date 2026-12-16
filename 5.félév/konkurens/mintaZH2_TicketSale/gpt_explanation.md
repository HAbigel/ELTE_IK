# **2. ZH – Ticket Sale Simulator**

Elkészítettem a második ZH teljes megoldását is, az eredeti skeleton szerkezetét, konstansait, metódusneveit és kiírásait megtartva. Minden kiegészítéshez magyar nyelvű magyarázó kommenteket írtam, amelyek kitérnek arra is, hogy az adott megoldás konkurens programozási szempontból miért helyes.

**TicketSaleSimulator.java**

Teljes, kommentelt és tesztelt megoldás · 9,7 KB

&#x20;Mind az 5 tesztfuttatás sikeres

&#x20;Java-fájl letöltése

TicketSaleSimulator.java letöltése

## **1. Tesztelési eredmények**

Sikeres tesztfuttatások

# **5/5**

Eladott jegyek futtatásonként

# **20/20**

Átlagos teljes futásidő

# **15,18 mp**

Fordítási hibák és figyelmeztetések

# **0**

Java 21, -Xlint:all

**Eladott jegyek szektoronként**

SECTOR A

**5/5**

SECTOR B

**5/5**

SECTOR C

**5/5**

SECTOR D

**5/5**

Mind az öt futtatás során ugyanez az eredmény született.

| Ellenőrzés                              | Eredmény         |
| --------------------------------------- | ---------------- |
| Mind a 20 vásárló kapott jegyet         | Sikeres          |
| Mindenki megfelelő típusú jegyet kapott | Sikeres          |
| Egyetlen vásárló sem kapott két jegyet  | Sikeres          |
| Minden szektor készlete elfogyott       | Sikeres          |
| Mind a négy eladó befejezte működését   | Sikeres          |
| A program 15 másodperc után leállt      | Sikeres          |
| Futásidejű kivétel                      | Nem történt      |
| Holtpont                                | Nem jelentkezett |

Mivel ehhez a skeletonhoz nem tartozik beépített tesztelő, saját automatikus ellenőrzésekkel vizsgáltam a futtatások kimenetét.

## **2. A program architektúrája**

A feladatban a legfontosabb nehezítés, hogy **összesen egyetlen jegy fér el a közös sorban**, és csak a megfelelő szektorba jegyet kereső vásárló veheti azt ki.

## **3. Alkalmazott konkurens programozási eszközök**

| Eszköz                 | Felhasználás                             |
| ---------------------- | ---------------------------------------- |
| `ExecutorService`      | Szereplők futtatása                      |
| `newFixedThreadPool()` | 24 worker szál                           |
| `ConcurrentHashMap`    | Szálbiztos készletnyilvántartás          |
| `ArrayBlockingQueue`   | Egyférőhelyes jegysor                    |
| `synchronized`         | Összetett műveletek atomi végrehajtása   |
| `offer()`              | Jegy elhelyezése szabad kapacitás esetén |
| `peek()`               | Jegytípus ellenőrzése                    |
| `poll()`               | Jegy kivétele                            |
| `ThreadLocalRandom`    | Véletlenszerű várakozási idő             |
| `Thread.sleep()`       | Előírt várakozás                         |
| `shutdownNow()`        | Szimuláció leállítása                    |
| `awaitTermination()`   | Executor leállásának megvárása           |
| `InterruptedException` | Szabályos megszakításkezelés             |

## **4. A megoldás legfontosabb részei**

### **A) Osztályszintű változók**

```
private static final Map<String, Integer> TICKET_INVENTORY =
    new ConcurrentHashMap<>();

private static final Queue<String> TICKET_QUEUE =
    new ArrayBlockingQueue<>(1);

private static final Object TICKET_LOCK =
    new Object();

private static final ExecutorService EXECUTOR =
    Executors.newFixedThreadPool(
        SELLER_COUNT + CUSTOMER_COUNT
    );
```

A pool mérete:

\\[ 4+4\cdot5=24 \\]

Minden eladó és vásárló számára rendelkezésre áll egy worker.

A `Queue<String>` deklarációt megtartottam a skeletonból, mivel az `ArrayBlockingQueue` implementálja ezt az interfészt is, és minden szükséges művelet elérhető rajta.

### **B) Main – szereplők indítása**

Az eladók indítása:

```
for (String ticketType : TICKET_TYPES) {
    EXECUTOR.submit(() -> sellerAction(ticketType));
}
```

A vásárlók indítása:

```
int nextCustomerId = 1;

for (String ticketType : TICKET_TYPES) {
    for (int i = 0; i < TICKET_COUNT_PER_SELLER; i++) {

        final int customerId = nextCustomerId++;

        EXECUTOR.submit(
            () -> customerAction(customerId, ticketType)
        );
    }
}
```

Ezzel garantáljuk, hogy minden szektorra pontosan öt vásárló jusson.

| Vásárlói azonosítók | Jegytípus |
| ------------------- | --------- |
| 1–5                 | SECTOR A  |
| 6–10                | SECTOR B  |
| 11–15               | SECTOR C  |
| 16–20               | SECTOR D  |

A `customerId` azért külön lokális változó, mert a lambda kifejezés csak final vagy effectively final lokális változókat foghat be.

### **C) SellerAction – jegy elhelyezése**

A kritikus szakasz:

```
synchronized (TICKET_LOCK) {
    int remaining = TICKET_INVENTORY.get(ticketType);

    if (remaining <= 0) {
        break;
    }

    if (TICKET_QUEUE.offer(ticketType)) {

        TICKET_INVENTORY.put(
            ticketType,
            remaining - 1
        );

        published = true;
    }
}
```

A készlet csak akkor csökken, ha sikerült a jegyet elhelyezni a sorban.

Ha a sor megtelt, az `offer()` `false` értéket ad vissza. Ebben az esetben nem veszítünk el jegyet, hanem később újra próbálkozunk.

**Az eladó működésének szimulációja**

Raktáron

# **5**

Queue

# **0/1**

Megvásárolva

# **0**

**Üres queue**

Eladó: offer()Vásárló: peek() + poll()

Az eladó készlete 5 jegy.

Invariáns: 5 + 0 + 0 = 5

&#x20;Újrakezdés

### **D) CustomerAction – jegy megvásárlása**

Ez a ZH legfontosabb kritikus szakasza.

```
synchronized (TICKET_LOCK) {

    String availableTicket = TICKET_QUEUE.peek();

    if (ticketType.equals(availableTicket)) {
        TICKET_QUEUE.poll();

        purchased = true;
    }
}
```

Ha a vásárló megkapta a jegyét, kilép a metódusból.

```
if (purchased) {
    System.out.printf(
        "Customer %d got a ticket to %s%n",
        customerId,
        ticketType
    );

    return;
}
```

Ha nem kapott jegyet, vár egy véletlenszerű ideig, és újra próbálkozik.

## **5. A ZH legnagyobb csapdája: peek() és poll()**

A következő megoldás elsőre helyesnek tűnhet:

```
if (ticketType.equals(TICKET_QUEUE.peek())) {
    TICKET_QUEUE.poll();

    return;
}
```

Az `ArrayBlockingQueue` szálbiztos, de ettől még a két művelet együtt nem atomi.

**Race condition szemléltetése**

Zár nélkülKözös zárral

Queue

# **SECTOR A**

**Vásárló 1**

Ellenőrzés előtt

**Vásárló 2**

Ellenőrzés előtt

1/5. lépésMindkét vásárló A típusú jegyet szeretne.

ElőzőKövetkező

Ennél még rosszabb eset is előfordulhat: az első vásárló kiveszi az A jegyet, majd egy eladó behelyez egy B jegyet, és a második A vásárló tévesen azt veszi ki.

**Ezért kell a peek() és poll() műveleteket együtt védeni.**

## **6. Miért nem put() és take()?**

Ebben a ZH-ban eltérő megoldás szükséges az általános producer-consumer mintától.

| Metódus   | Miért használjuk vagy kerüljük?             |
| --------- | ------------------------------------------- |
| `offer()` | Nem vár szabad kapacitásra                  |
| `add()`   | Megtelt sornál kivételt dobna               |
| `put()`   | A közös zár birtokában holtpontot okozhatna |
| `peek()`  | Megmutatja a jegy típusát                   |
| `poll()`  | Eltávolítja az ellenőrzött jegyet           |
| `take()`  | Nem megfelelő típusú jegyet is kivehetne    |

### **Hibás megoldás, amely deadlockot okozhat**

```
synchronized (TICKET_LOCK) {
    TICKET_QUEUE.put(ticketType);
}
```

Ha a queue tele van, az eladó a `put()` metódusban várakozna, miközben birtokolja a közös zárat.

A vásárlónak ugyanerre a zárra lenne szüksége a jegy kivételéhez. Így egyikük sem tudna továbbhaladni.

Az `offer()` használatával ezt elkerüljük.

## **7. A synchronized blokk megfelelő mérete**

A következő műveleteket szándékosan a kritikus szakaszon kívül helyeztem el:

- A véletlenszám-generálás.
- A `Thread.sleep()` hívások.
- A konzolra történő kiírások.

A zár kizárólag addig foglalt, amíg a megosztott állapotot ellenőrizzük és módosítjuk.

Ennek következtében a konzolüzenetek sorrendje esetenként eltérhet a tényleges műveleti sorrendtől. Ez nem befolyásolja a jegyek kiosztásának helyességét.

### **Véletlenszerű várakozás**

A két szereplő ugyanazt a segédmetódust használja:

```
private static void sleepRandom()
        throws InterruptedException {

    Thread.sleep(
        ThreadLocalRandom.current().nextInt(
            SLEEP_TIME_MIN,
            SLEEP_TIME_MAX + 1
        )
    );
}
```

A `+ 1` azért szükséges, mert a `nextInt()` felső határa kizárólagos.

Így a várakozás 100 és 500 ms közötti lehet, mindkét határértéket beleértve.

## **8. Szabályos leállítás**

Ez a ZH abban is eltér a PetShop beadandótól, hogy nem az összes vásárló befejeződése határozza meg a szimuláció végét, hanem egy előre megadott időtartam.

```
Thread.sleep(SHUTDOWN_TIME);
```

Majd a `finally` blokkban:

```
EXECUTOR.shutdownNow();

if (!EXECUTOR.awaitTermination(
        1, TimeUnit.SECONDS)) {

    System.err.println(
        "Executor did not terminate in time."
    );
}
```

Minden eladó és vásárló ciklusa figyeli a megszakítási jelzőt:

```
while (!Thread.currentThread().isInterrupted()) {
    // Működés
}
```

A megszakítási kivételt pedig megfelelően kezeljük:

```
catch (InterruptedException e) {
    Thread.currentThread().interrupt();
}
```

Így nincs szükség `System.exit()` használatára.

## **9. Értelmezési döntések**

| Kérdés                | Választott megoldás                                                           |
| --------------------- | ----------------------------------------------------------------------------- |
| Megtelt jegysor       | `offer()` és későbbi újrapróbálkozás                                          |
| Készlet csökkentése   | Csak sikeres sorba helyezéskor                                                |
| Tevékeny várakozás    | Nincs folyamatos busy waiting; a feladat által előírt sleep-alapú polling van |
| Jegytípus ellenőrzése | `peek()` a skeleton előírása szerint                                          |
| Szimuláció időtartama | 15 másodperc, akkor is, ha korábban elfogynak a jegyek                        |
| Vásárlói azonosítók   | 1–20                                                                          |
| Közös monitor         | Egy külön `TICKET_LOCK` objektum                                              |
| Belső adatszerkezetek | Szálbiztos map és egyférőhelyes blocking queue                                |

Mind az öt tesztfuttatás során elfogyott mind a húsz jegy. Elméletileg azonban tetszőleges szálütemezés mellett nem garantálható egyszerre minden jegy kiosztása és a szigorú 15 másodperces időkorlát. A megoldás az időkorlátot betartó leállítást részesíti előnyben.

## **10. A két ZH összehasonlítása**

| Témakör                 | AuctionHouse | TicketSaleSimulator |
| ----------------------- | ------------ | ------------------- |
| Hagyományos Thread      | ✓            |                     |
| ExecutorService         |              | ✓                   |
| Runnable lambda         | ✓            | ✓                   |
| Synchronized blokk      | ✓            | ✓                   |
| BlockingQueue           | ✓            | ✓                   |
| Korlátozott kapacitás   | ✓            | ✓                   |
| ConcurrentHashMap       | ✓ (Set)      | ✓ (Map)             |
| Időkorlátos poll        | ✓            |                     |
| Peek + poll atomicitása |              | ✓                   |
| Wait / notifyAll        | ✓            |                     |
| Thread.start / join     | ✓            |                     |
| Thread.isAlive          | ✓            |                     |
| ShutdownNow             |              | ✓                   |
| AwaitTermination        |              | ✓                   |
| Véletlenszám-generálás  | ✓            | ✓                   |
| Megszakításkezelés      | ✓            | ✓                   |

**A két ZH legfontosabb közös tanulsága:** attól, hogy egy adatszerkezet szálbiztos, a rajta végzett összetett műveletsor még nem feltétlenül atomi. Mindkét feladatban ennek felismerése kulcsfontosságú a helyes megoldáshoz.