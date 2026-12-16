# **Konkurens programozás – ZH-felkészítés**

A felkészülés során arra fogunk koncentrálni, hogy a ZH-n egy ismeretlen feladatleírás alapján önállóan fel tudd építeni a konkurens Java-programot, ne csak a korábbi beadandó kódját tudd reprodukálni.

A megadott négy fázis szerint haladunk:

**1. Gyors áttekintés – jelenlegi fázis**

Minden vizsgatémakör rövid bemutatása, kódpéldákkal és választási szempontokkal.

**2. A korábbi PetShop beadandó**

Architektúra, osztályok, szálak kommunikációja, szinkronizáció, indítás és leállítás.

**3. Részletes, interaktív tanulás**

Témakörönként magyarázat, helyes és hibás példák, gyakorlófeladatok, tudásellenőrzés.

**4. Minta ZH közös megoldása**

Feladatelemzés, tervezés, implementáció és hibakeresés, amikor elküldöd a minta ZH-t.

## **0. A korábbi beadandó visszakeresése**

A november 23–24-i PetShop beadandónkkal kapcsolatos korábbi beszélgetésekből sikerült visszakeresnem a feladat követelményeinek jelentős részét, az architektúrát és több fontos implementációs döntésünket.

### **A visszakeresett osztályok**

| Osztály           | Feladata                                                                     |
| ----------------- | ---------------------------------------------------------------------------- |
| `Pet`             | Absztrakt, `Runnable` állat, amelynek időközönként változik az állapota      |
| `CornSnake`       | Gabonasikló                                                                  |
| `ChineseHamster`  | Kínai hörcsög                                                                |
| `GuineaPig`       | Tengerimalac                                                                 |
| `SenegalParrot`   | Szenegáli papagáj                                                            |
| `TurkishAngora`   | Török angóramacska                                                           |
| `PetShop`         | Közös erőforrások, állatok, látogatók, bevétel és fizetési kérelmek kezelése |
| `CheckoutRequest` | A vásárló szülő és a megvásárolandó állat összekapcsolása                    |
| `Cashier`         | A fizetési kérelmek feldolgozása külön szálon                                |
| `Parent`          | A gyermekek által kiválasztott állatok összegyűjtése és kifizetése           |
| `Child`           | Állat kiválasztása, kommunikáció a szülővel                                  |
| `Main`            | Inicializálás, szálak indítása és leállítása                                 |

### **A beadandó architektúrája**

Egyszerűsített kommunikációs modell egy család és egy pénztáros esetében.

A beadandóban a következő konkurens programozási eszközöket használtuk:

| Eszköz                  | Felhasználás                                          |
| ----------------------- | ----------------------------------------------------- |
| `Runnable`              | Önállóan működő szereplők                             |
| `ExecutorService`       | Feladatok párhuzamos futtatása                        |
| `AtomicInteger`         | Látogatók számának nyilvántartása                     |
| `synchronized`          | Állat kiválasztása és bevétel módosítása              |
| `ConcurrentLinkedQueue` | Az üzlet állatainak tárolása                          |
| `BlockingQueue`         | Szálak közötti kommunikáció                           |
| `Future<?>`             | A vásárlói feladatok befejezésének megvárása          |
| `InterruptedException`  | Blokkoló szálak szabályos leállítása                  |
| `shutdownNow()`         | A még működő feladatok megszakításának kezdeményezése |
| `awaitTermination()`    | Az executor leállásának megvárása                     |

Fontos korábbi döntésünk volt, hogy nem használunk `volatile`-t vagy `CountDownLatch`-et, hanem a tanult eszközökkel, elsősorban `BlockingQueue`-kkal oldjuk meg a kommunikációt.

Az eredeti beszélgetés teljes, szó szerinti tartalmát és az összes végleges Java-forrásfájlt nem sikerült visszanyernem. Az architektúrát és a fontos döntéseket viszont igen. A második fázisban ezért egyértelműen megkülönböztetem majd a visszakeresett implementációt az esetleges rekonstrukcióktól és fejlesztési javaslatoktól.

# **1. FÁZIS – A teljes tananyag gyors áttekintése**

A legfontosabb cél most az, hogy minden eszközről tudd, **milyen problémát old meg, és milyen feladatleírás esetén érdemes rá gondolnod.**

## **I. prioritás – Szinte biztos ZH-témakörök**

## **1. Szálak létrehozása – Thread, Runnable**

A `Thread` egy végrehajtási szálat reprezentál. A `Runnable` ezzel szemben azt a feladatot írja le, amelyet egy szálnak végre kell hajtania.

### **Hagyományos szálindítás háromféleképpen**

**A) A Thread osztály leszármaztatása**

```
class Worker extends Thread {
    @Override
    public void run() {
        System.out.println("Dolgozom");
    }
}
```

```
Worker worker = new Worker();
worker.start();
worker.join();
```

**B) Runnable interfész implementálása**

```
class Worker implements Runnable {
    @Override
    public void run() {
        System.out.println("Dolgozom");
    }
}
```

```
Thread thread = new Thread(new Worker());
thread.start();
thread.join();
```

**C) Lambda kifejezéssel**

```
Thread thread = new Thread(() -> {
    System.out.println("Dolgozom");
});

thread.start();
thread.join();
```

A `join()` megvárja a szál befejeződését, és dobhat `InterruptedException`-t.

### **start() és run() különbsége**

**thread.start()**

Új szál indul, a két szál egymástól függetlenül haladhat.

**thread.run()**

Közönséges metódushívás történik, nem indul új szál.

**ZH-csapda:** ha több szálat akarsz párhuzamosan futtatni, először mindegyiket indítsd el, és csak utána hívd meg a `join()` metódusokat.

