# **14. lecke – ZH-megoldási stratégia és JavaDocs**

3\. fázis – Részletes tanulás14/14. lecke

Elérkeztünk az utolsó leckéhez. Most már nem újabb konkurens eszközök megtanulása a cél, hanem az, hogy a ZH-n önállóan felismerd, melyik problémához milyen eszközt kell használni, és milyen sorrendben érdemes implementálnod a programot.

## **1. A teljes ZH megoldási stratégiája**

A legrosszabb stratégia, ha az első mondat elolvasása után rögtön elkezdesz kódolni. Könnyen előfordulhat, hogy később teljes osztályokat kell átírnod, mert nem tervezted meg a kommunikációt.

1. **Feladatleírás elolvasása**

   Szereplők, követelmények, kötelező technológiák azonosítása.
2. **Architektúra megtervezése**

   Osztályok, mezők, kommunikációs csatornák, várakozási függőségek.
3. **Egyszerű adatosztályok implementálása**

   Enumok, request osztályok, absztrakt ősosztályok.
4. **Közös erőforrások implementálása**

   Queue-k, kollekciók, számlálók, szálbiztos metódusok.
5. **Runnable és Callable osztályok**

   A szereplők viselkedése és kommunikációja.
6. **Main implementálása**

   Inicializálás, executor, submit, Future, leállítás.
7. **Fordítás és tesztelés**

   Fordítási hibák, futás, kommunikáció, leállás.
8. **Konkurens hibák ellenőrzése**

   Race condition, deadlock, tevékeny várakozás, felesleges zárolás.

## **2. Időbeosztás a ZH-n**

Mivel nem ismerem a ZH pontos időtartamát, az alábbi kalkulátorban beállíthatod a rendelkezésre álló időt.

ZH időtartama

# **90 perc**

45

90

120

180

Feladat értelmezése és tervezés

0–9. perc

9 perc

Adatosztályok és közös erőforrások

9–27. perc

18 perc

Szereplők implementálása

27–59. perc

32 perc

Main és leállítás

59–72. perc

13 perc

Fordítás és tesztelés

72–86. perc

14 perc

Végső ellenőrzés

86–90. perc

4 perc

Javasolt időbeosztás, nem hivatalos vizsgakövetelmény.

Ha valamelyik részfeladattal elakadsz, ne töltsd el vele az egész hátralévő időt. Először készíts működő alapimplementációt, majd térj vissza a nehezebb követelményekhez.

## **3. Milyen sorrendben írd meg az osztályokat?**

A PetShop beadandó esetében például a következő sorrend lett volna célszerű:

| Sorrend | Osztály           | Indok                           |
| ------- | ----------------- | ------------------------------- |
| 1.      | `State`           | Egyszerű enum                   |
| 2.      | `Pet`             | Az állatok közös viselkedése    |
| 3.      | Állatfajták       | Egyszerű öröklődés              |
| 4.      | `CheckoutRequest` | Kommunikációs objektum          |
| 5.      | `PetShop`         | Közös állapot és queue-k        |
| 6.      | `Customer`        | Közös vásárlói tulajdonságok    |
| 7.      | `Cashier`         | Fizetések feldolgozása          |
| 8.      | `Parent`          | Gyerekek koordinálása           |
| 9.      | `Child`           | Állatválasztás és kommunikáció  |
| 10.     | `Main`            | Minden szereplő összekapcsolása |

A sorrend nem kötelező. A Java képes egymásra hivatkozó osztályokat együtt lefordítani. A cél az, hogy először az alapvető adatszerkezeteket és metódusokat alakítsd ki, amelyekre a szereplők viselkedése épül.

## **4. Feladatleírásból Java-eszköz – összefoglaló**

Ez a táblázat az egész felkészülés egyik legfontosabb összefoglalója.

| Ha ezt olvasod a feladatban…                        | Erre gondolj                |
| --------------------------------------------------- | --------------------------- |
| Önállóan működő szereplő                            | `Runnable`                  |
| Számítás eredményét adja vissza                     | `Callable<T>`               |
| Pontosan N worker szál                              | `newFixedThreadPool(N)`     |
| Igény szerint létrehozott és újrafelhasznált szálak | `newCachedThreadPool()`     |
| Megvárja egy feladat befejezését                    | `Future.get()`              |
| Megvárja egy szál befejezését                       | `Thread.join()`             |
| Közös egész számláló                                | `AtomicInteger`             |
| Közös logikai jelző                                 | `AtomicBoolean`             |
| Egy erőforrás egyszer foglalható le                 | CAS vagy `synchronized`     |
| Több összetartozó mező                              | Közös `synchronized` blokk  |
| Kérelmeket küld és fogad                            | `BlockingQueue`             |
| Korlátozott kapacitás                               | `ArrayBlockingQueue`        |
| Sürgősebb kérelem először                           | `PriorityBlockingQueue`     |
| Természetes rendezés                                | `Comparable`                |
| Külső rendezési szabály                             | `Comparator`                |
| Saját kérésének befejezését várja                   | Kérésenkénti válaszcsatorna |
| Egy feltétel teljesülését várja                     | `wait()` / `notifyAll()`    |
| Többféle feltételre várnak                          | `Condition`                 |
| Nem akar várni a zárra                              | `tryLock()`                 |
| Zárra várás közben megszakítható                    | `lockInterruptibly()`       |
| Közös kulcs–érték tároló                            | `ConcurrentHashMap`         |
| Egyedi elemek nyilvántartása                        | Szálbiztos `Set`            |
| Folyamatos működés leállítása                       | Interruption                |
| Minden véges feladat befejeződése                   | Future-lista és `get()`     |
| Executor teljes leállásának megvárása               | `awaitTermination()`        |
| Véletlenszerű viselkedés                            | `ThreadLocalRandom`         |

A konkrét feladatban előírt megoldás mindig elsőbbséget élvez az általános ajánlásokkal szemben.

# **Újrahasználható kódsablonok**

Az alábbi mintákat érdemes olyan szinten megtanulnod, hogy a ZH-n segítség nélkül is meg tudd írni őket.

## **5. Szálak létrehozása**

### **Hagyományos módon**

```
Thread t1 = new Thread(new Worker());
Thread t2 = new Thread(new Worker());

t1.start();
t2.start();

t1.join();
t2.join();
```

### **ExecutorService segítségével**

```
ExecutorService pool =
    Executors.newFixedThreadPool(2);

Future<?> f1 = pool.submit(new Worker());
Future<?> f2 = pool.submit(new Worker());

f1.get();
f2.get();

pool.shutdown();
```

### **Lambda segítségével**

```
pool.submit(() -> {
    System.out.println("Working");
});
```

### **Callable eredmény visszaadásával**

```
Future<Integer> future = pool.submit(() -> {
    return 42;
});

int result = future.get();
```

## **6. Megosztott állapot védelme**

**Egyszerű számláló**

```
private final AtomicInteger count =
    new AtomicInteger(0);

public void increment() {
    count.incrementAndGet();
}

public int getCount() {
    return count.get();
}
```

**Egyszeri erőforrás-foglalás**

```
private final AtomicBoolean selected =
    new AtomicBoolean(false);

public boolean select() {
    return selected.compareAndSet(false, true);
}
```

**Összetett kritikus szakasz**

```
public synchronized boolean select() {
    if (!selected) {
        selected = true;
        return true;
    }

    return false;
}
```

Ebben a változatban a selected egy közönséges boolean mező.

**Kritikus szakasz külön zárral**

```
private final Object lock = new Object();

public void update() {
    synchronized (lock) {
        // Közös állapot módosítása
    }
}
```

**Explicit zár**

```
private final Lock lock = new ReentrantLock();

public void update() {
    lock.lock();

    try {
        // Közös állapot módosítása
    } finally {
        lock.unlock();
    }
}
```

Ezek alternatív minták, nem egyetlen osztály egymással kombinálandó metódusai.