## **2. Közös erőforrások és race condition**

A konkurens programozás legfontosabb problémái akkor jelentkeznek, amikor több szál ugyanazt a módosítható adatot éri el.

```
class Counter {
    private int count = 0;

    public void increment() {
        count++;
    }
}
```

A `count++` valójában három műveletből áll:

1. Az érték kiolvasása.
2. Az érték növelése.
3. Az új érték visszaírása.

Ha két szál egyszerre hajtja végre, elveszhet az egyik növelés.

**Race condition – interaktív példa**

7/7. lépés

A szál lokális értéke

# **1**

B szál lokális értéke

# **1**

Közös count

# **1**

**B szál visszaírja az értéket**\
A helyes eredmény 2 lenne, de az egyik növelés elveszett.

&#x20;ÚjrakezdésElőzőKövetkező&#x20;

### **Alapfogalmak**

| Fogalom          | Jelentés                                                                |
| ---------------- | ----------------------------------------------------------------------- |
| Race condition   | A helyesség a szálak végrehajtási sorrendjétől függ                     |
| Critical section | Az a kódrész, amelynek végrehajtását védeni kell                        |
| Atomicity        | A művelet kívülről oszthatatlanként viselkedik                          |
| Visibility       | Az egyik szál módosításai láthatóvá válnak a másik számára              |
| Mutual exclusion | Kölcsönös kizárás: egyszerre csak egy szál birtokolhatja az adott zárat |
| Consistency      | Az adatok közötti szükséges összefüggések megmaradnak                   |
| Thread safety    | Több szál használata mellett is helyesen működik a kód                  |

**ZH-csapda:** az, hogy egy szálbiztonsági hiba öt futtatás során sem jelentkezik, nem bizonyítja, hogy a program helyes.

## **3. Synchronized metódusok és blokkok**

A `synchronized` segítségével megakadályozható, hogy több szál egyszerre hajtsa végre ugyanazzal a zárral védett kritikus szakaszokat.

### **Szinkronizált metódus**

```
class Counter {
    private int count = 0;

    public synchronized void increment() {
        count++;
    }

    public synchronized int getCount() {
        return count;
    }
}
```

A zárolt objektum itt a `this`, vagyis az aktuális `Counter` példány.

### **Szinkronizált blokk**

```
class Counter {
    private final Object lock = new Object();
    private int count = 0;

    public void increment() {
        synchronized (lock) {
            count++;
        }
    }

    public int getCount() {
        synchronized (lock) {
            return count;
        }
    }
}
```

Itt saját zárat hoztunk létre, amelyet mindkét metódus használ.

### **Melyik objektumot zároljuk?**

| Megoldás                            | Zárolt objektum                     |
| ----------------------------------- | ----------------------------------- |
| `synchronized void method()`        | `this`                              |
| `synchronized(this)`                | `this`                              |
| `static synchronized void method()` | Az osztály `Class` objektuma        |
| `synchronized(MyClass.class)`       | `MyClass.class`                     |
| `synchronized(lock)`                | A `lock` által hivatkozott objektum |

**Két synchronized blokk csak akkor zárja ki egymást, ha ugyanazt az objektumot zárolják.**

### **Két szál ugyanazzal a zárral**

Az A szál elengedi a zárat, ezután a B szál megszerezheti.

### **Fontos pontosítás a jegyzetedhez**

A `synchronized` nemcsak kölcsönös kizárást, hanem **memórialáthatósági garanciát is biztosít**. Ha az egyik szál elenged egy zárat, a másik pedig később megszerzi ugyanazt a zárat, akkor az előbbi műveleteinek láthatósága garantált a Java Memory Model szabályai szerint.&#x20;