## **7. Producer-consumer és kérés-válasz kommunikáció**

### **Közös kérelemsor**

```
private final BlockingQueue<Request> requests =
    new LinkedBlockingQueue<>();

public void submitRequest(Request request)
        throws InterruptedException {

    requests.put(request);
}

public Request getNextRequest()
        throws InterruptedException {

    return requests.take();
}
```

### **Prioritásos kérelemsor**

```
private final BlockingQueue<Request> requests =
    new PriorityBlockingQueue<>(
        10,
        Comparator.comparingInt(Request::getPriority)
                  .reversed()
    );
```

### **Kérésenkénti befejezési jelzés**

```
class Request {
    private final BlockingQueue<Boolean> completed =
        new LinkedBlockingQueue<>();

    public void complete() {
        completed.add(true);
    }

    public void awaitCompletion()
            throws InterruptedException {

        completed.take();
    }
}
```

Ez utóbbi a PetShop `CheckoutRequest` osztályának általánosított mintája.

A sorrend a kérés küldőjénél:

```
Request request = new Request();

resource.submitRequest(request);

request.awaitCompletion();
```

A kérés feldolgozójánál:

```
Request request = resource.getNextRequest();

process(request);

request.complete();
```

## **8. Feltételre történő várakozás**

### **Synchronized + wait / notifyAll**

```
private boolean finished = false;

public synchronized void awaitCompletion()
        throws InterruptedException {

    while (!finished) {
        wait();
    }
}

public synchronized void complete() {
    finished = true;
    notifyAll();
}
```

### **ReentrantLock + Condition**

```
private final Lock lock = new ReentrantLock();

private final Condition completed =
    lock.newCondition();

private boolean finished = false;

public void awaitCompletion()
        throws InterruptedException {

    lock.lockInterruptibly();

    try {
        while (!finished) {
            completed.await();
        }
    } finally {
        lock.unlock();
    }
}

public void complete() {
    lock.lock();

    try {
        finished = true;
        completed.signalAll();

    } finally {
        lock.unlock();
    }
}
```

Mindkét esetben a közös állapot tárolja, hogy bekövetkezett-e az esemény. Az értesítés önmagában nem elegendő.

## **9. Folyamatos worker és véges szereplő**

### **Megszakításig futó worker**

```
@Override
public void run() {
    try {
        while (!Thread.currentThread().isInterrupted()) {
            Request request = resource.getNextRequest();

            process(request);

            request.complete();
        }
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
}
```

### **Véges szereplő**

```
@Override
public void run() {
    resource.enter();

    try {
        Request request = new Request();

        resource.submitRequest(request);

        request.awaitCompletion();

    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();

    } finally {
        resource.leave();
    }
}
```

## **10. Univerzális Main-sablon**

Az ilyen szimulációs feladatoknál ezt a szerkezetet nagyon gyakran újra tudod használni.

```
import java.util.*;
import java.util.concurrent.*;

public class Main {

    public static void main(String[] args)
            throws InterruptedException, ExecutionException {

        // Objektumok inicializálása

        List<Runnable> backgroundTasks = new ArrayList<>();
        List<Runnable> finiteTasks = new ArrayList<>();

        // Szereplők létrehozása és listák feltöltése

        int threadCount =
            backgroundTasks.size() + finiteTasks.size();

        ExecutorService pool =
            Executors.newFixedThreadPool(threadCount);

        List<Future<?>> futures = new ArrayList<>();

        try {
            for (Runnable task : backgroundTasks) {
                pool.submit(task);
            }

            for (Runnable task : finiteTasks) {
                futures.add(pool.submit(task));
            }

            for (Future<?> future : futures) {
                future.get();
            }

        } finally {
            pool.shutdownNow();

            if (!pool.awaitTermination(
                    5, TimeUnit.SECONDS)) {

                System.err.println("Shutdown failed");
            }
        }

        // Végső eredmények kiírása
    }
}
```

A sablonban feltételezzük, hogy a listákat feltöltöttük, legalább egy szereplő létezik, és az egyes feladatok együttműködnek a megszakítási mechanizmussal.