[image](https://www.google.com/s2/favicons?domain=https://docs.oracle.com\&sz=32)

Oracle Docs+1



### **Túl nagy synchronized blokk**

Nem ideális:

```
public synchronized void process() throws InterruptedException {
    Thread.sleep(2000);
    income += 5000;
}
```

Jobb, amennyiben a várakozás független a bevételtől:

```
public void process() throws InterruptedException {
    Thread.sleep(2000);

    synchronized (this) {
        income += 5000;
    }
}
```

**ZH-csapda:** a `Thread.sleep()` nem engedi el a birtokolt zárakat. Csak azt a kódrészt zárold, amelynek valóban együtt kell végrehajtódnia.

## **4. Atomic típusok**

Az atomic típusok egyszerű megosztott változók szálbiztos kezelésére használhatók, explicit `synchronized` blokkok nélkül.

```
import java.util.concurrent.atomic.*;
```

| Típus                | Tipikus felhasználás             |
| -------------------- | -------------------------------- |
| `AtomicInteger`      | Számláló                         |
| `AtomicLong`         | Nagy számláló                    |
| `AtomicBoolean`      | Állapotjelző, egyszeri művelet   |
| `AtomicReference<T>` | Objektumreferencia atomi cseréje |

### **Közös számláló**

```
AtomicInteger visitors = new AtomicInteger(0);

visitors.incrementAndGet();
visitors.decrementAndGet();

System.out.println(visitors.get());
```

Pontosan ezt az elvet használtuk a PetShop látogatóinak számlálásánál.

### **Legfontosabb metódusok**

| Metódus               | Művelet               | Visszatérési érték |
| --------------------- | --------------------- | ------------------ |
| `get()`               | Kiolvasás             | Aktuális érték     |
| `set(x)`              | Beállítás             | `void`             |
| `incrementAndGet()`   | Növelés               | Új érték           |
| `getAndIncrement()`   | Növelés               | Régi érték         |
| `decrementAndGet()`   | Csökkentés            | Új érték           |
| `addAndGet(x)`        | Hozzáadás             | Új érték           |
| `getAndSet(x)`        | Értékcsere            | Régi érték         |
| `compareAndSet(a, b)` | Feltételes értékcsere | Sikeresség         |

### **Csak egyszer végrehajtható művelet**

```
AtomicBoolean selected = new AtomicBoolean(false);

public boolean select() {
    return selected.compareAndSet(false, true);
}
```

A `compareAndSet(false, true)` egyetlen atomi műveletben ellenőrzi és módosítja az értéket. Ha egyszerre többen próbálkoznak, és senki nem állítja vissza `false`-ra, csak egy járhat sikerrel.

Ez például alternatívája lehetne a Pet osztályunk korábbi szinkronizált `select()` metódusának.

### **Mikor nem elég az AtomicInteger?**

```
if (balance.get() >= 5000) {
    balance.addAndGet(-5000);
}
```

Ez így hibás lehet, mert a feltétel ellenőrzése és a módosítás két külön művelet.

**ZH-csapda:** attól, hogy minden egyes metódushívás atomi, a metódushívások sorozata még nem feltétlenül atomi.

## **5. Deadlock – holtpont**

Deadlock akkor alakul ki, amikor a szálak egymásra várnak, és egyikük sem tud továbbhaladni.

```
public void method1() {
    synchronized (a) {
        synchronized (b) {
            // Művelet
        }
    }
}

public void method2() {
    synchronized (b) {
        synchronized (a) {
            // Művelet
        }
    }
}
```

Egyik szál sem tud továbbhaladni.

A megoldás ebben az esetben az egységes zárolási sorrend:

```
public void method2() {
    synchronized (a) {
        synchronized (b) {
            // Művelet
        }
    }
}
```

Most mindkét metódus először `a`-t, majd `b`-t zárolja.

| Fogalom    | Jelentés                                                  |
| ---------- | --------------------------------------------------------- |
| Blocking   | Egy szál valamire vár, később továbbhaladhat              |
| Deadlock   | A szálak közötti függőség megakadályozza a továbbhaladást |
| Starvation | Egy szál tartósan nem jut a szükséges erőforráshoz        |
| Livelock   | A szálak aktívan működnek, de nem érnek el előrehaladást  |

**ZH-csapda:** holtpont nemcsak két `synchronized` blokk miatt keletkezhet, hanem `Future.get()`, `BlockingQueue.take()` vagy rosszul megválasztott thread pool miatt is.

## **6. ExecutorService és thread pool**

Az `ExecutorService` segítségével nem szükséges minden feladathoz manuálisan szálat létrehozni. Az executor kezeli a feladatokat futtató szálakat.

### **Hagyományos megoldás átalakítása**

**Hagyományos megoldás**

```
Runnable task = () -> System.out.println("Munka");

Thread t1 = new Thread(task);
Thread t2 = new Thread(task);

t1.start();
t2.start();

t1.join();
t2.join();
```

**ExecutorService megoldás**

```
import java.util.concurrent.*;

Runnable task = () -> System.out.println("Munka");

ExecutorService executor = Executors.newFixedThreadPool(2);

executor.execute(task);
executor.execute(task);

executor.shutdown();
executor.awaitTermination(10, TimeUnit.SECONDS);
```

A `Runnable` implementációját nem szükséges megváltoztatni. Elsősorban az indítás és a leállítás változik. A példában az `awaitTermination()` legfeljebb 10 másodpercig vár.

### **Fixed és cached thread pool**

**Fixed thread pool**

Hat feladat, két worker szál. A többi feladat sorban várakozik.

**Cached thread pool**

Lehetséges állapot, ha hat feladat egyszerre igényel szálat. A pool szükség esetén új szálakat hoz létre.

| Tulajdonság              | Fixed                                  | Cached                  |
| ------------------------ | -------------------------------------- | ----------------------- |
| Létrehozás               | `newFixedThreadPool(n)`                | `newCachedThreadPool()` |
| Worker szálak száma      | Legfeljebb n                           | Igény szerint növekszik |
| Szálak újrafelhasználása | Igen                                   | Igen                    |
| Ha minden worker foglalt | Feladat várakozik                      | Új szálat hozhat létre  |
| Fő veszély               | Blokkoló feladatok elfoglalják a poolt | Túl sok szál keletkezik |

A cached pool újrafelhasználja a rendelkezésre álló szálakat, tehát nem hoz létre minden feladathoz feltétlenül újat.&#x20;

[image](https://www.google.com/s2/favicons?domain=https://docs.oracle.com\&sz=32)

Oracle Docs+1



### **ExecutorService legfontosabb metódusai**

| Metódus                     | Jelentés                                                                             |
| --------------------------- | ------------------------------------------------------------------------------------ |
| `execute(task)`             | Feladat beadása                                                                      |
| `submit(task)`              | Feladat beadása és `Future` visszaadása                                              |
| `shutdown()`                | Nem fogad új feladatot, a korábbiakat befejezheti                                    |
| `shutdownNow()`             | Megpróbálja megszakítani a futó feladatokat, és visszaadja a még el nem indítottakat |
| `awaitTermination(t, unit)` | A leállás megvárása megadott időkorlátig                                             |
| `isShutdown()`              | Elindult-e a leállítás                                                               |
| `isTerminated()`            | Leállítás után minden feladat befejeződött-e                                         |

### **Thread starvation deadlock**

Képzeld el, hogy egy kétszálas fixed poolba a következő sorrendben adunk be feladatokat:

**Worker 1**\
Parent

Gyermekre vár

**Worker 2**\
Cashier

Kérésre vár

Executor várakozási sora

Child 1

Child 2

Nincs szabad worker a gyermekek futtatására.

A gyermekek nem tudnak elindulni, ezért a szülő sem haladhat tovább, a pénztáros pedig nem kap fizetési kérést.

**ZH-csapda:** a thread pool méretét nemcsak a processzormagok száma alapján kell megválasztani. Figyelembe kell venni a feladatok közötti függőségeket is.

## **7. Callable és Future**

A `Runnable` olyan feladatot reprezentál, amely nem ad vissza eredményt. A `Callable<T>` olyan feladatot, amely `T` típusú eredményt adhat vissza.

```
import java.util.concurrent.*;

ExecutorService executor = Executors.newFixedThreadPool(2);

Callable<Integer> task = () -> 5 * 5;

Future<Integer> future = executor.submit(task);

int result = future.get();

System.out.println(result); // 25

executor.shutdown();
```

A `Future` egy feladat később elérhető eredményét és végrehajtási állapotát reprezentálja.

| Tulajdonság                    | Runnable    | Callable        |
| ------------------------------ | ----------- | --------------- |
| Metódus                        | `run()`     | `call()`        |
| Visszatérési érték             | `void`      | Generikus típus |
| Checked exception deklarálható | Nem         | Igen            |
| `submit()` eredménye           | `Future<?>` | `Future<T>`     |

A `Future<?>` típus nem azt jelenti, hogy a future haszontalan. Egy eredmény nélküli `Runnable` befejeződésének megvárására is tökéletesen alkalmas.

### **Fontos Future metódusok**

| Metódus              | Jelentés                                                         |
| -------------------- | ---------------------------------------------------------------- |
| `get()`              | Megvárja és visszaadja az eredményt                              |
| `get(timeout, unit)` | Időkorlátos várakozás                                            |
| `isDone()`           | A feladat befejeződött, hibával végződött vagy törölték          |
| `isCancelled()`      | A feladatot törölték-e                                           |
| `cancel(true)`       | Megpróbálja törölni, futás esetén megszakítást is kezdeményezhet |

A `get()` többek között `InterruptedException`, `ExecutionException` vagy törlés esetén `CancellationException` kivételt eredményezhet.

### **Tipikus párhuzamosítási hiba**

```
// Nem ideális
for (Callable<Integer> task : tasks) {
    Future<Integer> f = executor.submit(task);
    System.out.println(f.get());
}
```

Így minden feladat befejeződését megvárjuk, mielőtt beadnánk a következőt.

Helyesen:

```
List<Future<Integer>> futures = new ArrayList<>();

for (Callable<Integer> task : tasks) {
    futures.add(executor.submit(task));
}

for (Future<Integer> f : futures) {
    System.out.println(f.get());
}
```

Azonos hosszúságú feladatok szemléltetése, elegendő worker szál esetén.

**ZH-csapda:** a `Future.get()` egy konkrét feladatot vár meg, az `awaitTermination()` pedig az egész executor leállását.

## **8. BlockingQueue**

Ez az egyik legfontosabb vizsgatémaköröd.

A `BlockingQueue` olyan szálbiztos sor, amely lehetővé teszi, hogy az egyik szál adatot küldjön a másiknak, a másik pedig szükség esetén blokkolva várjon az adatra.

### **Producer-consumer pattern**

```
import java.util.concurrent.*;

BlockingQueue<String> queue = new LinkedBlockingQueue<>();
```

Producer szál:

```
queue.put("Első feladat");
```

Consumer szál:

```
String task = queue.take();
System.out.println(task);
```

Ha a sor üres, a `take()` nem tér vissza azonnal. Megvárja, amíg lesz elérhető elem, vagy a szálat megszakítják.

### **Metódusok összehasonlítása**

| Metódus    | Blokkol?           | Üres vagy tele sor esetén           |
| ---------- | ------------------ | ----------------------------------- |
| `put(e)`   | Igen, ha szükséges | Megvárja a szabad helyet            |
| `take()`   | Igen, ha szükséges | Megvárja az elemet                  |
| `add(e)`   | Nem                | Tele: `IllegalStateException`       |
| `offer(e)` | Nem                | Tele: `false`                       |
| `poll()`   | Nem                | Üres: `null`                        |
| `remove()` | Nem                | Üres: `NoSuchElementException`      |
| `peek()`   | Nem                | Üres: `null`, nem távolít el elemet |

Az `offer()` és `poll()` metódusoknak vannak időkorlátos, várakozó változatai is. A `put()` és `take()` megszakítható műveletek, ezért `InterruptedException`-t kezelni kell.&#x20;

[image](https://www.google.com/s2/favicons?domain=https://docs.oracle.com\&sz=32)

Oracle Docs



### **Melyik implementációt válaszd?**

| Implementáció           | Tulajdonság                                                |
| ----------------------- | ---------------------------------------------------------- |
| `LinkedBlockingQueue`   | FIFO, opcionálisan korlátozott kapacitás                   |
| `ArrayBlockingQueue`    | FIFO, kötelezően megadott fix kapacitás                    |
| `PriorityBlockingQueue` | Prioritás szerinti kivétel, kapacitás alapján nem blokkoló |

```
BlockingQueue<String> q1 = new LinkedBlockingQueue<>();

BlockingQueue<String> q2 = new ArrayBlockingQueue<>(10);
```

**ZH-csapda:**

```
while (queue.isEmpty()) {
    // Várakozás
}

String item = queue.poll();
```

Helyette:

```
String item = queue.take();
```

Nem kell külön ellenőrizned, hogy üres-e a sor. A `take()` ezt szálbiztosan kezeli.

## **9. PriorityBlockingQueue**

Hasonló a `BlockingQueue`-hoz, de nem feltétlenül a legkorábban behelyezett elemet adja vissza, hanem a rendezés szerinti elsőt.

```
import java.util.concurrent.*;

BlockingQueue<Integer> queue = new PriorityBlockingQueue<>();

queue.put(8);
queue.put(2);
queue.put(5);

System.out.println(queue.take()); // 2
System.out.println(queue.take()); // 5
System.out.println(queue.take()); // 8
```

### **Saját prioritással**

```
import java.util.Comparator;
import java.util.concurrent.*;

record Task(String name, int priority) {}

BlockingQueue<Task> queue = new PriorityBlockingQueue<>(
    10,
    Comparator.comparingInt(Task::priority)
);
```

A `10` itt kezdeti kapacitás, **nem maximális kapacitás**. A kisebb `priority` érték kerül előre. A `reversed()` segítségével megfordítható a sorrend.

**FIFO és prioritásos sor összehasonlítása**

PriorityBlockingQueueFIFO

Várakozó feladatok – a szám a prioritást jelzi

A sor üres.

Feldolgozás sorrendje

**B** (1)

**D** (2)

**A** (3)

**C** (5)

&#x20;Újrakezdéstake()

Természetes rendezéshez `Comparable`, egyedi rendezéshez `Comparator` használható.

**ZH-csapda:** a `PriorityBlockingQueue` azonos prioritású elemeinél nem garantálja a FIFO sorrendet, és az iterálás sorrendje sem feltétlenül egyezik meg a kivétel sorrendjével. A prioritás az éppen sorban álló elemekre vonatkozik.&#x20;

[image](https://www.google.com/s2/favicons?domain=https://docs.oracle.com\&sz=32)

Oracle Docs



## **II. prioritás – Valószínűleg lesz vagy használható**

## **10. wait(), notify(), notifyAll()**

Akkor használjuk őket, ha egy szálnak addig kell várakoznia, amíg egy közös objektummal kapcsolatos feltétel teljesül.

Például egy szál nem haladhat tovább, amíg egy másik szál nem jelzi, hogy az előkészítés befejeződött.

```
class SharedResource {
    private boolean ready = false;

    public synchronized void waitUntilReady()
            throws InterruptedException {

        while (!ready) {
            wait();
        }
    }

    public synchronized void makeReady() {
        ready = true;
        notifyAll();
    }
}
```

### **A működés menete**

Nagyon fontos különbségek:

| `wait()`                                                     | `Thread.sleep()`            |
| ------------------------------------------------------------ | --------------------------- |
| Elengedi annak az objektumnak a monitorát, amelyen meghívták | Nem engedi el a zárakat     |
| Értesítéssel is felébreszthető                               | `notify()` nem ébreszti fel |
| Birtokolni kell a megfelelő monitort                         | Nem szükséges monitor       |
| Feltételre várakozás                                         | Időzített várakozás         |

A `notify()` egy várakozó szálat választ ki, a `notifyAll()` pedig az adott objektum monitorán várakozó összes szálat értesíti. Ettől még újra meg kell szerezniük a zárat.

### **Miért while és nem if?**

```
while (!ready) {
    wait();
}
```

A felébresztés nem bizonyítja, hogy a feltétel teljesül. Lehet, hogy egy másik szál közben megváltoztatta az állapotot, vagy indokolatlan felébredés (*spurious wakeup*) történt.

**ZH-csapda:** a `wait()` és `notifyAll()` metódusokat ugyanazon objektumon kell meghívni, a megfelelő monitor birtokában. Enélkül `IllegalMonitorStateException` is keletkezhet.

Ha konkrét adatokat vagy feladatokat kell átadni szálak között, a `BlockingQueue` általában egyszerűbb megoldás.

## **11. Lock, ReentrantLock és Condition**

A `ReentrantLock` a `synchronized` rugalmasabb alternatívája. Lehetővé teszi például, hogy megpróbáljunk megszerezni egy zárat anélkül, hogy feltétlenül várnánk rá.

```
import java.util.concurrent.locks.*;

class Counter {
    private final Lock lock = new ReentrantLock();
    private int count = 0;

    public void increment() {
        lock.lock();

        try {
            count++;
        } finally {
            lock.unlock();
        }
    }
}
```

A `finally` akkor is elengedi a zárat, ha a kritikus szakaszban kivétel keletkezik.

| Metódus               | Jelentés                                  |
| --------------------- | ----------------------------------------- |
| `lock()`              | Zár megszerzése, szükség esetén várakozás |
| `unlock()`            | Zár elengedése                            |
| `tryLock()`           | Zár megszerzésének megpróbálása           |
| `lockInterruptibly()` | Megszakítható várakozás a zárra           |
| `newCondition()`      | Feltételváltozó létrehozása               |

### **Condition**

A `Condition` hasonló szerepet tölt be, mint a `wait()` és `notifyAll()`.

```
private final Lock lock = new ReentrantLock();
private final Condition readyCondition = lock.newCondition();
private boolean ready = false;
```

Várakozó oldal:

```
lock.lock();

try {
    while (!ready) {
        readyCondition.await();
    }
} finally {
    lock.unlock();
}
```

Értesítő oldal:

```
lock.lock();

try {
    ready = true;
    readyCondition.signalAll();
} finally {
    lock.unlock();
}
```

| Monitoros megoldás | Explicit lock megoldás |
| ------------------ | ---------------------- |
| `synchronized`     | `lock()` és `unlock()` |
| `wait()`           | `await()`              |
| `notify()`         | `signal()`             |
| `notifyAll()`      | `signalAll()`          |

A `Condition.await()` várakozás közben elengedi a hozzá tartozó zárat, majd a visszatérése előtt ismét megszerzi. Egy lockhoz több különböző `Condition` is tartozhat.&#x20;

[image](https://www.google.com/s2/favicons?domain=https://docs.oracle.com\&sz=32)

Oracle Docs+1



**ZH-csapda:** ha elegendő egy egyszerű `synchronized` blokk, általában felesleges explicit lockkal bonyolítani a megoldást.

## **12. Szálbiztos kollekciók**

Egy normál `ArrayList` vagy `HashMap` nem alkalmas védelem nélküli, konkurens módosításra.

### **Fontos kollekciók**

```
import java.util.*;
import java.util.concurrent.*;

List<String> list = Collections.synchronizedList(
    new ArrayList<>()
);

Map<String, Integer> map = Collections.synchronizedMap(
    new HashMap<>()
);

Map<String, Integer> concurrentMap =
    new ConcurrentHashMap<>();

Queue<String> queue = new ConcurrentLinkedQueue<>();
```

| Kollekció               | Mikor használjuk?                    |
| ----------------------- | ------------------------------------ |
| `synchronizedList`      | Megosztott lista                     |
| `synchronizedMap`       | Megosztott map                       |
| `ConcurrentHashMap`     | Konkurens kulcs-érték tárolás        |
| `ConcurrentLinkedQueue` | Nem blokkoló, szálbiztos FIFO sor    |
| `LinkedBlockingQueue`   | Blokkoló szálak közötti kommunikáció |
| `PriorityBlockingQueue` | Prioritásos kommunikáció             |

### **A thread-safe kollekció sem old meg mindent**

```
if (!queue.isEmpty()) {
    String item = queue.poll();
}
```

A két metódushívás között egy másik szál kiürítheti a sort.

Hasonló probléma:

```
if (!concurrentMap.containsKey("Anna")) {
    concurrentMap.put("Anna", 1);
}
```

Jobb:

```
concurrentMap.putIfAbsent("Anna", 1);
```

További hasznos műveletek:

| Metódus             | Feladat                        |
| ------------------- | ------------------------------ |
| `putIfAbsent()`     | Beszúrás, ha még nincs érték   |
| `computeIfAbsent()` | Hiányzó érték előállítása      |
| `compute()`         | Érték kiszámítása              |
| `merge()`           | Érték kombinálása a meglévővel |
| `replace()`         | Meglévő érték cseréje          |

Például szálbiztos számlálás `ConcurrentHashMap` esetén:

```
concurrentMap.merge("Anna", 1, Integer::sum);
```

### **Iterálás**

Szinkronizált lista esetén az iterálás idejére külön szinkronizáció szükséges:

```
synchronized (list) {
    for (String item : list) {
        System.out.println(item);
    }
}
```

A `ConcurrentHashMap` és a `ConcurrentLinkedQueue` iterátorai konkurens használatra alkalmasak, de nem garantálnak egyetlen időpillanatnak megfelelő, változatlan pillanatfelvételt.

**ZH-csapda:** a szálbiztos kollekció egyedi műveleteinek szálbiztossága nem garantálja több művelet együttes atomicitását.

## **III. prioritás – Kiegészítő, de fontos ismeretek**

## **13. Szálak megszakítása és szabályos leállítása**

Java-ban általában nem erőszakkal állítjuk le a szálakat, hanem jelezzük nekik, hogy fejezzék be a működésüket.

```
class Worker implements Runnable {

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                Thread.sleep(1000);
                System.out.println("Dolgozom");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
```

Leállítás:

```
Thread thread = new Thread(new Worker());

thread.start();

// Később:
thread.interrupt();
thread.join();
```

Executor esetén a `shutdownNow()` kezdeményezheti a futó worker szálak megszakítását.

A következő módszerek különösen fontosak, mert várakozás közben megszakíthatók:

- `Thread.sleep()`
- `Thread.join()`
- `BlockingQueue.take()` és `put()`
- `Future.get()`
- `Object.wait()`
- `Condition.await()`

### **Hibás megszakításkezelés**

```
while (true) {
    try {
        queue.take();
    } catch (InterruptedException e) {
        // Nem csinálunk semmit
    }
}
```

Ez a szál megszakítás után ismét folytatja a működését.

Helyette például:

```
while (!Thread.currentThread().isInterrupted()) {
    try {
        queue.take();
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        break;
    }
}
```

**ZH-csapda:** a `shutdownNow()` nem garantálja a futó feladatok azonnali leállítását. A feladatoknak együtt kell működniük a megszakítással.

## **14. Active waiting – tevékeny várakozás**

Tevékeny várakozás esetén a szál folyamatosan ellenőriz egy feltételt, ahelyett, hogy megfelelő módon blokkolna.

```
while (!finished.get()) {
    // Várakozás
}
```

Az `AtomicBoolean` itt biztosítja a megfelelő láthatóságot, de nem oldja meg a tevékeny várakozás problémáját.

Szemléltetés: blokkolás esetén a szálnak nem kell folyamatosan ellenőriznie a feltételt.

| Mire várunk?                        | Helyes megoldás        |
| ----------------------------------- | ---------------------- |
| Egy sorban elérhető elemre          | `BlockingQueue.take()` |
| Egy feladat eredményére             | `Future.get()`         |
| Egy szál befejeződésére             | `Thread.join()`        |
| Egy közös feltétel teljesülésére    | `wait()`               |
| Explicit lockhoz tartozó feltételre | `Condition.await()`    |
| Executor leállására                 | `awaitTermination()`   |

**ZH-csapda:** a polling ciklusba helyezett `Thread.sleep()` ugyan csökkentheti a CPU-terhelést, de nem helyettesíti a megfelelő blokkoló mechanizmust.

## **15. Java Memory Model – amit feltétlenül értened kell**

Nem szükséges a teljes Java Memory Model szabványt megtanulnod, de az alapelveket ismerned kell.

A *happens-before* kapcsolat azt határozza meg, hogy mely műveletek eredményeinek láthatósága garantált más műveletek számára.

Például:

```
class Example {
    private static int result;

    public static void main(String[] args)
            throws InterruptedException {

        Thread worker = new Thread(() -> result = 42);

        worker.start();
        worker.join();

        System.out.println(result); // Garantáltan 42
    }
}
```

A `join()` sikeres visszatérése garantálja a befejeződött szál műveleteinek megfelelő láthatóságát.

További fontos garanciák:

| Mechanizmus      | Láthatóság                                                       |
| ---------------- | ---------------------------------------------------------------- |
| `synchronized`   | Azonos monitor elengedése és későbbi megszerzése                 |
| Atomic változók  | Az adott atomi hozzáférések megfelelő memóriagaranciái           |
| `Thread.start()` | Az indítás előtti műveletek láthatók az új szálban               |
| `Thread.join()`  | A befejeződött szál műveletei láthatók                           |
| `Future.get()`   | A feladat műveleteinek láthatósága az eredmény megvárása után    |
| `BlockingQueue`  | Az elem átadását megelőző műveletek láthatósága a fogadó számára |

Ezeket a Java nyelvi szabvány és a konkurens programozási API memóriakonzisztencia-garanciái határozzák meg.&#x20;

[image](https://www.google.com/s2/favicons?domain=https://docs.oracle.com\&sz=32)

Oracle Docs+2



További két hasznos fogalom a *thread confinement*, amikor egy objektumot csak egyetlen szál használ, illetve az *immutability*, amikor egy objektum állapota a létrehozása után nem módosítható. Ezek csökkenthetik a szükséges szinkronizáció mennyiségét.

# **16. JavaDocs hatékony használata a ZH-n**

Mivel a kurzus pontos Java-verzióját nem sikerült megállapítanom, az áttekintéshez a Java 21 hivatalos dokumentációját használom. A bemutatott alapvető konkurens programozási eszközök régebbi Java-verziókban is elérhetők; a `record` viszont Java 16-tól használható.

**Kiindulópont:** [Java 21 API Documentation](https://docs.oracle.com/en/java/javase/21/docs/api/index.html?utm_source=chatgpt.com)

## **Hogyan keresnék a helyedben?**

Tegyük fel, hogy a feladatban ez szerepel:

*„A pénztáros addig várakozik, amíg nem érkezik új vásárlási kérés.”*

A JavaDocs használatának menete:

1. Felismerem, hogy blokkoló sorra van szükségem.
2. A keresőbe beírom: `BlockingQueue`.
3. Megkeresem a Method Summary részt.
4. Megkeresem a `take()` metódust.
5. Ellenőrzöm a visszatérési értéket, a blokkolási viselkedést és a kivételeket.
6. Az ismert implementációk között keresek egy megfelelő konkrét osztályt, például `LinkedBlockingQueue`.

## **Metódusszignatúrák értelmezése**

```
E take() throws InterruptedException
```

- `E`: a kollekció generikus elemtípusa.
- `take()`: nem szükséges paramétert átadni.
- `throws InterruptedException`: kezelni vagy továbbdobni szükséges checked exception.

```
<V> Future<V> submit(Callable<V> task)
```

A `Callable` eredménytípusa határozza meg a `Future` eredménytípusát. Ha például `Callable<Integer>` a paraméter, akkor `Future<Integer>` a visszatérési típus.

```
boolean awaitTermination(long timeout, TimeUnit unit)
        throws InterruptedException
```

A `boolean` érték megmutatja, hogy az executor valóban leállt-e az időkorláton belül.

A szignatúrából ugyanakkor önmagában nem derül ki minden: a blokkolás pontos feltételeit és a szálbiztonsági garanciákat a metódus dokumentációjában kell ellenőrizni.

## **JavaDocs gyorskeresési táblázat**

| Mit szeretnék?           | Hol keressem?                                                                                                                                        | Metódus                                         |
| ------------------------ | ---------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------- |
| Szál indítása            | [Thread](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Thread.html?utm_source=chatgpt.com)                                  | `start()`                                       |
| Szál megvárása           | Thread                                                                                                                                               | `join()`                                        |
| Szál megszakítása        | Thread                                                                                                                                               | `interrupt()`                                   |
| Executor létrehozása     | Executors                                                                                                                                            | `newFixedThreadPool()`, `newCachedThreadPool()` |
| Feladat beadása          | ExecutorService                                                                                                                                      | `submit()`, `execute()`                         |
| Executor leállítása      | ExecutorService                                                                                                                                      | `shutdown()`, `shutdownNow()`                   |
| Leállás megvárása        | ExecutorService                                                                                                                                      | `awaitTermination()`                            |
| Feladateredmény lekérése | [Future](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/Future.html?utm_source=chatgpt.com)                       | `get()`                                         |
| Eredményes feladat       | [Callable](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/Callable.html?utm_source=chatgpt.com)                   | `call()`                                        |
| Blokkoló kivétel         | BlockingQueue                                                                                                                                        | `take()`                                        |
| Blokkoló beszúrás        | BlockingQueue                                                                                                                                        | `put()`                                         |
| Prioritás szerinti sor   | PriorityBlockingQueue                                                                                                                                | Constructors                                    |
| Atomi számláló           | [AtomicInteger](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicInteger.html?utm_source=chatgpt.com)  | `incrementAndGet()`                             |
| Atomi jelző              | [AtomicBoolean](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicBoolean.html?utm_source=chatgpt.com)  | `compareAndSet()`                               |
| Atomi map-módosítás      | [ConcurrentHashMap](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/ConcurrentHashMap.html?utm_source=chatgpt.com) | `merge()`, `compute()`                          |
| Feltételre várakozás     | [Object](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Object.html?utm_source=chatgpt.com)                                  | `wait()`, `notifyAll()`                         |
| Explicit zár             | ReentrantLock                                                                                                                                        | `lock()`, `unlock()`                            |
| Lockhoz tartozó feltétel | Condition                                                                                                                                            | `await()`, `signalAll()`                        |

A leghasznosabb JavaDocs részek a ZH-n: **Method Summary, Constructor Summary, Method Details, All Known Implementing Classes, Throws és Returns.** Érdemes megtanulni a `Ctrl+F` használatát is az adott osztály oldalán.

# **17. Összefoglaló – Melyik problémához mit használjak?**

Ezt a táblázatot különösen fontos megérteni, mert a ZH-n a feladatleírást neked kell majd lefordítanod konkrét konkurens programozási mechanizmusokra.

| Feladatleírásban szereplő követelmény             | Elsődleges megoldás                   |
| ------------------------------------------------- | ------------------------------------- |
| Több szereplő egymástól függetlenül működik       | `Runnable`                            |
| Egy feladat eredményt ad vissza                   | `Callable<T>`                         |
| Több feladatot kell párhuzamosan futtatni         | `ExecutorService`                     |
| Meghatározott számú worker dolgozhat              | Fixed thread pool                     |
| Változó számú workerre van szükség                | Cached thread pool                    |
| Egy közös számlálót többen módosítanak            | `AtomicInteger`                       |
| Egy közös logikai állapotot kezelünk              | `AtomicBoolean`                       |
| Egy művelet csak egyszer történhet meg            | `compareAndSet()` vagy `synchronized` |
| Több összefüggő változót kell módosítani          | `synchronized`                        |
| Egy erőforrást csak egy szál használhat egyszerre | `synchronized` vagy `Lock`            |
| Több zárat szükséges megszerezni                  | Következetes zárolási sorrend         |
| Egy worker új feladatra vár                       | `BlockingQueue.take()`                |
| Egy szál feladatokat küld a másiknak              | `BlockingQueue.put()`                 |
| Prioritás szerint dolgozunk fel feladatokat       | `PriorityBlockingQueue`               |
| Közös állapotváltozásra kell várni                | `wait()` és `notifyAll()`             |
| Több különböző feltételre kell várni              | `Lock` és `Condition`                 |
| Megosztott kulcs-érték adatok                     | `ConcurrentHashMap`                   |
| Megosztott, nem blokkoló sor                      | `ConcurrentLinkedQueue`               |
| Egy konkrét feladat befejeződésére várunk         | `Future.get()`                        |
| Egy konkrét szál befejeződésére várunk            | `join()`                              |
| Minden executor-feladat befejeződésére várunk     | `shutdown()` és `awaitTermination()`  |
| Végtelenül futó worker leállítása                 | Interruption, például `shutdownNow()` |

Ezek kiindulópontok, nem minden körülmények között alkalmazható automatikus szabályok.

# **18. ZH előtti legfontosabb hibakeresési ellenőrzőlista**

### **Beadás előtti ellenőrzés**

0/14

**Indítás** – start() és run() megfelelő használata.

**Shared state** – Minden megosztott módosítható változó megfelelő védelmet kap.

**Atomicitás** – A check-then-act műveletek is biztonságosak.

**Zárolás** – Ugyanazt az erőforrást ugyanazzal a zárral védem.

**Kritikus szakasz** – Nincs feleslegesen nagy synchronized blokk.

**Deadlock** – Nincs ellentétes zárolási sorrend vagy körkörös függőség.

**Blocking** – Várakozásra take(), get(), join() vagy wait() szolgál.

**Active waiting** – Nincs felesleges polling ciklus.

**Thread pool** – El tudnak indulni a blokkolt feladatokat feloldó szálak.

**Future** – Nem várom meg túl korán az egyes feladatokat.

**Kollekciók** – A több műveletből álló módosítások is biztonságosak.

**Interruption** – Nem nyelem el hibásan az InterruptedException kivételt.

**Shutdown** – Az executor és minden szükséges szál szabályosan leáll.

**Követelmények** – Nem használok tiltott vagy szükségtelenül bonyolult eszközöket.

Ellenőrzőlista visszaállítása

# **A felkészülés állása**

1\. Teljes tananyag gyors áttekintése

Kész

**2. PetShop beadandó részletes feldolgozása**

Következő

3\. Interaktív, közepes mélységű tanulás

Hátravan

4\. Minta ZH közös megoldása

Hátravan

A következő fázisban a PetShop beadandót osztályonként rekonstruáljuk, különösen a gyermek–szülő–pénztáros kommunikációra, a `BlockingQueue`-kra, a szinkronizációra és a szabályos leállításra koncentrálva.

Mivel a teljes eredeti forráskód nincs meg, a visszakeresett részletekből tudunk kiindulni. A mostani rövid szemléltető kódpéldákat nem futtattam le; a részletes implementáció során külön ellenőrizhetjük a teljes programokat.

Kezdjük a 2. fázist&#x20;