# **Elméleti összefoglaló**

## **11. Java Memory Model – Happens-before**

A ZH-n előfordulhatnak olyan kérdések, amelyek nem egyszerűen a kölcsönös kizárásról, hanem a változók láthatóságáról szólnak.

A happens-before kapcsolat azt biztosítja, hogy az egyik művelet hatásai megfelelően láthatók legyenek a másik művelet számára.

| Esemény                                  | Garantált kapcsolat                                      |
| ---------------------------------------- | -------------------------------------------------------- |
| `thread.start()` előtti műveletek        | Az elindított szál műveletei előtt                       |
| Egy szál műveletei                       | A sikeres `join()` utáni műveletek előtt                 |
| Monitor elengedése                       | Ugyanazon monitor későbbi megszerzése előtt              |
| Atomic változó megfelelő írása           | Az azt követő megfelelő olvasás előtt                    |
| Feladat beadása előtti műveletek         | A beadott feladat műveletei előtt                        |
| Aszinkron feladat műveletei              | A sikeres `Future.get()` utáni műveletek előtt           |
| Elem queue-ba helyezése előtti műveletek | Az elem másik szál általi átvétele utáni műveletek előtt |

### **Példa – Nem minden mezőnek kell AtomicIntegernek lennie**

```
class Worker implements Runnable {
    private int result = 0;

    @Override
    public void run() {
        result = 42;
    }

    public int getResult() {
        return result;
    }
}
```

```
Worker worker = new Worker();

Future<?> future = pool.submit(worker);

future.get();

System.out.println(worker.getResult());
```

Ebben a példában garantáltan 42-t kapunk, ha a feladat sikeresen befejeződött, és más szál nem módosítja a mezőt.

A `Future.get()` biztosítja a szükséges memórialáthatóságot.

### **Atomicity, visibility és mutual exclusion**

| Fogalom          | Jelentés                                                           |
| ---------------- | ------------------------------------------------------------------ |
| Atomicity        | A művelet oszthatatlanként viselkedik                              |
| Visibility       | Más szálak megfelelően érzékelik a módosítást                      |
| Mutual exclusion | Egyszerre csak egy szál hajthatja végre a védett kritikus szakaszt |
| Thread safety    | A program konkurens használat mellett is megőrzi a helyességét     |
| Race condition   | A helyesség a műveletek végrehajtási sorrendjétől függhet          |
| Deadlock         | A szükséges műveletek körkörös függőség miatt nem haladhatnak      |
| Starvation       | Egy szál tartósan nem jut a szükséges erőforráshoz                 |
| Livelock         | A szálak aktívak, de nincs érdemi előrehaladás                     |

## **12. Mikor nem szükséges szinkronizáció?**

Ez ugyanolyan fontos, mint annak felismerése, hogy mikor kell.

| Adat                                            | Szükséges védelem?              |
| ----------------------------------------------- | ------------------------------- |
| Egyetlen szál által használt lokális változó    | Nem                             |
| Egyetlen szál által használt lista              | Nem                             |
| Megfelelően publikált immutable objektum        | Nem                             |
| Változatlan, megfelelően publikált név          | Nem                             |
| Csak a Main által végzett összesítés            | Nem                             |
| Szálbiztos queue egyedi művelete                | Nem kell további külső zár      |
| AtomicInteger `incrementAndGet()`               | Nem kell további külső zár      |
| Több szál által módosított közönséges számláló  | Igen                            |
| Több összetartozó megosztott mező               | Igen                            |
| Szálbiztos kollekció több összetartozó művelete | További védelemre lehet szükség |

A *thread confinement* azt jelenti, hogy egy adott adatot kizárólag egyetlen szál kezel.

Az *immutability* azt jelenti, hogy egy objektum állapota a létrehozása után nem módosítható.

Mindkét tervezési elv csökkentheti a szükséges szinkronizáció mennyiségét.

### **Fontos: final nem egyenlő immutable**

```
private final List<String> names =
    new ArrayList<>();
```

Ez megakadályozza a lista referenciájának lecserélését, de a lista tartalma továbbra is módosítható, és a lista nem lesz automatikusan szálbiztos.

# **JavaDocs használata a ZH-n**

## **13. Hol keresd az egyes osztályokat?**

A JavaDocsban nem szükséges minden metódus nevét fejből tudnod. Sokkal fontosabb, hogy tudd, melyik osztály vagy interfész dokumentációjában kell keresned.

A felkészülés során végig Java 21 dokumentációt használtunk referenciaként. A vizsgán természetesen az ott elérhető Java-verzió dokumentációját használd.

**Java API dokumentáció**

[Java 21 API Documentation](https://docs.oracle.com/en/java/javase/21/docs/api/index.html?utm_source=chatgpt.com)

Osztályok, interfészek, konstruktorok és metódusok.

**A három legfontosabb csomag**

[java.util.concurrent](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/package-summary.html?utm_source=chatgpt.com)

ExecutorService, Future, Callable, BlockingQueue, ConcurrentHashMap és ThreadLocalRandom.

[java.util.concurrent.atomic](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/package-summary.html?utm_source=chatgpt.com)

AtomicInteger, AtomicBoolean, AtomicLong, AtomicReference.

[java.util.concurrent.locks](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/locks/package-summary.html?utm_source=chatgpt.com)

Lock, ReentrantLock, Condition.

### **Kereshető JavaDocs-gyorstáblázat**

## **JavaDocs kereső**

26 találat / 26 osztály és interfész

Threadjava.langstart, run, join, sleep, interrupt, isInterrupted, interruptedRunnablejava.langrunObjectjava.langwait, notify, notifyAllExecutorsjava.util.concurrentnewFixedThreadPool, newCachedThreadPoolExecutorServicejava.util.concurrentsubmit, execute, shutdown, shutdownNow, awaitTermination, invokeAll, invokeAnyFuturejava.util.concurrentget, cancel, isDone, isCancelledCallablejava.util.concurrentcallBlockingQueuejava.util.concurrentput, take, add, offer, poll, remove, peekLinkedBlockingQueuejava.util.concurrentconstructor, capacity, put, takeArrayBlockingQueuejava.util.concurrentconstructor, capacity, fairnessPriorityBlockingQueuejava.util.concurrentconstructor, priority, comparator, takeConcurrentLinkedQueuejava.util.concurrentadd, poll, peek, sizeConcurrentHashMapjava.util.concurrentputIfAbsent, compute, computeIfAbsent, computeIfPresent, merge, replaceCopyOnWriteArrayListjava.util.concurrentaddIfAbsent, iteratorCollectionsjava.utilsynchronizedList, synchronizedMap, synchronizedSetAtomicIntegerjava.util.concurrent.atomicget, set, incrementAndGet, getAndIncrement, addAndGet, compareAndSetAtomicBooleanjava.util.concurrent.atomicget, set, compareAndSet, getAndSetAtomicLongjava.util.concurrent.atomicgetAndIncrement, addAndGet, compareAndSetAtomicReferencejava.util.concurrent.atomicget, set, compareAndSetLockjava.util.concurrent.lockslock, unlock, tryLock, lockInterruptibly, newConditionReentrantLockjava.util.concurrent.locksfairness, constructor, getHoldCount, isLockedConditionjava.util.concurrent.locksawait, signal, signalAll, awaitNanosComparablejava.langcompareToComparatorjava.utilcompare, comparing, comparingInt, reversed, thenComparingTimeUnitjava.util.concurrentSECONDS, MILLISECONDS, MINUTES, toMillis, toNanosThreadLocalRandomjava.util.concurrentcurrent, nextInt, nextLong, nextBoolean

## **14. Hogyan olvass egy JavaDocs metódusleírást?**

Vegyük példának a következő metódust:

```
E poll(long timeout, TimeUnit unit)
    throws InterruptedException
```

A metódus szignatúrájából már tudjuk, hogy:

- két paramétert kell átadni;
- a visszatérési érték a sor elemtípusával egyezik meg;
- kezelni vagy továbbadni kell az `InterruptedException`-t.

A részletes leírásban ezt az öt dolgot keresd:

| JavaDocs rész       | Mit tudsz meg belőle?                                 |
| ------------------- | ----------------------------------------------------- |
| Method Summary      | Milyen metódusok érhetők el?                          |
| Constructor Summary | Hogyan hozható létre az objektum?                     |
| Parameters          | Mit kell átadni?                                      |
| Returns             | Mit ad vissza, ha sikeres vagy sikertelen?            |
| Throws              | Milyen kivételeket kell kezelni?                      |
| Részletes leírás    | Blokkolás, atomicitás, szálbiztonság, egyéb garanciák |

A `poll()` esetében például a `Returns` részből derül ki, hogy időkorlát lejártakor `null` értéket kapunk.

### **Gyors keresés vizsga közben**

A JavaDocs keresőjében először az osztálynévre keress rá. Ezután az oldalon a `Ctrl + F` segítségével keresd meg a megfelelő metódust.

Ha például arra vagy kíváncsi, hogyan lehet csökkenő prioritási sorrendet kialakítani, a `Comparator` osztályban keresd a `reversed()` metódust.

## **15. Fordítás és futtatás**

Ha minden Java-fájl ugyanabban a mappában van, nincs package deklaráció, és a JDK elérhető a PATH-on:

```
javac *.java
java Main
```

Ha a forrásfájlok külön `src` mappában vannak, a lefordított fájlokat pedig az `out` mappába szeretnéd tenni:

```
javac -d out src/*.java
java -cp out Main
```

Package használatakor a Main teljes nevét kell megadni. A fordítási parancsot a tényleges mappaszerkezethez kell igazítani.

### **Windows és VS Code billentyűparancsok**

| Billentyűparancs   | Funkció                           |
| ------------------ | --------------------------------- |
| `Ctrl + P`         | Fájl gyors megnyitása             |
| `Ctrl + F`         | Keresés az aktuális fájlban       |
| `Ctrl + Shift + F` | Keresés a projektben              |
| `F2`               | Szimbólum átnevezése              |
| `F12`              | Ugrás a definícióhoz              |
| `Ctrl + Space`     | Kódkiegészítési javaslatok        |
| `Ctrl + .`         | Quick Fix, például hiányzó import |
| `Shift + Alt + F`  | Kód formázása                     |
| `Ctrl + Shift + M` | Problems panel                    |
| `Ctrl + Shift + P` | Command Palette                   |

A Java-specifikus funkciókhoz megfelelő Java-bővítmény szükséges, amennyiben a vizsgakörnyezet engedélyezi.

# **Beadás előtti hibakeresés**

## **16. A 15 legveszélyesebb ZH-hiba**

| #   | Hibás megoldás                                    | Helyes megközelítés                     |
| --- | ------------------------------------------------- | --------------------------------------- |
| 1.  | `thread.run()` szálindítás helyett                | `thread.start()`                        |
| 2.  | `submit()` után rögtön `get()` minden iterációban | Külön beadási és várakozási ciklus      |
| 3.  | Közös `count++` védelem nélkül                    | AtomicInteger vagy közös zár            |
| 4.  | `atomic.set(atomic.get() + 1)`                    | `incrementAndGet()`                     |
| 5.  | Külön `get()` és `set()` foglaláskor              | CAS                                     |
| 6.  | Különböző lockok ugyanahhoz az adathoz            | Közös zárolási szabály                  |
| 7.  | `sleep()` feleslegesen a kritikus szakaszban      | Vidd ki a zárból, ha a logika engedi    |
| 8.  | `take()` külső monitor birtokában                 | Kerüld a felesleges zárolást            |
| 9.  | Ellentétes zárolási sorrend                       | Egységes sorrend                        |
| 10. | Túl kicsi thread pool                             | Függőségek alapján méretezd             |
| 11. | `if` a `wait()` vagy `await()` körül              | `while`                                 |
| 12. | `unlock()` finally nélkül                         | `try-finally`                           |
| 13. | InterruptedException figyelmen kívül hagyása      | Kilépés és megfelelő megszakításkezelés |
| 14. | `shutdown()` megszakításig futó feladatnál        | Megszakításalapú leállítás              |
| 15. | Folyamatos feltétel-ellenőrzés                    | Blokkoló várakozás                      |

## **17. Interaktív hibakereső**

Ha a ZH-n a programod nem működik megfelelően, az alábbi tünetekből indulhatsz ki.

## **Mi a program tünete?**

A program megakad, nem halad tovább.

Hibásak a számlálók vagy az eredmények.

Minden feladat késznek tűnik, de a program nem áll le.

A feladatok látszólag egymás után futnak.

Futás közben kivétel keletkezik.

**Ezeket ellenőrizd:**

**Túl kicsi thread pool**

Ellenőrizd, hogy minden szükséges szereplő el tud-e indulni.

**Hiányzó válaszjelzés**

Minden put(), take(), wait() és get() művelethez keresd meg a feloldó műveletet.

**Deadlock**

Ellenőrizd a beágyazott zárak sorrendjét és a zár birtokában történő várakozásokat.

**Végtelen feladat megvárása**

Ne hívd meg a folyamatos worker Future.get() metódusát a megszakítás előtt.

## **18. Végső ellenőrzőlista**

## **Beadásra kész?**

0/16

Minden osztály és kötelező metódus elkészült.

A program fordítási hiba nélkül lefordul.

Minden szereplő megfelelően elindul.

A közös állapot szálbiztos.

Az összetett műveletek megfelelően atomiak.

A kritikus szakaszok nem szükségtelenül nagyok.

Nincs tevékeny várakozás.

Minden kéréshez megfelelő válaszcsatorna tartozik.

A prioritási sorrend megfelelő irányú.

Nincs körkörös várakozási függőség.

A thread pool mérete elegendő.

Minden szükséges feladatot beadok a get() hívások előtt.

A megszakításokat megfelelően kezelem.

Az erőforrások felszabadulnak.

A program szabályosan leáll.

A végső számlálók és eredmények helyesek.

Ellenőrzőlista visszaállítása

# **Összesített elméleti mini ZH**

Ezúttal nem egyetlen témakörből, hanem a teljes eddig tanult anyagból válogattam kérdéseket.

## **Konkurens programozás – 15 kérdés**

0/15

**1. Mennyi lesz garantáltan a count értéke, ha két szál 1000-szer meghívja ezt a metódust, majd mindkettőt megvárjuk?**

AtomicInteger count = new AtomicInteger(0);\
\
void increment() {\
&#x20;   count.set(count.get() + 1);\
}

2000

1000

Nem garantált a 2000-es érték

0



**2. Két különböző szál azonos osztály két különböző példányának synchronized példánymetódusát hívja. Futhatnak egyszerre?**

Igen

Nem

Csak static metódus esetén

Csak cached thread poolban



**3. Melyik művelet engedi el a hozzá tartozó monitort várakozás közben?**

Thread.sleep()

Future.get()

Object.wait()

Thread.join() minden birtokolt monitor esetén



**4. Egy háromszálas fixed poolban három végtelenül működő worker fut. Beadunk egy további feladatot. Mi történik?**

Új worker jön létre.

A negyedik feladat várakozik, amíg fel nem szabadul egy worker.

Automatikusan megszakítják az első workert.

A negyedik feladat a Main szálon fut.



**5. Mi lesz a Future.get() eredménye egy sikeres submit(Runnable) esetében?**

true

A Thread objektum

null

0



**6. Mi történik, ha a Future.get(timeout, unit) várakozási ideje lejár?**

A feladat automatikusan törlődik.

TimeoutException keletkezik, de a feladat tovább futhat.

null értékkel tér vissza.

Az executor leáll.



**7. Mi a PriorityBlockingQueue<>(5) konstruktorban az 5?**

A maximális elemszám

Az első elem prioritása

A szálak száma

A kezdeti kapacitás



**8. Miért szükséges while ciklus a Condition.await() körül?**

Mert a feltétel felébredéskor nem feltétlenül teljesül.

Mert különben nem fordul le.

Mert a while automatikusan zárol.

Mert az await() nem blokkol.



**9. Melyik megoldás biztosítja atomikusan, hogy egy hiányzó kulcshoz csak egyszer szúrjunk be értéket ConcurrentHashMapben?**

get(), majd put()

containsKey(), majd put()

putIfAbsent()

size(), majd put()



**10. Melyik metódus kezdeményezi a futó executor-feladatok megszakítását?**

shutdown()

awaitTermination()

isTerminated()

shutdownNow()



**11. Mit ad vissza a következő kód?**

AtomicInteger x = new AtomicInteger(5);\
int a = x.getAndIncrement();\
int b = x.addAndGet(3);

a = 5, b = 9

a = 6, b = 9

a = 5, b = 8

a = 6, b = 8



**12. Melyik megoldás használható egy erőforrás azonnali, várakozás nélküli lefoglalására explicit zárral?**

lock()

tryLock()

await()

lockInterruptibly()



**13. Mi a következő kód problémája?**

while (!Thread.currentThread().isInterrupted()) {\
&#x20;   try {\
&#x20;       queue.take();\
&#x20;   } catch (InterruptedException e) { }\
}

A take() nem megszakítható.

A while nem használható Runnable osztályban.

A megszakítás elveszik, ezért a ciklus folytatódhat.

Nincs probléma.



**14. Öt szál vár ugyanazon üres BlockingQueue take() műveletében. Egyetlen Boolean.TRUE értéket helyezünk a sorba. Hány szál folytathatja emiatt a működését?**

Mind az öt

Egy

Kettő

Egyik sem



**15. Mi történik, ha egy ReentrantLock objektumot az egyik szál synchronized(lock), a másik lock.lock() segítségével zárol?**

Garantáltan kizárják egymást.

Fordítási hiba keletkezik.

A második szál automatikusan megszakad.

A két különböző zárolási mechanizmus miatt egyszerre is beléphetnek.



Mini ZH javításaÚjrakezdés

A leckében szereplő kódsablonok oktatási minták, nem egyetlen kész program részei. Ezeket külön nem fordítottam le és nem futtattam.

# **A 3. fázis vége**

# **14/14 lecke áttekintve**

1\. Thread, Runnable, Callable

2\. Megosztott állapot és race condition

3\. Synchronized metódusok és blokkok

4\. Atomic típusok

5\. Deadlock és zárolási sorrend

6\. ExecutorService és thread pool

7\. Future és feladatkoordináció

8\. BlockingQueue és producer-consumer

9\. PriorityBlockingQueue és Comparator

10\. Wait, notify, notifyAll

11\. Lock, ReentrantLock és Condition

12\. Szálbiztos kollekciók

13\. Programarchitektúra és leállítás

14\. ZH-megoldási stratégia és JavaDocs

Az összes tananyagot áttekintettük. A tényleges tudásszintet még a gyakorlati feladatokkal kell ellenőriznünk.

# **Következő: 4. fázis – Közös próbavizsga**

Az eredeti felkészülési terv szerint most következik a próbavizsga, amelyet az általad küldött feladatsor alapján közösen oldunk meg.

Ennek során:

1. Te értelmezed a feladatleírást.
2. Te tervezed meg az osztályokat és a kommunikációt.
3. Ellenőrzöm a tervedet.
4. Egyenként implementálod az osztályokat.
5. Javítom a hibáidat, és elmagyarázom a szükséges módosításokat.
6. Végül ellenőrizzük és lehetőség szerint teszteljük a teljes programot.

Nem adom meg előre a teljes megoldást, hiszen most már az a cél, hogy önállóan is meg tudj oldani egy hasonló vizsgafeladatot.

**Küldd el a minta ZH feladatleírását, és kezdjük el a 4. fázist.**