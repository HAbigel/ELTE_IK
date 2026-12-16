**1. Thread, Runnable, Callable és a szálak életciklusa**

Jelenlegi lecke

2\. Megosztott állapot, race condition és visibility

3\. Synchronized metódusok és blokkok

4\. Atomic típusok

5\. Deadlock és zárolási sorrend

6\. ExecutorService és thread pool

7\. Future és feladatkoordináció

8\. BlockingQueue és producer-consumer

9\. PriorityBlockingQueue

10\. Wait, notify, notifyAll

11\. Lock, ReentrantLock és Condition

12\. Szálbiztos kollekciók

13\. Programarchitektúra és szabályos leállítás

14\. ZH-megoldási stratégia és JavaDocs

# **1. lecke – Thread, Runnable, Callable és életciklus**

## **1. Thread és Runnable különbsége**

A legfontosabb, hogy különválaszd a feladatot és a feladatot végrehajtó szálat.

- **Runnable:** mit kell csinálni?
- **Callable:** mit kell csinálni, és milyen eredményt kell visszaadni?
- **Thread:** mi hajtja végre a feladatot?
- **ExecutorService:** ki szervezi a feladatok szálakon történő végrehajtását?

## **2. Szál létrehozása hagyományos módon**

### **A) Thread osztály leszármaztatása**

```
class Worker extends Thread {

    @Override
    public void run() {
        System.out.println("Dolgozom");
    }
}
```

Main:

```
Worker worker = new Worker();
worker.start();
worker.join();
```

Ebben az esetben maga a `Worker` objektum egy `Thread`.

### **B) Runnable interfész implementálása**

```
class Worker implements Runnable {

    @Override
    public void run() {
        System.out.println("Dolgozom");
    }
}
```

Main:

```
Worker worker = new Worker();

Thread thread = new Thread(worker);

thread.start();
thread.join();
```

Ebben az esetben a `Worker` csak egy feladat, ezért szükségünk van egy külön `Thread` objektumra.

### **C) Lambda kifejezéssel**

Ha a feladat rövid, nem feltétlenül szükséges külön osztályt létrehozni.

```
Runnable task = () -> {
    System.out.println("Dolgozom");
};

Thread thread = new Thread(task);
thread.start();
thread.join();
```

### **Melyiket érdemes használni?**

| Tulajdonság                             | extends Thread                  | implements Runnable |
| --------------------------------------- | ------------------------------- | ------------------- |
| Közvetlenül meghívható a `start()`      | Igen                            | Nem                 |
| Másik osztályból is örökölhet           | Nem                             | Igen                |
| ExecutorService-be beadható feladatként | Technikailag igen, de kerülendő | Igen                |
| Feladat és végrehajtás elkülönül        | Nem                             | Igen                |
| Összetett szimulációhoz ajánlott        | Kevésbé                         | Igen                |

A ZH-n általában az `implements Runnable` megoldást részesítsd előnyben, hacsak a feladat mást nem kér.

A PetShopban például a `Child` már a `Customer` osztályból örököl, ezért közvetlenül nem örökölhetne a `Thread` osztályból is.

## **3. start(), run() és join()**

Ez a három metódus teljesen különböző feladatot lát el.

| Metódus   | Mit csinál?                   | Blokkolja a hívó szálat?         |
| --------- | ----------------------------- | -------------------------------- |
| `start()` | Elindít egy új szálat         | Nem várja meg a feladat végét    |
| `run()`   | Közönséges metódushívás       | A hívó szál végzi el a feladatot |
| `join()`  | Megvárja a szál befejeződését | Igen, ha még fut                 |

### **Nézzünk egy példát!**

```
Thread t1 = new Thread(() -> {
    System.out.println("A");
});

Thread t2 = new Thread(() -> {
    System.out.println("B");
});

t1.start();
t2.start();

System.out.println("C");
```

Nem tudjuk garantálni, hogy `A`, `B`, `C` sorrendben jelennek meg a betűk.

Mind a hat sorrend lehetséges:

`ABC`, `ACB`, `BAC`, `BCA`, `CAB`, `CBA`.

Ha viszont megvárjuk mindkét szálat:

```
t1.start();
t2.start();

t1.join();
t2.join();

System.out.println("C");
```

A `C` garantáltan utoljára jelenik meg. Az `A` és `B` sorrendje továbbra sem garantált.

## **4. A join() helyes elhelyezése**

Tegyük fel, hogy három feladatunk van, amelyek egyenként két másodpercig futnak.

Helyes párhuzamosításEgymás utáni futtatás

```
t1.start();
t2.start();
t3.start();

t1.join();
t2.join();
t3.join();
```

Ideális teljes futásidő

# **\~2 mp**

**ZH-szabály:** általában először indítsd el az összes szálat, majd egy külön ciklusban várd meg őket.

```
for (Thread thread : threads) {
    thread.start();
}

for (Thread thread : threads) {
    thread.join();
}
```

Ha a feladatok egymástól függenek, a túl korai `join()` nemcsak lassulást, hanem holtpontot is okozhat.

## **5. A szálak életciklusa – Thread.State**

A Java hat hivatalos szálállapotot különböztet meg.

Egyszerűsített állapotátmeneti ábra.

| Állapot         | Jelentés                          | Példa                            |
| --------------- | --------------------------------- | -------------------------------- |
| `NEW`           | Létrehoztuk, de nem indítottuk el | `new Thread(...)`                |
| `RUNNABLE`      | Fut vagy futásra kész             | Számítást végez                  |
| `BLOCKED`       | Monitor megszerzésére vár         | Belépne egy synchronized blokkba |
| `WAITING`       | Határozatlan ideig vár            | `join()`, `wait()`               |
| `TIMED_WAITING` | Időkorlátos várakozás             | `sleep(2000)`                    |
| `TERMINATED`    | Befejeződött                      | A `run()` véget ért              |

**Fontos megkülönböztetés:** amikor általánosan azt mondjuk, hogy egy szál blokkol, az nem feltétlenül jelenti a Java hivatalos `BLOCKED` állapotát. Egy `LinkedBlockingQueue.take()` metódusban várakozó szál például jellemzően `WAITING` állapotú.

Az állapot lekérdezhető:

```
System.out.println(thread.getState());
```

Ez azonban csak az adott pillanat állapotát mutatja, ezért ne használd szálak koordinálására.

### **Újraindítható egy befejeződött Thread?**

Nem.

```
thread.start();
thread.join();

thread.start(); // IllegalThreadStateException
```

Új `Thread` objektumot kell létrehoznod. A `Runnable` feladat viszont újra beadható, feltéve, hogy az implementációja ezt lehetővé teszi.

## **6. Hagyományos Thread átalakítása ExecutorService-szé**

Ez a jegyzeted alapján szinte biztos ZH-témakör.

### **Eredeti program**

```
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args)
            throws InterruptedException {

        List<Thread> threads = new ArrayList<>();

        for (int i = 0; i < 5; i++) {
            threads.add(new Thread(new Worker()));
        }

        for (Thread thread : threads) {
            thread.start();
        }

        for (Thread thread : threads) {
            thread.join();
        }
    }
}
```

### **Átalakított program**

```
import java.util.concurrent.*;

public class Main {
    public static void main(String[] args)
            throws InterruptedException {

        ExecutorService pool =
                Executors.newFixedThreadPool(5);

        for (int i = 0; i < 5; i++) {
            pool.submit(new Worker());
        }

        pool.shutdown();

        if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
            pool.shutdownNow();
        }
    }
}
```

### **Mit kellett megváltoztatni?**

| Hagyományos megoldás | ExecutorService                                  |
| -------------------- | ------------------------------------------------ |
| `List<Thread>`       | `ExecutorService`                                |
| `new Thread(task)`   | `pool.submit(task)`                              |
| `thread.start()`     | A `submit()` gondoskodik az ütemezésről          |
| `thread.join()`      | `Future.get()` vagy executor-leállítás megvárása |
| `thread.interrupt()` | `Future.cancel(true)` vagy `shutdownNow()`       |
| Manuális szálkezelés | Thread pool                                      |

A `Worker implements Runnable` osztályhoz nem kellett hozzányúlnunk.

A példában véges feladatokat feltételezünk. Folyamatosan futó workerek esetén – mint a PetShop állatai és pénztárosa – külön leállítási stratégiára van szükség.

## **7. Callable – eredményt visszaadó feladat**

Ha egy szálnak nemcsak valamit el kell végeznie, hanem a számítás eredményét is vissza kell adnia, akkor `Callable` használható.

```
import java.util.concurrent.Callable;

class Calculator implements Callable<Integer> {

    private final int number;

    public Calculator(int number) {
        this.number = number;
    }

    @Override
    public Integer call() {
        return number * number;
    }
}
```

Main:

```
ExecutorService pool = Executors.newFixedThreadPool(2);

Future<Integer> f1 = pool.submit(new Calculator(5));
Future<Integer> f2 = pool.submit(new Calculator(7));

int result1 = f1.get();
int result2 = f2.get();

System.out.println(result1 + result2); // 74

pool.shutdown();
```

|                                          | Runnable     | Callable   |
| ---------------------------------------- | ------------ | ---------- |
| Implementálandó metódus                  | `void run()` | `T call()` |
| Visszaadhat eredményt                    | Nem          | Igen       |
| Deklarálhat checked exceptiont           | Nem          | Igen       |
| Executorba beadható                      | Igen         | Igen       |
| Közvetlenül Thread konstruktorába adható | Igen         | Nem        |

A `Callable` és a `Future` kapcsolatát később külön leckében is részletesen megvizsgáljuk.

## **8. Szálak megszakítása – interruption**

Tegyük fel, hogy van egy folyamatosan dolgozó workerünk.

```
class Worker implements Runnable {

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                System.out.println("Dolgozom");
                Thread.sleep(1000);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
```

Indítás és leállítás:

```
Thread thread = new Thread(new Worker());

thread.start();

Thread.sleep(5000);

thread.interrupt();
thread.join();
```

Az `interrupt()` nem erőszakkal állítja le a szálat. Jelzi neki, hogy meg kellene szakítania a működését.

Két fontos lehetőség van:

### **isInterrupted() és interrupted() különbsége**

| Metódus                                  | Megszakításjelző ellenőrzése | Törli a jelzőt? |
| ---------------------------------------- | ---------------------------- | --------------- |
| `Thread.currentThread().isInterrupted()` | Aktuális szál                | Nem             |
| `thread.isInterrupted()`                 | Megadott szál                | Nem             |
| `Thread.interrupted()`                   | Aktuális szál                | Igen            |

A ZH-n a ciklusfeltételekhez általában ezt használd:

```
while (!Thread.currentThread().isInterrupted()) {
    // Munka
}
```

### **Gyakori hiba**

```
while (true) {
    try {
        Thread.sleep(1000);
    } catch (InterruptedException e) {
        e.printStackTrace();
    }
}
```

A szál hiába kap megszakítást, a ciklus folytatódik.

Helyesen:

```
while (true) {
    try {
        Thread.sleep(1000);
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        break;
    }
}
```

## **9. Kapcsolat a PetShop beadandóval**

| Osztály   | Feladat jellege              | Hogyan áll le?                          |
| --------- | ---------------------------- | --------------------------------------- |
| `Pet`     | Ismétlődő, hosszú életű      | Interruption                            |
| `Cashier` | Ismétlődő, blokkoló consumer | Interruption                            |
| `Parent`  | Véges, koordináló feladat    | A `run()` végére ér                     |
| `Child`   | Véges, várakozó feladat      | A `run()` végére ér                     |
| `Main`    | Központi koordinátor         | Megvárja és leállítja a többi feladatot |

A beadandóból megjegyzendő általános minta:

```
// 1. Folyamatos feladatok indítása
pool.submit(worker);

// 2. Véges feladatok indítása
Future<?> future = pool.submit(customer);

// 3. Véges feladatok megvárása
future.get();

// 4. Folyamatos feladatok megszakítása
pool.shutdownNow();

// 5. Leállás megvárása
pool.awaitTermination(5, TimeUnit.SECONDS);
```

## **10. JavaDocs – amit ehhez a leckéhez ismerned kell**

| Osztály vagy interfész                                                                                                                           | Keresendő metódusok                                    |
| ------------------------------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------ |
| [Thread](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Thread.html?utm_source=chatgpt.com)                              | `start`, `join`, `sleep`, `interrupt`, `isInterrupted` |
| [Thread.State](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Thread.State.html?utm_source=chatgpt.com)                  | Szálállapotok                                          |
| [Runnable](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Runnable.html?utm_source=chatgpt.com)                          | `run`                                                  |
| [Callable](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/Callable.html?utm_source=chatgpt.com)               | `call`                                                 |
| [ExecutorService](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/ExecutorService.html?utm_source=chatgpt.com) | `submit`, `shutdown`, `shutdownNow`                    |

# **1. lecke – Tudásellenőrzés**

### **Elméleti mini ZH**

2/5

**1. Mit ír ki garantáltan utoljára a következő kód?**

Thread t = new Thread(() -> {\
&#x20;   System.out.println("A");\
});\
t.start();\
t.join();\
System.out.println("B");

A

B

Nem garantált a sorrend.

Fordítási hibát kapunk.



**2. Mi történik, ha start() helyett közvetlenül run()-t hívunk?**

Új szál indul.

A feladat az aktuális szálon fut.

A feladat nem hajtódik végre.

A szál BLOCKED állapotba kerül.



**3. Milyen Thread.State állapotú egy Thread.sleep(5000) miatt várakozó szál?**

BLOCKED

WAITING

TIMED_WAITING

TERMINATED



**4. Melyik típust választanád, ha a feladatnak egy kiszámított egész számot kell visszaadnia?**

Runnable

Callable\<Integer>

AtomicInteger

Thread.State



**5. Mi történhet a következő worker megszakításakor?**

while (true) {\
&#x20;   try {\
&#x20;       Thread.sleep(1000);\
&#x20;   } catch (InterruptedException e) {\
&#x20;       System.out.println("Interrupted");\
&#x20;   }\
}

A szál garantáltan befejeződik.

A szál folytatja a ciklust.

A szál automatikusan újraindul.

A szál TERMINATED állapotba kerül.



Válaszok ellenőrzéseÚjrakezdés

## **Gyakorlati feladat – ZH-szintű átalakítás**

Adott a következő osztály:

```
class Worker implements Runnable {

    @Override
    public void run() {
        System.out.println("Working");
    }
}
```

És a következő Main:

```
public static void main(String[] args)
        throws InterruptedException {

    Thread t1 = new Thread(new Worker());
    Thread t2 = new Thread(new Worker());
    Thread t3 = new Thread(new Worker());

    t1.start();
    t2.start();
    t3.start();

    t1.join();
    t2.join();
    t3.join();
}
```

**Feladatod:**

1. Alakítsd át `ExecutorService`-szé.
2. Használj háromszálas fixed thread poolt.
3. Tárold el a feladatokhoz tartozó `Future<?>` objektumokat.
4. Várd meg mindhárom feladat befejeződését.
5. Szabályosan állítsd le az executort.
6. A `Worker` osztályt ne módosítsd.

A megoldásodat ellenőrzöm, mielőtt továbblépünk. A fenti kódrészletek oktatási példák, külön nem fordítottam le őket.

A következő leckében a **megosztott változókkal, race conditionnel, atomicitással és memórialáthatósággal** foglalkozunk.


# **2. lecke – Megosztott állapot, race condition, atomicitás és visibility**

3\. fázis – Részletes tanulás2/14. lecke

Ez a lecke a konkurens programozás alapja. Ha ezt megérted, sokkal könnyebb lesz eldöntened a ZH-n, hogy mikor kell `synchronized`, atomic típus vagy szálbiztos kollekció.

## **1. Shared mutable state – Megosztott módosítható állapot**

Akkor kell szálbiztonsági problémákra gondolnod, ha egy adat:

- több szál számára hozzáférhető;
- futás közben módosulhat;
- legalább az egyik szál módosítja.

### **Példa**

```
class Counter {
    private int count = 0;

    public void increment() {
        count++;
    }

    public int getCount() {
        return count;
    }
}
```

```
Counter counter = new Counter();

Thread t1 = new Thread(() -> counter.increment());
Thread t2 = new Thread(() -> counter.increment());

t1.start();
t2.start();

t1.join();
t2.join();

System.out.println(counter.getCount());
```

Logikusan azt várnánk, hogy az eredmény 2. Azonban az eredmény 1 is lehet.

Mindkét szál ugyanazt a Counter példányt módosítja.

Ha viszont mindkét szálnak saját `Counter` objektuma lenne, nem jelentkezne ugyanez a probléma.

## **2. Mikor kell egy változót védeni?**

| Változó                                                    | Szükséges védelem?       |
| ---------------------------------------------------------- | ------------------------ |
| Kizárólag egy szál által használt lokális `int`            | Nem                      |
| Kizárólag egy szál által használt objektum                 | Nem                      |
| Inicializálás után nem változó, megfelelően publikált adat | Nem                      |
| Több szál által módosított `int`                           | Igen                     |
| Egy szál által írt, másik által olvasott `boolean`         | Igen                     |
| Több szál által módosított `ArrayList`                     | Igen                     |
| `AtomicInteger` önálló atomi művelete                      | Nem kell további védelem |
| `BlockingQueue` önálló `put()` művelete                    | Nem kell további védelem |

### **Lokális változó és megosztott objektum**

Ez egy fontos különbség.

```
public void calculate() {
    int result = 0;

    for (int i = 0; i < 100; i++) {
        result += i;
    }
}
```

Ha tíz szál hívja meg ezt a metódust, mindegyiknek saját lokális `result` változója lesz.

Nem kell `synchronized`.

Viszont:

```
public void modify(Pet pet) {
    Pet localPet = pet;
    localPet.select();
}
```

A `localPet` referencia lokális, de az általa hivatkozott objektum megosztott lehet.

**Egy referencia lokális volta nem jelenti azt, hogy az objektum is kizárólag az adott szálhoz tartozik.**

A PetShopban ugyanez történt:

```
List<Pet> allPets = new ArrayList<>(pets);
```

A lista lokális, de az állatok közösek.

## **3. Race condition – Versenyhelyzet**

Race condition esetén a program helyessége a párhuzamos műveletek végrehajtási sorrendjétől függ.

A klasszikus példa:

```
count++;
```

Három logikai lépésre bontható:

```
int temporary = count;
temporary = temporary + 1;
count = temporary;
```

Ezek között a másik szál is végezhet műveleteket.

**Interaktív race condition szimuláció**

int countAtomicInteger

```
count++;
```

A szál értéke

# **–**

B szál értéke

# **–**

Közös count

# **0**

1/7. lépés

**Kezdőállapot**\


ElőzőKövetkező

Ezt a konkrét hibát *lost update*-nek, azaz elveszett módosításnak nevezzük.

### **A race condition felismerése**

Különösen figyelj a következő kódszerkezetekre:

| Kódszerkezet                                      | Probléma típusa   |
| ------------------------------------------------- | ----------------- |
| `count++`                                         | Read-modify-write |
| `count += amount`                                 | Read-modify-write |
| `if (!selected) selected = true;`                 | Check-then-act    |
| `if (balance >= price) balance -= price;`         | Check-then-act    |
| `if (!map.containsKey(key)) map.put(key, value);` | Check-then-act    |
| `if (!queue.isEmpty()) queue.poll();`             | Check-then-act    |

Ezek nem feltétlenül hibásak minden környezetben, de ha megosztott adatokat kezelnek megfelelő védelem nélkül, versenyhelyzetet eredményezhetnek.

## **4. Atomicity – Atomicitás**

Egy művelet akkor atomi, ha más szálak szempontjából oszthatatlan műveletként viselkedik.

A művelet köztes állapota nem zavarhatja meg a megfelelően koordinált hozzáféréseket.

### **Megoldás synchronized segítségével**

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

### **Megoldás AtomicInteger segítségével**

```
import java.util.concurrent.atomic.AtomicInteger;

class Counter {
    private final AtomicInteger count =
        new AtomicInteger(0);

    public void increment() {
        count.incrementAndGet();
    }

    public int getCount() {
        return count.get();
    }
}
```

Mindkettő megfelelő megoldás erre a problémára.

Az `AtomicInteger` egyszerűbb, amikor csak egyetlen számláló önálló műveleteit kell kezelni.

## **5. Check-then-act – Ellenőrzés és cselekvés**

Ez még fontosabb lehet a ZH-n, mint az egyszerű számlálók kezelése.

Tegyük fel, hogy van egy bankszámla 10 000 Ft egyenleggel. Két szál egyaránt 8 000 Ft-ot szeretne levenni.

```
public boolean withdraw(int amount) {
    if (balance >= amount) {
        balance -= amount;
        return true;
    }

    return false;
}
```

Mindkét szál sikeresen ellenőrizheti, hogy elegendő pénz áll rendelkezésre, mielőtt bármelyik levonná az összeget.

**A szál**

8 000 Ft felvétele

10 000 ≥ 8 000

Feltétel teljesül

**B szál**

8 000 Ft felvétele

10 000 ≥ 8 000

Feltétel teljesül

Egy lehetséges hibás végeredmény

# **−6 000 Ft**

Mindkét pénzfelvétel sikeresnek minősült.

### **Helyes megoldás**

```
public synchronized boolean withdraw(int amount) {
    if (balance >= amount) {
        balance -= amount;
        return true;
    }

    return false;
}
```

A teljes ellenőrzés és módosítás egy kritikus szakaszba kerül.

### **Miért nem elég ez?**

```
public boolean withdraw(int amount) {
    if (balance >= amount) {
        synchronized (this) {
            balance -= amount;
        }

        return true;
    }

    return false;
}
```

Mert csak a módosítást védjük. A feltételt továbbra is mindkét szál ellenőrizheti a kritikus szakaszon kívül.

**A ZH-n ne csak a módosítást védd, hanem minden olyan ellenőrzést is, amelytől a módosítás helyessége függ.**

## **6. Visibility – Memórialáthatóság**

A láthatóság és az atomicitás két különböző probléma.

Tegyük fel, hogy az egyik szál le szeretné állítani a másikat.

```
class Worker implements Runnable {
    private boolean running = true;

    public void stop() {
        running = false;
    }

    @Override
    public void run() {
        while (running) {
            // Munka
        }
    }
}
```

```
Worker worker = new Worker();
Thread t = new Thread(worker);

t.start();

Thread.sleep(1000);

worker.stop();
```

Látszólag minden rendben van. Egyetlen boolean érték módosítása önmagában atomi művelet.

Mégsem garantált, hogy a worker észreveszi a módosítást.

A Java Memory Model megfelelő szinkronizáció hiányában nem garantálja, hogy a másik szál újra kiolvassa a módosított értéket. A JVM optimalizációi és a hardver működése is befolyásolhatják ezt.

Egyszerűsített szemléltetés: nincs garantált láthatóság a két szál között.

### **Megoldás AtomicBoolean segítségével**

```
import java.util.concurrent.atomic.AtomicBoolean;

class Worker implements Runnable {
    private final AtomicBoolean running =
        new AtomicBoolean(true);

    public void stop() {
        running.set(false);
    }

    @Override
    public void run() {
        while (running.get()) {
            // Érdemi munka
        }
    }
}
```

Ez már biztosítja a jelző megfelelő memórialáthatóságát.

Ha azonban a ciklus csak a feltételt ellenőrzi, és nem végez érdemi munkát, akkor továbbra is fennáll a tevékeny várakozás problémája.

Illetve ha a worker éppen egy `queue.take()` metódusban blokkol, a boolean átállítása önmagában nem ébreszti fel. Ilyenkor a megszakítás megfelelőbb megoldás lehet.

### **Megoldás synchronized segítségével**

```
class Worker implements Runnable {
    private boolean running = true;

    public synchronized void stop() {
        running = false;
    }

    public synchronized boolean isRunning() {
        return running;
    }

    @Override
    public void run() {
        while (isRunning()) {
            // Érdemi munka
        }
    }
}
```

Ez is biztosítja a memórialáthatóságot, mert mindkét metódus ugyanazt a monitort használja.

**Nem igaz tehát, hogy a synchronized csak atomicitást biztosít, láthatóságot pedig nem.**

## **7. A négy legfontosabb fogalom összehasonlítása**

**Mutual exclusion – Kölcsönös kizárás**

Egyszerre csak egy szál birtokolhatja az adott zárat.

Példa: két gyerek nem hajthatja végre egyszerre ugyanazon állat synchronized `select()` metódusát.

**Atomicity – Atomicitás**

A művelet oszthatatlanként viselkedik.

Példa: a kiválasztottság ellenőrzése és módosítása együtt történik.

**Visibility – Láthatóság**

Az egyik szál módosításait megfelelő szinkronizáció mellett a másik szál is érzékeli.

Példa: a leállítási jelző megváltozásának észlelése.

**Consistency – Konzisztencia**

Az adatok közötti előírt összefüggések megmaradnak.

Példa: egy állatot legfeljebb egy vásárlónak adhatunk el.

A thread safety, azaz szálbiztosság az általános cél: a program párhuzamos használat esetén is megőrzi a helyes működését.

## **8. Happens-before**

Ez a Java Memory Model egyik legfontosabb fogalma.

Ha A művelet *happens-before* kapcsolatban áll B művelettel, akkor A hatásai garantáltan láthatók B számára a Java memóriamodelljének szabályai szerint.

A ZH-ra a következő eseteket érdemes ismerned:

| Mechanizmus                     | Happens-before garancia                                                                      |
| ------------------------------- | -------------------------------------------------------------------------------------------- |
| `Thread.start()`                | Az indítás előtti műveletek és az új szál műveletei között                                   |
| `Thread.join()`                 | A befejeződött szál műveletei és a sikeres megvárás után következő műveletek között          |
| `synchronized`                  | Monitor elengedése és ugyanazon monitor későbbi megszerzése között                           |
| Atomic típus `set()` és `get()` | Volatile-szerű írási és olvasási garanciák                                                   |
| `BlockingQueue`                 | Az elem behelyezését megelőző műveletek és az elemet fogadó szál kapcsolódó műveletei között |
| `Future.get()`                  | A feladat műveletei és az eredmény megvárása utáni műveletek között                          |
| `ExecutorService.submit()`      | A beadást megelőző műveletek és a beadott feladat műveletei között                           |

### **Példa**

```
class Main {
    private static int result = 0;

    public static void main(String[] args)
            throws InterruptedException {

        Thread t = new Thread(() -> {
            result = 100;
        });

        t.start();
        t.join();

        System.out.println(result);
    }
}
```

Garantáltan `100` lesz az eredmény.

Itt nincs szükség `AtomicInteger`-re vagy synchronized getterre, mert a `join()` megfelelő láthatósági garanciát biztosít, és nincs két egymással versengő módosítás.

Ha azonban a `join()` előtt olvasnánk ki az értéket, nem lenne garantált a `100`.

## **9. Thread confinement – Szálhoz kötött adatok**

A legegyszerűbb szálbiztonsági megoldás gyakran az, hogy egyáltalán nem osztjuk meg a módosítható adatokat.

```
class Worker implements Runnable {

    @Override
    public void run() {
        List<Integer> results = new ArrayList<>();

        results.add(10);
        results.add(20);
    }
}
```

Minden `run()` hívás saját listát hoz létre.

Viszont:

```
class Worker implements Runnable {
    private List<Integer> results = new ArrayList<>();

    @Override
    public void run() {
        results.add(10);
        results.add(20);
    }
}
```

Itt már attól függ a szálbiztonság, hogyan hozzuk létre és használjuk a `Worker` objektumokat.

**Külön Worker példányok**

```
new Thread(new Worker());
new Thread(new Worker());
```

Külön listák, nincs megosztott állapot.

**Közös Worker példány**

```
Worker w = new Worker();
new Thread(w);
new Thread(w);
```

Elindítás után védelem nélkül hibás lehet.

Ebből látható, hogy egy osztály szálbiztonságának elemzéséhez azt is meg kell vizsgálni, hogyan használják a példányait.

## **10. Kapcsolat a PetShop beadandóval**

| Mező                      | Probléma                             | Megoldásunk                  |
| ------------------------- | ------------------------------------ | ---------------------------- |
| `Pet.isSelected`          | Check-then-act                       | Synchronized `select()`      |
| `Pet.state`               | Visibility                           | Synchronized írás és olvasás |
| `Pet.needsFood`           | Visibility                           | Synchronized írás és olvasás |
| `Pet.needsWater`          | Visibility                           | Synchronized írás és olvasás |
| `PetShop.currentVisitors` | Read-modify-write                    | `AtomicInteger`              |
| `PetShop.revenue`         | Read-modify-write                    | `synchronized`               |
| `Parent.selectedPets`     | Konkurens hozzáférés és kommunikáció | `BlockingQueue`              |
| `Parent.familyFinished`   | Szálak koordinációja                 | `BlockingQueue`              |
| `allChosenPets`           | Csak a szülő használja               | Egyszerű `ArrayList`         |
| `Customer.name`           | Nem módosul                          | Egyszerű getter              |

### **Egy különösen fontos részlet**

Az eredeti Pet implementációban:

```
public synchronized boolean isSelected() {
    return isSelected;
}

public synchronized boolean select() {
    if (!isSelected) {
        isSelected = true;
        return true;
    } else {
        return false;
    }
}
```

A `select()` nem pusztán a boolean módosítását védi. A teljes ellenőrzés és módosítás egyetlen kritikus szakaszban történik.&#x20;

Pet.java



Ez egy olyan minta, amelyet szinte bármilyen erőforrás-foglalási feladatban felhasználhatsz.

## **11. JavaDocs gyorskeresés**

| Mit keresel?                        | Dokumentáció                                                                                                                                           |
| ----------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Memórialáthatósági garanciák        | [Java Language Specification – Happens-before Order](https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html?utm_source=chatgpt.com#jls-17.4.5) |
| Atomi számláló                      | [AtomicInteger](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicInteger.html?utm_source=chatgpt.com)    |
| Atomi boolean                       | [AtomicBoolean](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicBoolean.html?utm_source=chatgpt.com)    |
| Konkurens eszközök memóriagaranciái | [java.util.concurrent](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/package-summary.html?utm_source=chatgpt.com)  |

A dokumentációban a `Memory consistency effects`, `atomic`, `thread-safe` kifejezéseket érdemes keresned.

# **2. lecke – Tudásellenőrzés**

## **Elméleti mini ZH**

0/5

**1. Két szál ugyanazt az int változót 1000-1000 alkalommal növeli count++ segítségével. Mi garantált?**

A végeredmény pontosan 2000.

A végeredmény pontosan 1000.

A 2000-es eredmény nem garantált.

A program kivételt dob.



**2. Elegendő csak a balance -= amount műveletet szinkronizálni, ha előtte ellenőrizzük az egyenleget?**

Igen, mert csak az írás veszélyes.

Nem, az ellenőrzést és a módosítást együtt kell védeni.

Igen, ha a balance int típusú.

Igen, ha két szál van.



**3. Biztosít-e a synchronized memórialáthatóságot?**

Nem, csak kölcsönös kizárást.

Igen, minden változóra automatikusan, szinkronizáció nélküli olvasáskor is.

Igen, megfelelően összehangolt, azonos monitorral történő szinkronizáció esetén.

Csak AtomicInteger változókra.



**4. Miért nem kell szinkronizálni a Parent.run() lokális allChosenPets listáját?**

Az ArrayList eleve szálbiztos.

Mert a Pet objektumok immutable objektumok.

Mert ezt a listát csak a szülő saját szála használja.

Mert a Parent Runnable.



**5. Egy AtomicInteger használata esetén atomi-e az alábbi teljes művelet?**

if (balance.get() >= 5000) {\
&#x20;   balance.addAndGet(-5000);\
}

Igen, mert mindkét metódus atomi.

Nem, két külön atomi műveletből áll.

Igen, mert az if feltétel szinkronizál.

Nem, mert az AtomicInteger nem szálbiztos.



Válaszok ellenőrzéseÚjrakezdés

## **Gyakorlati feladat – Jegyfoglalás**

Adott a következő osztály:

```
class Cinema {
    private int availableSeats = 10;
    private int soldTickets = 0;

    public boolean reserveSeat() {
        if (availableSeats > 0) {
            availableSeats--;
            soldTickets++;
            return true;
        }

        return false;
    }
}
```

Több vásárló szála egyszerre hívhatja meg a `reserveSeat()` metódust.

A feladatod, hogy azonosítsd a lehetséges race conditionöket, majd tedd szálbiztossá a metódust úgy, hogy ne lehessen több jegyet eladni, mint ahány hely van, és mindig megmaradjon a következő összefüggés:

```
availableSeats + soldTickets == 10
```

Gondold át azt is, hogy elegendő lenne-e mindkét mezőt `AtomicInteger` típusúvá alakítani.

**A következő lecke: Synchronized metódusok és blokkok.** Részletesen megnézzük, pontosan melyik objektum zárolódik, mikor zárják ki egymást a metódusok, hogyan válassz zárat, és hogyan minimalizáld a kritikus szakasz méretét a ZH-n.

# **3. lecke – Synchronized metódusok és blokkok**

3\. fázis – Részletes tanulás3/14. lecke

Ez az egyik legfontosabb ZH-témakör. Különösen arra koncentrálunk, hogy pontosan mit zárolunk, mikor zárják ki egymást a szálak, és hogyan lehet elkerülni a feleslegesen nagy kritikus szakaszokat.

## **1. Hogyan működik a synchronized?**

Java-ban minden objektumhoz tartozik egy belső zár, amelyet *monitornak* vagy *intrinsic locknak* nevezünk.

Amikor egy szál belép egy `synchronized` blokkba:

1. Megpróbálja megszerezni a megadott objektum monitorát.
2. Ha a monitort másik szál birtokolja, várakozik.
3. Ha megszerezte, végrehajtja a kódot.
4. A blokk elhagyásakor automatikusan elengedi a monitort, kivétel esetén is.

Két szál ugyanazt a monitort próbálja megszerezni.

A `synchronized` két alapvető garanciát biztosít: kölcsönös kizárást és megfelelő memórialáthatóságot.

**Fontos:** objektumot zárolunk, nem változót és nem metódust.

## **2. Synchronized példánymetódus**

```
class Counter {
    private int count = 0;

    public synchronized void increment() {
        count++;
    }

    public synchronized void decrement() {
        count--;
    }

    public synchronized int getCount() {
        return count;
    }
}
```

Mindhárom metódus ugyanazt az objektumot zárolja: a `this`-t.

A következő két implementáció egyenértékű:

**Synchronized metódus**

```
public synchronized void increment() {
    count++;
}
```

Egyenértékű

**Synchronized blokk**

```
public void increment() {
    synchronized (this) {
        count++;
    }
}
```

### **Különböző metódusok is kizárhatják egymást?**

Igen.

```
Counter c = new Counter();

Thread t1 = new Thread(() -> c.increment());
Thread t2 = new Thread(() -> c.decrement());
```

Bár a két szál különböző metódusokat hív, mindkettő ugyanazt a `c` objektumot zárolja. Ezért nem hajthatják végre egyszerre a két kritikus szakaszt.

### **Mi történik különböző példányok esetén?**

```
Counter c1 = new Counter();
Counter c2 = new Counter();

Thread t1 = new Thread(() -> c1.increment());
Thread t2 = new Thread(() -> c2.increment());
```

A két szál különböző objektumokat zárol, ezért egymástól függetlenül dolgozhatnak.

**Objektumok zárolásának szemléltetése**

Azonos példányKülön példányok

A két szinkronizált művelet kizárja egymást.

## **3. Static synchronized metódus**

A statikus metódus nem egy konkrét példányhoz, hanem az osztályhoz tartozik.

```
class Counter {
    private static int total = 0;

    public static synchronized void increment() {
        total++;
    }
}
```

Mivel nincs `this`, a zárolt objektum a `Counter.class`.

Ez egyenértékű a következővel:

```
public static void increment() {
    synchronized (Counter.class) {
        total++;
    }
}
```

### **Static és instance synchronized együtt**

```
class Example {

    public synchronized void methodA() {
        // this monitor
    }

    public static synchronized void methodB() {
        // Example.class monitor
    }
}
```

A `methodA()` és a `methodB()` párhuzamosan is végrehajtható, mert különböző monitorokat használnak.

| Kódszerkezet                          | Zárolt objektum                     |
| ------------------------------------- | ----------------------------------- |
| `public synchronized void f()`        | `this`                              |
| `synchronized(this)`                  | `this`                              |
| `public static synchronized void f()` | Az osztály `Class` objektuma        |
| `synchronized(Example.class)`         | `Example.class`                     |
| `synchronized(lock)`                  | A `lock` által hivatkozott objektum |
| `synchronized(pet)`                   | Az adott `Pet` objektum             |

**ZH-csapda:** egy static mezőt nem feltétlenül véd megfelelően egy synchronized példánymetódus, hiszen különböző példányok különböző monitorokat használhatnak.

## **4. Saját lock objektum használata**

Nem kötelező a `this` objektumot zárolni. Létrehozhatunk egy külön objektumot kizárólag zárolási célból.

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

### **Miért private és final?**

A `private` megakadályozza, hogy más osztályok közvetlenül hozzáférjenek a zárhoz. A `final` biztosítja, hogy ne cserélhessük le véletlenül a zár referenciáját.

Ha különböző szálak különböző lock objektumokat használnak ugyanahhoz az erőforráshoz, megszűnik a megfelelő kölcsönös kizárás.

### **Hibás példa**

```
public void increment() {
    Object lock = new Object();

    synchronized (lock) {
        count++;
    }
}
```

Miért hibás?

Minden metódushívás új lock objektumot hoz létre. Így minden szál saját objektumot zárol, és nem várnak egymásra.

A zárnak közösnek kell lennie az erőforrást használó szálak között.

## **5. Több lock használata egy osztályon belül**

Tegyük fel, hogy egy bolt két egymástól független adatot tárol:

```
class Shop {
    private int revenue = 0;
    private int visitors = 0;

    public synchronized void addRevenue(int amount) {
        revenue += amount;
    }

    public synchronized void enter() {
        visitors++;
    }
}
```

Ez szálbiztonsági szempontból működhet, de a két művelet feleslegesen akadályozza egymást.

A látogatók számának növeléséhez nem kell megvárni a bevétel módosítását.

### **Jobb megoldás külön zárakkal**

```
class Shop {
    private final Object revenueLock = new Object();
    private final Object visitorLock = new Object();

    private int revenue = 0;
    private int visitors = 0;

    public void addRevenue(int amount) {
        synchronized (revenueLock) {
            revenue += amount;
        }
    }

    public void enter() {
        synchronized (visitorLock) {
            visitors++;
        }
    }
}
```

**Egy közös zár**

Egymást kizáró műveletek.

**Külön zárak**

Párhuzamos módosítás lehetséges.

A PetShop beadandóban még egyszerűbb megoldást alkalmaztunk: a látogatók száma `AtomicInteger`, a bevétel pedig synchronized védelem alatt áll.

### **Mikor nem szabad külön zárakat használni?**

Ha két mező között olyan logikai összefüggés van, amelyet meg kell őrizni.

```
private int availableSeats = 10;
private int soldTickets = 0;
```

Egy jegy eladásakor mindkét mezőnek együtt kell változnia, hogy megmaradjon:

```
availableSeats + soldTickets == 10
```

Ezért a két mezőt módosító tranzakcióhoz közös kritikus szakaszt célszerű használni.

## **6. A synchronized blokk minimalizálása**

A jegyzeted alapján a ZH-n pontlevonás járhat a szükségtelenül nagy synchronized blokkokért.

A cél az, hogy a lehető legkisebb, de még helyes kritikus szakaszt hozzuk létre.

### **A) Thread.sleep()**

**Rossz megoldás:**

```
public synchronized void process()
        throws InterruptedException {

    Thread.sleep(3000);
    completedTasks++;
}
```

**Jobb megoldás:**

```
public void process() throws InterruptedException {
    Thread.sleep(3000);

    synchronized (this) {
        completedTasks++;
    }
}
```

Feltételezzük, hogy a várakozás független a számláló állapotától.

**A felesleges zárolás időbeli hatása**

Szálak száma

**4**

Szálanként 3 másodperc várakozás és 0,1 másodperc kritikus szakasz.

Teljes metódus synchronized

12.4 mp

Csak a módosítás synchronized

3.4 mp

Elméleti gyorsulás

# **3.6×**

Ideális, szemléltető számítás, az ütemezési többletköltségek nélkül.

### **B) Hosszú számítás**

**Rossz megoldás:**

```
public synchronized void updateRevenue(int price) {
    int tax = calculateTax(price);

    revenue += price - tax;
}
```

**Jobb megoldás:**

```
public void updateRevenue(int price) {
    int tax = calculateTax(price);

    synchronized (this) {
        revenue += price - tax;
    }
}
```

Ez akkor helyes, ha a `calculateTax()` nem függ olyan megosztott állapottól, amelyet ugyanebben a tranzakcióban kell védenünk.

### **C) Konzolra írás**

```
public void sell(int price) {
    int newRevenue;

    synchronized (this) {
        revenue += price;
        newRevenue = revenue;
    }

    System.out.println("Bevétel: " + newRevenue);
}
```

A konzolra írást kivittük a blokkból, de a kiírandó értéket még a zár birtokában mentettük el.

Így a kiírás a saját tranzakciónkhoz tartozó bevételt tartalmazza.

A különböző szálak kiírásainak sorrendje viszont eltérhet a tranzakciók sorrendjétől. Ha ezt is garantálni kell, más megoldás szükséges.

### **D) Mikor nem szabad tovább csökkenteni a blokkot?**

```
public boolean buy(int price) {
    synchronized (this) {
        if (balance >= price) {
            balance -= price;
            return true;
        }

        return false;
    }
}
```

A feltétel ellenőrzését nem szabad kivinni a blokkból, mert akkor a döntés és a módosítás között egy másik szál megváltoztathatná az egyenleget.

| Művelet                              | Általában a synchronized blokkon belül? |
| ------------------------------------ | --------------------------------------- |
| Közös változó módosítása             | Igen                                    |
| Módosítást meghatározó feltétel      | Igen                                    |
| Összefüggő mezők együttes módosítása | Igen                                    |
| Védett mezők konzisztens kiolvasása  | Igen                                    |
| Független `Thread.sleep()`           | Nem                                     |
| Független hosszú számítás            | Nem                                     |
| Kizárólag lokális változók kezelése  | Nem                                     |
| Blokkoló queue művelet               | Általában nem                           |
| `Future.get()`                       | Általában nem                           |
| Független konzolra írás              | Általában nem                           |

## **7. Blokkoló műveletek synchronized blokkon belül**

Ez már nemcsak teljesítményproblémát, hanem holtpontot is eredményezhet.

### **Hibás producer-consumer implementáció**

```
import java.util.concurrent.*;

class Storage {
    private final BlockingQueue<String> queue =
        new LinkedBlockingQueue<>();

    public synchronized void produce(String item)
            throws InterruptedException {

        queue.put(item);
    }

    public synchronized String consume()
            throws InterruptedException {

        return queue.take();
    }
}
```

Tegyük fel, hogy a sor kezdetben üres, és a consumer indul el először.

A consumer csak akkor tud továbbhaladni, ha a producer behelyez egy elemet. A producer viszont nem léphet be a metódusba, mert a consumer birtokolja a `Storage` monitorát.

### **Helyes megoldás**

```
class Storage {
    private final BlockingQueue<String> queue =
        new LinkedBlockingQueue<>();

    public void produce(String item)
            throws InterruptedException {

        queue.put(item);
    }

    public String consume()
            throws InterruptedException {

        return queue.take();
    }
}
```

A `BlockingQueue` már eleve szálbiztos, ezért ehhez a két művelethez nem szükséges külső zárolás.

**Fontos:** a `take()` belső várakozási mechanizmusa nem engedi el a körülötte megszerzett tetszőleges külső monitorokat.

## **8. Reentrancy – Újrabelépő zár**

Egy szál újra megszerezheti azt a monitort, amelyet már birtokol.

```
class Example {

    public synchronized void methodA() {
        methodB();
    }

    public synchronized void methodB() {
        System.out.println("Hello");
    }
}
```

Ez nem okoz holtpontot.

A szál már birtokolja a `this` monitorát, ezért beléphet a `methodB()` metódusba is.

A monitor más szálak számára csak a legkülső zárolás elengedése után válik szabaddá.

A ZH-n tehát nyugodtan meghívhatsz synchronized metódusból egy másik, ugyanazon objektumhoz tartozó synchronized metódust.

## **9. Kapcsolat a PetShop beadandóval**

### **Pet.java**

A három különböző hozzáférés ugyanazt a monitort használja:

```
public synchronized State getState() {
    return state;
}
```

```
public synchronized boolean select() {
    if (!isSelected) {
        isSelected = true;
        return true;
    }

    return false;
}
```

```
synchronized (this) {
    state = states[random.nextInt(states.length)];
    needsFood = random.nextBoolean();
    needsWater = random.nextBoolean();
}
```

Mindhárom esetben az adott állat objektuma a zár.

Ennek következtében ugyanazon állat állapotfrissítése és kiválasztása nem történhet egyszerre. Két különböző állat műveletei viszont párhuzamosan végrehajthatók.&#x20;

Pet.java



### **PetShop.java**

```
public synchronized void processCheckout(
        CheckoutRequest request) {

    int price = request.getPet().getPrice();

    revenue += price;

    System.out.println(/* tranzakció adatai */);
}
```

Itt már nem az állatot, hanem a `PetShop` objektumot zároljuk.

| Művelet                         | Monitor |
| ------------------------------- | ------- |
| `pufi.select()`                 | Pufi    |
| `hambi.select()`                | Hambi   |
| `pufi.getState()`               | Pufi    |
| `shop.processCheckout(request)` | Shop    |
| `shop.getRevenue()`             | Shop    |

A fizetési sorhoz tartozó `goToCheckout()` és `getNextCheckout()` metódusok helyesen nincsenek synchronized védelem alatt, hiszen a `BlockingQueue` biztosítja a szükséges szálbiztonságot.&#x20;

PetShop.java



## **10. Hogyan döntsd el a ZH-n, mit kell zárolni?**

A következő gondolkodási folyamatot érdemes alkalmaznod.

## **11. JavaDocs és dokumentáció**

A `synchronized` nyelvi kulcsszó, nem egy osztály vagy metódus. Ezért a részletes szabályait elsősorban a Java Language Specification dokumentumban találod.

| Mit keresel?                | Dokumentáció                                                                                                                                       |
| --------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------- |
| Synchronized blokk működése | [JLS – Synchronized Statement](https://docs.oracle.com/javase/specs/jls/se21/html/jls-14.html?utm_source=chatgpt.com#jls-14.19)                    |
| Monitorok és zárak          | [JLS – Synchronization](https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html?utm_source=chatgpt.com#jls-17.1)                            |
| Memórialáthatóság           | [JLS – Happens-before Order](https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html?utm_source=chatgpt.com#jls-17.4.5)                     |
| Explicit zárak              | [ReentrantLock](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/locks/ReentrantLock.html?utm_source=chatgpt.com) |
| Szálbiztos sor              | [BlockingQueue](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/BlockingQueue.html?utm_source=chatgpt.com)       |

# **3. lecke – Tudásellenőrzés**

## **Elméleti mini ZH**

0/5

**1. Két különböző példány ugyanazon synchronized példánymetódusát hívja két szál. Futhatnak párhuzamosan?**

Igen, mert különböző monitorokat használnak.

Nem, mert a metódus synchronized.

Nem, mert azonos osztályhoz tartoznak.

Csak akkor, ha a metódus static.



**2. Melyik objektumot zárolja egy static synchronized metódus?**

this

Az aktuális Thread objektumot

Az osztály Class objektumát

Az összes példányt



**3. Mi a probléma a következő implementációval?**

public void increment() {\
&#x20;   synchronized (new Object()) {\
&#x20;       count++;\
&#x20;   }\
}

Nem fordul le.

Minden hívás új zárat használ, ezért nem védi megfelelően a számlálót.

Deadlock garantált.

Az egész osztályt zárolja.



**4. Elengedi-e a Thread.sleep() a synchronized blokkhoz tartozó monitort?**

Igen, mindig.

Csak 1000 ms felett.

Nem.

Csak static metódus esetén.



**5. Okozhat-e önmagában deadlockot a következő kód?**

public synchronized void a() {\
&#x20;   b();\
}\
\
public synchronized void b() {\
&#x20;   System.out.println("Hello");\
}

Igen, mert a zárat kétszer szerezzük meg.

Igen, mert két synchronized metódusunk van.

Nem, mert a Java monitorjai reentránsak.

Nem, mert a synchronized nem zárol.



Válaszok ellenőrzéseÚjrakezdés

## **Gyakorlati feladat – Kritikus szakasz minimalizálása**

Adott egy szálloda foglalási rendszere:

```
class Hotel {
    private int availableRooms = 10;
    private int revenue = 0;

    public synchronized boolean bookRoom(int price)
            throws InterruptedException {

        Thread.sleep(2000);

        if (availableRooms > 0) {
            availableRooms--;
            revenue += price;

            System.out.println("Sikeres foglalás");

            return true;
        }

        return false;
    }
}
```

A `sleep()` a foglalás előtti, közös állapottól független adatfeldolgozást szimulálja.

Feladatod:

1. A synchronized metódust alakítsd át synchronized blokkot használó metódussá.
2. Minimalizáld a kritikus szakasz méretét.
3. Biztosítsd, hogy ne lehessen több szobát lefoglalni, mint amennyi rendelkezésre áll.
4. A bevétel és a foglalások száma maradjon konzisztens.
5. A konzolra történő kiírás ne foglalja feleslegesen a zárat.

A fenti kódrészletek szemléltető példák, külön nem futtattam őket.

**A következő lecke: Atomic típusok.** Részletesen megtanuljuk az `AtomicBoolean`, `AtomicInteger`, `AtomicLong`, `AtomicReference` használatát, a `compareAndSet()` működését, valamint azt, hogy mikor helyettesíthetjük velük a synchronized blokkokat, és mikor nem.

# **4. lecke – Atomic típusok**

3\. fázis – Részletes tanulás4/14. lecke

Az atomic típusok különösen hasznosak a ZH-n, mert bizonyos esetekben teljesen kiválthatják a `synchronized` használatát. Fontos azonban felismerni, hogy mikor elegendő egy atomi művelet, és mikor szükséges egy teljes kritikus szakasz védelme.

## **1. Milyen problémát oldanak meg az atomic típusok?**

Egy közönséges változó konkurens használatakor két alapvető problémával találkozhatunk:

- **Atomicity:** az összetett műveletek közben más szál is módosíthatja az értéket.
- **Visibility:** nem garantált, hogy az egyik szál érzékeli a másik módosítását.

Az atomic típusok megfelelő metódusai mindkét problémára megoldást biztosítanak.

```
import java.util.concurrent.atomic.*;
```

| Hagyományos típus      | Atomic megfelelője   |
| ---------------------- | -------------------- |
| `int`                  | `AtomicInteger`      |
| `long`                 | `AtomicLong`         |
| `boolean`              | `AtomicBoolean`      |
| `T` objektumreferencia | `AtomicReference<T>` |

Az atomic típusok objektumok, nem primitív típusok.

```
int counter = 0;

AtomicInteger atomicCounter = new AtomicInteger(0);
```

Nem használhatjuk rajtuk közvetlenül a `++` operátort, helyette a megfelelő metódust kell meghívni.

## **2. AtomicInteger**

### **Hagyományos megoldás**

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

### **AtomicInteger megoldás**

```
import java.util.concurrent.atomic.AtomicInteger;

class Counter {
    private final AtomicInteger count =
        new AtomicInteger(0);

    public void increment() {
        count.incrementAndGet();
    }

    public int getCount() {
        return count.get();
    }
}
```

Mindkét megoldás helyes, de az utóbbinál nincs szükség explicit szinkronizációra.

### **Miért final?**

```
private final AtomicInteger count = new AtomicInteger(0);
```

A `final` azt jelenti, hogy az `AtomicInteger` objektumra mutató referenciát nem cserélhetjük le.

Az objektum által tárolt érték ettől még módosítható.

```
count.set(10);                   // Helyes
count.incrementAndGet();        // Helyes
count = new AtomicInteger(20);  // Fordítási hiba
```

## **3. Az AtomicInteger legfontosabb metódusai**

| Metódus               | Művelet               | Visszatérési érték |
| --------------------- | --------------------- | ------------------ |
| `get()`               | Kiolvasás             | Aktuális érték     |
| `set(x)`              | Beállítás             | `void`             |
| `incrementAndGet()`   | Növelés eggyel        | Új érték           |
| `getAndIncrement()`   | Növelés eggyel        | Régi érték         |
| `decrementAndGet()`   | Csökkentés eggyel     | Új érték           |
| `getAndDecrement()`   | Csökkentés eggyel     | Régi érték         |
| `addAndGet(x)`        | Hozzáadás             | Új érték           |
| `getAndAdd(x)`        | Hozzáadás             | Régi érték         |
| `getAndSet(x)`        | Értékcsere            | Régi érték         |
| `compareAndSet(a, b)` | Feltételes értékcsere | `boolean`          |

### **A getAnd... és ...AndGet különbsége**

```
AtomicInteger count = new AtomicInteger(5);

int a = count.getAndIncrement();
int b = count.incrementAndGet();

System.out.println(a);           // 5
System.out.println(b);           // 7
System.out.println(count.get()); // 7
```

A `getAndIncrement()` a `count++`, az `incrementAndGet()` pedig a `++count` atomi megfelelője.

**Interaktív AtomicInteger gyakorló**

Tárolt érték

# **5**

Visszatérési érték

# **–**

get()

incrementAndGet()

getAndIncrement()

decrementAndGet()

Átadott paraméter (x)

addAndGet(3)

getAndAdd(3)

getAndSet(3)

set(3)

&#x20;Visszaállítás

### **Tipikus ZH-hiba**

```
count.set(count.get() + 1);
```

Ez nem garantál atomi növelést!

A `get()` és a `set()` külön-külön atomi műveletek, de közöttük másik szál is módosíthatja a számlálót.

Helyesen:

```
count.incrementAndGet();
```

## **4. AtomicBoolean**

Az `AtomicBoolean` tipikusan megosztott logikai jelzők kezelésére használható.

```
import java.util.concurrent.atomic.AtomicBoolean;

AtomicBoolean running = new AtomicBoolean(true);
```

Legfontosabb metódusai:

| Metódus                             | Jelentés                           |
| ----------------------------------- | ---------------------------------- |
| `get()`                             | Aktuális érték lekérése            |
| `set(true)`                         | Igazra állítás                     |
| `set(false)`                        | Hamisra állítás                    |
| `getAndSet(value)`                  | Értékcsere, régi érték visszaadása |
| `compareAndSet(expected, newValue)` | Feltételes atomi módosítás         |

### **A) Leállítási jelző**

```
import java.util.concurrent.atomic.AtomicBoolean;

class Worker implements Runnable {
    private final AtomicBoolean running =
        new AtomicBoolean(true);

    public void stop() {
        running.set(false);
    }

    @Override
    public void run() {
        while (running.get()) {
            // Érdemi munka
        }
    }
}
```

A `running.get()` és `running.set()` biztosítja a megfelelő memórialáthatóságot.

Viszont ez nem feltétlenül elegendő egy blokkoló szál leállításához.

```
while (running.get()) {
    queue.take();
}
```

Ha a queue üres, a szál a `take()` metódusban várakozik. Hiába állítjuk át a `running` értékét, a szál ettől még nem ébred fel.

| Leállítandó feladat               | Megfelelő mechanizmus                                     |
| --------------------------------- | --------------------------------------------------------- |
| Folyamatos számítást végez        | `AtomicBoolean` vagy interruption                         |
| `Thread.sleep()` közben vár       | Interruption                                              |
| `BlockingQueue.take()` közben vár | Interruption                                              |
| Egy közös feltételre vár          | Megfelelő állapotváltozás és értesítés, vagy interruption |

A PetShop pénztárosánál ezért különösen jó választás volt a megszakításalapú leállítás.

### **B) Egyszer végrehajtható művelet**

Tegyük fel, hogy több szál próbálja ugyanazt az erőforrást lefoglalni.

**Hibás megoldás:**

```
private final AtomicBoolean selected =
    new AtomicBoolean(false);

public boolean select() {
    if (!selected.get()) {
        selected.set(true);
        return true;
    }

    return false;
}
```

Hiába használunk atomic típust, két szál egyszerre kiolvashatja a `false` értéket.

**Helyes megoldás:**

```
public boolean select() {
    return selected.compareAndSet(false, true);
}
```

Ezzel eljutottunk az egyik legfontosabb atomic metódushoz.

## **5. compareAndSet() – CAS**

A *Compare-And-Set* egyetlen atomi műveletben ellenőrzi a jelenlegi értéket, és egyezés esetén módosítja azt.

```
boolean success = variable.compareAndSet(expected, newValue);
```

A működése logikailag:

```
if (currentValue == expected) {
    currentValue = newValue;
    return true;
}

return false;
```

A lényeg, hogy a valódi `compareAndSet()` esetében az ellenőrzés és a módosítás együtt atomi.

**Próbáld ki a compareAndSet() működését**

AtomicInteger aktuális értéke

# **10**

expected

newValue

compareAndSet(10, 20)

Művelet végrehajtása Visszaállítás

### **Két szál ugyanazt az erőforrást foglalja**

```
AtomicBoolean selected = new AtomicBoolean(false);
```

Mindkét szál ezt hívja:

```
selected.compareAndSet(false, true);
```

Egy lehetséges végrehajtási sorrend. Bármelyik szál nyerhet, de visszaállítás nélkül csak az egyik járhat sikerrel.

### **getAndSet() vagy compareAndSet()?**

Egy egyszeri foglalást így is megvalósíthatnánk:

```
public boolean select() {
    return !selected.getAndSet(true);
}
```

A `getAndSet(true)` mindig beállítja a `true` értéket, és visszaadja a korábbi értéket.

A `compareAndSet(false, true)` viszont csak akkor módosítja az értéket, ha az előzetes feltétel teljesül.

| Aktuális érték | `getAndSet(true)`   | `compareAndSet(false, true)` |
| -------------- | ------------------- | ---------------------------- |
| `false`        | `false`-t ad vissza | `true`-t ad vissza           |
| `true`         | `true`-t ad vissza  | `false`-t ad vissza          |

A két metódus visszatérési értékének jelentése különböző.

## **6. Mikor nem elegendő az AtomicInteger?**

### **A) Feltételes pénzfelvétel**

```
private final AtomicInteger balance =
    new AtomicInteger(10000);

public boolean withdraw(int amount) {
    if (balance.get() >= amount) {
        balance.addAndGet(-amount);
        return true;
    }

    return false;
}
```

Ez hibás, mert a feltétel és a módosítás két külön művelet.

Az atomic típus használata nem teszi automatikusan szálbiztossá az egész metódust.

### **Megoldás synchronized segítségével**

Ha ezt a megoldást választjuk, az atomic típusra már nincs feltétlenül szükség.

```
private int balance = 10000;

public synchronized boolean withdraw(int amount) {
    if (balance >= amount) {
        balance -= amount;
        return true;
    }

    return false;
}
```

Feltételezzük, hogy az egyenleg többi konkurens hozzáférése is ugyanazzal a monitorral védett.

### **Megoldás compareAndSet() segítségével**

```
private final AtomicInteger balance =
    new AtomicInteger(10000);

public boolean withdraw(int amount) {
    while (true) {
        int current = balance.get();

        if (current < amount) {
            return false;
        }

        if (balance.compareAndSet(
                current, current - amount)) {
            return true;
        }
    }
}
```

Ha a `get()` és a `compareAndSet()` között másik szál megváltoztatta az egyenleget, a CAS sikertelen, és újra megpróbáljuk.

**CAS-alapú pénzfelvétel**

Mindkét szál 8 000 Ft-ot szeretne felvenni.

Közös egyenleg

# **10 000 Ft**

**A szál**\
–

**B szál**\
–

1/6. lépésKezdőállapot

ElőzőKövetkező

Ez a CAS-ciklus nem egy külső eseményre várakozó polling ciklus, hanem egy konkurens módosítás újrapróbálkozása. Nagy versengés esetén azonban sok sikertelen próbálkozás történhet.

**A ZH-n ilyen összetett feltételes műveleteknél általában a synchronized megoldást ajánlom**, hacsak nem kérik kifejezetten az atomic típusok használatát.

### **B) Több összetartozó változó kezelése**

```
private final AtomicInteger availableSeats =
    new AtomicInteger(10);

private final AtomicInteger soldTickets =
    new AtomicInteger(0);
```

```
public boolean reserveSeat() {
    if (availableSeats.get() > 0) {
        availableSeats.decrementAndGet();
        soldTickets.incrementAndGet();

        return true;
    }

    return false;
}
```

Ennek két problémája is van:

- A rendelkezésre álló helyek ellenőrzése és csökkentése nem egyetlen atomi művelet.
- A két számláló módosítása sem történik együtt atomikusan.

Előfordulhat, hogy egy másik szál az egyik mező új értékét, a másiknak viszont még a régi értékét olvassa ki.

A kívánt összefüggés:

\\[ availableSeats + soldTickets = 10 \\]

### **Helyes megoldás**

```
private int availableSeats = 10;
private int soldTickets = 0;

public synchronized boolean reserveSeat() {
    if (availableSeats > 0) {
        availableSeats--;
        soldTickets++;

        return true;
    }

    return false;
}
```

Ha a két mező konzisztens együttes állapotát más szálnak is le kell kérdeznie, azt is ugyanazzal a zárral kell védeni.

Két külön atomic változó nem garantál közös tranzakciót.

## **7. AtomicLong**

Az `AtomicLong` lényegében ugyanazokat az alapvető lehetőségeket biztosítja, mint az `AtomicInteger`, de `long` értékeket tárol.

```
import java.util.concurrent.atomic.AtomicLong;

private final AtomicLong totalBytes =
    new AtomicLong(0);

public void processFile(long fileSize) {
    totalBytes.addAndGet(fileSize);
}
```

| Típus           | Maximális pozitív érték   |
| --------------- | ------------------------- |
| `AtomicInteger` | 2 147 483 647             |
| `AtomicLong`    | 9 223 372 036 854 775 807 |

Akkor használd, ha nagy számokat kell kezelni, például feldolgozott bájtok számát, nagyméretű tranzakciós összegeket vagy eseményszámlálókat.

Az atomic típusok nem védenek automatikusan a numerikus túlcsordulástól.

## **8. AtomicReference**

Az `AtomicReference<T>` egy objektumreferencia atomi kezelésére alkalmas.

```
import java.util.concurrent.atomic.AtomicReference;

AtomicReference<State> state =
    new AtomicReference<>(State.FINE);

state.set(State.PLAYFUL);

State current = state.get();

state.compareAndSet(State.PLAYFUL, State.SLEEPY);
```

Akkor lehet hasznos, ha nem primitív értéket, hanem objektumreferenciát szeretnénk szálbiztosan lecserélni.

### **Fontos korlátozás**

```
AtomicReference<ArrayList<String>> list =
    new AtomicReference<>(new ArrayList<>());

list.get().add("Anna");
```

Ez az `add()` művelet nem lesz automatikusan szálbiztos!

Az `AtomicReference` esetében a `compareAndSet()` referenciaazonosságot vizsgál, nem az objektumok `equals()` metódusát használja.

Ez kevésbé valószínű ZH-témakör, ezért elegendő, ha az alapelvét érted.

## **9. Atomic típusok és synchronized összehasonlítása**

| Tulajdonság                  | Atomic típus          | Synchronized                          |
| ---------------------------- | --------------------- | ------------------------------------- |
| Memórialáthatóság            | Igen                  | Igen, megfelelő szinkronizáció esetén |
| Egyedi növelés               | Igen                  | Igen                                  |
| Egyszeri feltételes foglalás | CAS                   | Igen                                  |
| Több változó közös védelme   | Önmagában nem         | Igen                                  |
| Tetszőleges kritikus szakasz | Nem                   | Igen                                  |
| Explicit monitor szükséges   | Nem                   | Igen                                  |
| Várakozó szál felébresztése  | Önmagában nem         | `wait()`/`notifyAll()` segítségével   |
| Egyszerű számláló kezelése   | Kifejezetten alkalmas | Alkalmas                              |

Az atomic típusok alapvető műveletei jellemzően hatékonyak, de nem igaz, hogy minden körülmények között gyorsabbak a `synchronized` megoldásoknál.

### **ZH-s döntési táblázat**

| Követelmény                           | Ajánlott megoldás                     |
| ------------------------------------- | ------------------------------------- |
| Aktuális látogatók száma              | `AtomicInteger`                       |
| Feldolgozott bájtok száma             | `AtomicLong`                          |
| Közös befejezési jelző                | `AtomicBoolean`                       |
| Egyszer lefoglalható objektum         | `compareAndSet()` vagy `synchronized` |
| Több összetartozó mező módosítása     | `synchronized`                        |
| Megosztott objektumreferencia cseréje | `AtomicReference`                     |
| Várakozás egy sorban érkező elemre    | `BlockingQueue`                       |
| Várakozás egy feltétel teljesülésére  | `wait()` és `notifyAll()`             |

## **10. Kapcsolat a PetShop beadandóval**

### **A) Látogatók számlálása – eredeti implementáció**

```
private AtomicInteger currentVisitors;
```

```
public void enterShop() {
    currentVisitors.incrementAndGet();
}

public void leaveShop() {
    currentVisitors.decrementAndGet();
}

public int getCurrentVisitors() {
    return currentVisitors.get();
}
```

Ez ideális felhasználása az `AtomicInteger` típusnak. A három művelet egymástól függetlenül kezelhető.&#x20;

PetShop.java



### **B) Állat kiválasztása – alternatív implementáció**

Az eredeti kódban:

```
protected boolean isSelected;

public synchronized boolean select() {
    if (!isSelected) {
        isSelected = true;
        return true;
    }

    return false;
}
```

Atomic típussal ugyanez:

```
private final AtomicBoolean isSelected =
    new AtomicBoolean(false);

public boolean select() {
    return isSelected.compareAndSet(false, true);
}

public boolean isSelected() {
    return isSelected.get();
}
```

Ez lehetővé tenné, hogy az állat kiválasztása ne használja ugyanazt a monitort, mint az állapotfrissítése.

Az eredeti beadandó azonban kifejezetten szinkronizált `select()` metódust kért, ezért ott nem szabad önkényesen lecserélni.

### **C) Bevétel kezelése – alternatív implementáció**

```
private final AtomicInteger revenue =
    new AtomicInteger(0);

public void processCheckout(CheckoutRequest request) {
    int price = request.getPet().getPrice();

    revenue.addAndGet(price);

    System.out.println("Sikeres vásárlás");
}

public int getRevenue() {
    return revenue.get();
}
```

Ez a bevételszámlálót szálbiztosan kezeli, de már nem garantálja a teljes tranzakció és a konzolra írás egymáshoz viszonyított atomi végrehajtását.

Az eredeti követelmény itt is synchronized metódust írt elő.

### **D) A család hazaindulási jelzése**

Lehetne egy ilyen mezőnk:

```
AtomicBoolean familyFinished =
    new AtomicBoolean(false);
```

De a gyerekeknek akkor folyamatosan ellenőrizniük kellene az értékét, vagy egy másik várakozási mechanizmust kellene használniuk.

```
while (!familyFinished.get()) {
    // Tevékeny várakozás – kerülendő
}
```

Ezért a beadandóban erre jobb megoldás volt a `BlockingQueue<Boolean>`:

```
familyFinished.take();
```

**Az atomic típus a szálbiztos állapotkezelés eszköze, nem általános célú várakozási és kommunikációs mechanizmus.**

## **11. JavaDocs gyorskeresés**

A vizsgán ezekre az osztálynevekre keress rá:

| Dokumentáció                                                                                                                                                        | Fontos metódusok                                |
| ------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------- |
| [AtomicInteger](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicInteger.html?utm_source=chatgpt.com)                 | `incrementAndGet`, `addAndGet`, `compareAndSet` |
| [AtomicBoolean](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicBoolean.html?utm_source=chatgpt.com)                 | `get`, `set`, `compareAndSet`                   |
| [AtomicLong](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicLong.html?utm_source=chatgpt.com)                       | `getAndAdd`, `addAndGet`                        |
| [AtomicReference](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicReference.html?utm_source=chatgpt.com)             | `get`, `set`, `compareAndSet`                   |
| [java.util.concurrent.atomic](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/package-summary.html?utm_source=chatgpt.com) | Csomagáttekintés                                |

Különösen a `Returns` részt figyeld, ha nem emlékszel arra, hogy egy metódus a módosítás előtti vagy utáni értéket adja vissza.

# **4. lecke – Tudásellenőrzés**

## **Elméleti mini ZH**

0/5

**1. Mi lesz a és b értéke?**

AtomicInteger x = new AtomicInteger(10);\
int a = x.getAndIncrement();\
int b = x.addAndGet(5);

a = 11, b = 16

a = 10, b = 16

a = 10, b = 15

a = 11, b = 15



**2. Garantáltan atomi növelés-e a következő kód?**

counter.set(counter.get() + 1);

Igen, mert mindkét metódus atomi.

Nem, mert a teljes művelet két külön atomi hozzáférésből áll.

Igen, ha a counter final.

Nem, mert az AtomicInteger nem szálbiztos.



**3. Mi lesz a két visszatérési érték?**

AtomicBoolean flag = new AtomicBoolean(false);\
boolean a = flag.compareAndSet(false, true);\
boolean b = flag.compareAndSet(false, true);

true, true

false, false

true, false

false, true



**4. Elegendő-e két összetartozó számlálót AtomicInteger típussal tárolni ahhoz, hogy az együttes módosításuk atomi legyen?**

Igen, mindig.

Igen, ha mindkét mező final.

Nem, a két mező módosítása külön atomi művelet.

Igen, ha ugyanabban a metódusban vannak.



**5. Egy worker üres BlockingQueue take() metódusában vár. Mi történik, ha a Main false-ra állítja a worker AtomicBoolean running jelzőjét?**

A worker azonnal leáll.

A take() InterruptedException-t dob.

A take() null értéket ad vissza.

A worker ettől még továbbra is várakozhat.



Válaszok ellenőrzéseÚjrakezdés

## **Gyakorlati feladat – Parkolóhely foglalása**

Adott a következő osztály:

```
class ParkingSpot {
    private boolean occupied = false;

    public boolean reserve() {
        if (!occupied) {
            occupied = true;
            return true;
        }

        return false;
    }

    public void release() {
        occupied = false;
    }

    public boolean isOccupied() {
        return occupied;
    }
}
```

Több autó szála egyszerre próbálhatja lefoglalni ugyanazt a parkolóhelyet. Feltételezzük, hogy a `release()` metódust csak az aktuális foglalás jogos tulajdonosa hívja meg.

Feladatod:

1. Használj `AtomicBoolean` típust.
2. Ne használj `synchronized` metódust vagy blokkot.
3. Biztosítsd, hogy egy szabad parkolóhelyet egyszerre csak egy autó foglalhasson le.
4. Implementáld mindhárom metódust.
5. Egészítsd ki egy `AtomicInteger` számlálóval, amely az összes sikeres foglalás számát tartalmazza. Gondold át, hogy a foglaltság és a számláló együttes módosítása atomi lesz-e.

A leckében szereplő kódrészletek szemléltető példák, külön nem futtattam le őket.

**A következő lecke: Deadlock és zárolási sorrend.** Megvizsgáljuk a beágyazott synchronized blokkokat, a körkörös függőségeket, a holtpont felismerését és megelőzését, valamint a thread starvation deadlock kialakulását.

# **5. lecke – Deadlock és zárolási sorrend**

3\. fázis – Részletes tanulás5/14. lecke

A deadlock (holtpont) az egyik legveszélyesebb konkurens programozási hiba, mert a program nem feltétlenül dob kivételt, hanem egyszerűen nem halad tovább.

A ZH-n nemcsak a klasszikus, két zárból álló holtpontot kell felismerned, hanem a szálak közötti kommunikációból és a rosszul megválasztott thread poolból eredő holtpontokat is.

## **1. Mi a deadlock?**

Deadlock akkor alakul ki, amikor két vagy több szál olyan erőforrásra vagy eseményre vár, amelyet csak egy másik, szintén várakozó szál tudna biztosítani.

A legegyszerűbb esetben:

- A szál birtokolja az első zárat, és vár a másodikra.
- B szál birtokolja a második zárat, és vár az elsőre.
- Egyik sem engedi el a saját zárát, amíg nem tud továbbhaladni.

Birtokolt zár

Várakozás

## **2. A klasszikus deadlock-példa**

Pontosan a vizsgajegyzetedben szereplő esetet vizsgáljuk meg.

```
class Example {
    private final Object a = new Object();
    private final Object b = new Object();

    public void method1() {
        synchronized (a) {
            synchronized (b) {
                // Munka
            }
        }
    }

    public void method2() {
        synchronized (b) {
            synchronized (a) {
                // Munka
            }
        }
    }
}
```

Main:

```
Example example = new Example();

Thread t1 = new Thread(() -> example.method1());
Thread t2 = new Thread(() -> example.method2());

t1.start();
t2.start();
```

### **Hogyan alakulhat ki a holtpont?**

**Deadlock szimuláció**

1/5. lépés

**Thread 1**

Elindul

**Thread 2**

Elindul

**a monitor**

Szabad

**b monitor**

Szabad

Kezdetben mindkét zár szabad.

ElőzőKövetkező

Fontos, hogy a deadlock **nem garantált minden futtatáskor**. Előfordulhat, hogy az első szál mindkét zárat megszerzi és elengedi, mielőtt a második megszerezné b-t.

Ettől a program még hibás, mert létezik olyan végrehajtási sorrend, amely holtponthoz vezet.

## **3. A deadlock négy szükséges feltétele**

Ezeket Coffman-feltételeknek nevezzük a klasszikus erőforrás-alapú deadlock modellben.

| Feltétel         | Jelentés                                             |
| ---------------- | ---------------------------------------------------- |
| Mutual exclusion | Egy erőforrást egyszerre csak egy szál birtokolhat   |
| Hold and wait    | A szál egy erőforrást birtokolva vár egy másikra     |
| No preemption    | Az erőforrás nem vehető el egyszerűen a birtokosától |
| Circular wait    | Körkörös várakozás alakul ki                         |

A klasszikus példánkban mind a négy feltétel teljesül.

A holtpont megelőzéséhez elegendő valamelyik szükséges feltételt megszüntetni.

A Java ZH-n a leggyakoribb megoldás a körkörös várakozás lehetőségének megszüntetése.

## **4. Deadlock megelőzése – egységes zárolási sorrend**

A klasszikus példát nagyon egyszerűen javíthatjuk.

```
public void method1() {
    synchronized (a) {
        synchronized (b) {
            // Munka
        }
    }
}

public void method2() {
    synchronized (a) {
        synchronized (b) {
            // Munka
        }
    }
}
```

Most mindkét metódus először `a`-t, majd `b`-t zárolja.

Miért működik?

Ha Thread 1 már megszerezte `a`-t, Thread 2 nem tudja megszerezni azt, ezért még `b`-t sem próbálja zárolni. Így Thread 1 megszerezheti `b`-t, elvégezheti a feladatát, majd elengedheti mindkét monitort.

**ZH-szabály: ha több zárat kell egyszerre birtokolni, minden érintett kódrészben ugyanazt a zárolási sorrendet használd.**

## **5. Deadlock valószerű példán – Banki átutalás**

Tegyük fel, hogy két bankszámla között szeretnénk átutalni.

```
class Account {
    private int balance;

    public Account(int balance) {
        this.balance = balance;
    }

    public boolean transferTo(Account other, int amount) {
        synchronized (this) {
            synchronized (other) {
                if (balance >= amount) {
                    balance -= amount;
                    other.balance += amount;
                    return true;
                }

                return false;
            }
        }
    }
}
```

A pozitív átutalási összegeket feltételező implementáció megvédi mindkét egyenleget, azonban deadlock alakulhat ki.

```
Account a = new Account(10000);
Account b = new Account(10000);

Thread t1 = new Thread(() -> a.transferTo(b, 1000));
Thread t2 = new Thread(() -> b.transferTo(a, 2000));

t1.start();
t2.start();
```

| Szál     | Első zár | Második zár |
| -------- | -------- | ----------- |
| Thread 1 | a        | b           |
| Thread 2 | b        | a           |

Ez pontosan ugyanaz a holtpont, mint az előző példában, csak kevésbé nyilvánvaló a forráskódban.

### **Megoldás egyedi azonosító alapján**

Minden számlának adjunk egy egyedi, változatlan azonosítót, és mindig a kisebb azonosítójú számlát zároljuk először.

```
class Account {
    private final int id;
    private int balance;

    public Account(int id, int balance) {
        this.id = id;
        this.balance = balance;
    }

    public boolean transferTo(Account other, int amount) {
        if (amount <= 0) {
            return false;
        }

        Account first = this.id < other.id ? this : other;
        Account second = this.id < other.id ? other : this;

        synchronized (first) {
            synchronized (second) {
                if (balance >= amount) {
                    balance -= amount;
                    other.balance += amount;
                    return true;
                }

                return false;
            }
        }
    }
}
```

Feltételezzük, hogy minden különböző számla egyedi azonosítóval rendelkezik.

Mindegy, hogy milyen irányban utalunk, a zárolási sorrend azonos lesz.

Ez a technika alkalmazható két jármű, két raktár, két játékos vagy bármilyen két megosztott objektum közötti tranzakcióhoz.

## **6. Deadlock blokkoló műveletek miatt**

Nem szükséges két beágyazott synchronized blokk ahhoz, hogy holtpont keletkezzen.

Nézzük meg a következő implementációt:

```
import java.util.concurrent.*;

class Storage {
    private final BlockingQueue<String> queue =
        new LinkedBlockingQueue<>();

    public synchronized void addItem(String item)
            throws InterruptedException {

        queue.put(item);
    }

    public synchronized String getItem()
            throws InterruptedException {

        return queue.take();
    }
}
```

Ha a queue üres, és a consumer előbb hívja meg a `getItem()` metódust:

A consumer egy elemet vár, miközben a producer nem tud elemet behelyezni, mert a consumer birtokolja a `Storage` monitorát.

### **Javítás**

```
public void addItem(String item)
        throws InterruptedException {

    queue.put(item);
}

public String getItem()
        throws InterruptedException {

    return queue.take();
}
```

A `BlockingQueue` saját maga biztosítja a szükséges szálbiztonságot.

### **Mely műveletekkel kell különösen vigyázni?**

| Művelet                    | Miért veszélyes zár birtokában?             |
| -------------------------- | ------------------------------------------- |
| `BlockingQueue.take()`     | Elemre várhat                               |
| `BlockingQueue.put()`      | Szabad kapacitásra várhat                   |
| `Future.get()`             | Másik feladatra várhat                      |
| `Thread.join()`            | Másik szál befejeződésére vár               |
| `Thread.sleep()`           | Feleslegesen hosszú ideig tarthatja a zárat |
| Másik synchronized metódus | További monitor megszerzését igényelheti    |
| `lock.lock()`              | Másik explicit zárra várhat                 |

Ezek használata nem automatikusan hibás egy kritikus szakaszon belül, de mindig ellenőrizni kell a függőségeket.

## **7. Deadlock a Future.get() miatt**

A következő kódban csak egyetlen zárunk van, mégis kialakulhat holtpont.

```
import java.util.concurrent.*;

class Example {
    private final Object lock = new Object();

    public void calculate(ExecutorService pool)
            throws InterruptedException, ExecutionException {

        synchronized (lock) {
            Future<Integer> future = pool.submit(() -> {
                synchronized (lock) {
                    return 42;
                }
            });

            System.out.println(future.get());
        }
    }
}
```

A probléma:

- A hívó szál megszerzi a `lock` monitorát.
- Bead egy feladatot az executorba.
- A `future.get()` segítségével várja a feladat eredményét.
- A worker szál megpróbálja megszerezni ugyanazt a monitort.
- A hívó szál nem engedi el a monitort, amíg a worker nem végez.
- A worker nem végezhet, amíg nem kapja meg a monitort.

### **Javítás**

Ha nincs egyéb szinkronizációs követelmény:

```
public void calculate(ExecutorService pool)
        throws InterruptedException, ExecutionException {

    Future<Integer> future = pool.submit(() -> {
        synchronized (lock) {
            return 42;
        }
    });

    System.out.println(future.get());
}
```

A hívó szál már nem birtokolja a worker számára szükséges zárat, miközben várakozik.

## **8. Thread starvation deadlock**

Ez a ZH-n különösen fontos, mert a PetShop beadandóban is szerepelt.

A probléma nem feltétlenül monitorokból ered, hanem abból, hogy az executor összes worker szála foglalt, miközben a futó feladatok olyan további feladatokra várnak, amelyek még nem tudtak elindulni.

### **Egyszerű példa**

```
ExecutorService pool = Executors.newFixedThreadPool(1);

Future<Integer> outer = pool.submit(() -> {

    Future<Integer> inner = pool.submit(() -> {
        return 42;
    });

    return inner.get();
});

System.out.println(outer.get());
```

**ExecutorService – 1 worker**

**Outer task**

inner.get()-ben várakozik

Nincs szabad worker.

**Feladatok várakozási sora**

Inner task – return 42

Nem tud elindulni, amíg az outer task foglalja a workert.

Thread starvation deadlock

Ebben az egyszerű példában egy kétszálas pool megoldja a problémát:

```
ExecutorService pool = Executors.newFixedThreadPool(2);
```

De általánosan nem garantált, hogy a pool méretének növelése minden ilyen problémát megszüntet. A feladatok függőségeit is vizsgálni kell.

### **Kapcsolat a PetShop beadandóval**

Az eredeti Main-ben:

```
int threadCount =
    pets.size() +
    parents.size() +
    children.size() +
    1;

ExecutorService pool =
    Executors.newFixedThreadPool(threadCount);
```

Összesen:

| Feladat   | Darabszám |
| --------- | --------- |
| Állatok   | 9         |
| Pénztáros | 1         |
| Szülők    | 3         |
| Gyerekek  | 9         |
| Összesen  | 22        |

Az eredeti kód minden szereplő számára elegendő worker szálat biztosít.&#x20;

Main.java



**PetShop – Thread pool kapacitása**

Pool mérete

# **13**

1

10

13

22

Kezdetben workerhez rendelt feladatok

Cashier

Pet 1

Pet 2

Pet 3

Pet 4

Pet 5

Pet 6

Pet 7

Pet 8

Pet 9

Anna

Nina

Petra

Várakozó feladatok

Jancsi

Csilla

Alíz

Zsófi

Enikő

Pálma

Róbert

Péter

Laci

A szülők várnak a gyerekekre, de a gyerekek nem kapnak worker szálat.

A beadási sorrendet és a kezdeti kapacitást szemléltetjük, normál feladatvégrehajtást feltételezve.

A 22 szál nem feltétlenül a legkisebb működő poolméret, de egyszerűen garantálja, hogy minden szereplő elindulhat.

A vizsgán egy ilyen kis, előre ismert számú, egymásra várakozó szereplőt tartalmazó szimulációnál ez jó megközelítés.

## **9. Megakadályozható-e a deadlock megszakítással?**

Ez attól függ, hogy milyen műveletben várakozik a szál.

| Várakozási művelet                   | Megszakítható?                           |
| ------------------------------------ | ---------------------------------------- |
| Monitor megszerzése (`synchronized`) | Nem közvetlenül                          |
| `Thread.sleep()`                     | Igen                                     |
| `BlockingQueue.take()`               | Igen                                     |
| `BlockingQueue.put()`                | Igen                                     |
| `Future.get()`                       | Igen                                     |
| `Thread.join()`                      | Igen                                     |
| `Object.wait()`                      | Igen                                     |
| `ReentrantLock.lock()`               | Nem megszakítható zárszerzésként működik |
| `ReentrantLock.lockInterruptibly()`  | Igen                                     |

Ha két szál egymás synchronized monitorára vár, a következő általában nem oldja fel a holtpontot:

```
t1.interrupt();
t2.interrupt();
```

A monitor megszerzésére váró szál nem dob emiatt automatikusan `InterruptedException`-t.

Ezért is fontos a holtpont megelőzése, nem elegendő arra számítani, hogy a Main majd megszakítja a szálakat.

### **Alternatíva ReentrantLock segítségével**

Ezzel részletesebben a 11. leckében foglalkozunk.

```
import java.util.concurrent.locks.ReentrantLock;

ReentrantLock lock = new ReentrantLock();

if (lock.tryLock()) {
    try {
        // Kritikus szakasz
    } finally {
        lock.unlock();
    }
}
```

A `tryLock()` lehetővé teszi, hogy sikertelen zárszerzés esetén más műveletet végezzünk, ahelyett, hogy határozatlan ideig várakoznánk.

Önmagában azonban a `ReentrantLock` használata sem garantál deadlockmentességet.

## **10. Deadlock, starvation, livelock és blocking**

Ezeket a fogalmakat fontos megkülönböztetni.

**Blocking – Normál várakozás**

Egy szál várakozik, de egy másik szál később lehetővé teheti a továbbhaladását.

Példa: a pénztáros üres fizetési sorra vár.

**Deadlock – Holtpont**

A szálak körkörösen egymásra várnak, ezért egyikük sem tud továbbhaladni.

**Starvation – Kiéheztetés**

A program működik, de egy adott szál tartósan nem jut hozzá a szükséges erőforráshoz.

Például egy alacsony prioritású feladatot mindig megelőznek a magasabb prioritásúak.

**Livelock – Élő holtpont**

A szálak nem blokkoltak, folyamatosan reagálnak egymásra, mégsem érnek el előrehaladást.

Olyan, mint amikor két ember egy folyosón mindig ugyanabba az irányba lép félre, hogy elengedje a másikat.

| Jelenség        | A szálak dolgoznak?       | Van érdemi előrehaladás?  |
| --------------- | ------------------------- | ------------------------- |
| Normál blocking | A várakozó szál nem       | Lehetséges                |
| Deadlock        | Az érintett szálak várnak | Nincs                     |
| Starvation      | Más szálak igen           | Az érintett szálnál nincs |
| Livelock        | Igen                      | Nincs                     |
| Busy waiting    | Folyamatosan ellenőriznek | A feltételtől függ        |

## **11. Hogyan kereshetsz deadlockot egy nagyobb programban?**

A ZH-n a következő módszert használd.

**1. Azonosítsd a zárakat.** Keresd meg a `synchronized` metódusokat, blokkokat és explicit lockokat. Írd fel, hogy pontosan mely objektumokat zárolják.

**2. Azonosítsd a várakozásokat.** Keresd meg a `take()`, `put()`, `get()`, `join()`, `wait()` és egyéb blokkoló műveleteket.

**3. Vizsgáld meg, hogy a várakozás feloldásához melyik szálnak kell dolgoznia.** Ellenőrizd, hogy annak a szálnak szüksége van-e egy már foglalt zárra vagy workerre.

**4. Keress körkörös függőségeket.** Például A vár B-re, B vár C-re, C pedig A-ra.

**5. Ellenőrizd a thread pool kapacitását.** Minden olyan feladat el tud-e indulni, amelyre a többi feladat vár?

### **Például a PetShop függőségei**

A szülő és a gyerek látszólag egymásra várnak. Mégsem alakul ki szükségszerűen deadlock, mert a műveletek megfelelő sorrendben történnek.

A gyerek **előbb elküldi a kiválasztott állatot, és csak utána várja a hazaindulást**.

Ha felcserélnénk a két sort:

```
// Hibás sorrend
parent.awaitFamilyFinished();
parent.addSelectedPet(selectedPet);
```

A szülő várna a gyermek választására, a gyermek pedig várna a szülő hazaindulási jelzésére.

Ebben az esetben még 22 worker szállal is holtpont alakulna ki.

## **12. JavaDocs és hibakeresés**

| Mit keresel?              | Dokumentáció                                                                                                                                       |
| ------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------- |
| Monitorok működése        | [JLS – Synchronization](https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html?utm_source=chatgpt.com#jls-17.1)                            |
| Szálak állapotai          | [Thread.State](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Thread.State.html?utm_source=chatgpt.com)                    |
| Megszakítható zárszerzés  | [ReentrantLock](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/locks/ReentrantLock.html?utm_source=chatgpt.com) |
| Blokkoló műveletek        | [BlockingQueue](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/BlockingQueue.html?utm_source=chatgpt.com)       |
| Thread pool működése      | [Executors](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/Executors.html?utm_source=chatgpt.com)               |
| Deadlock diagnosztizálása | [ThreadMXBean](https://docs.oracle.com/en/java/javase/21/docs/api/java.management/java/lang/management/ThreadMXBean.html?utm_source=chatgpt.com)   |

Ha egy Java-program fut, de nem halad tovább, fejlesztés közben a `jstack` eszköz is hasznos lehet.

```
jps
jstack <PID>
```

A thread dump megmutathatja, hogy mely szálak milyen monitorokat birtokolnak, és mire várakoznak. Bizonyos monitor- és lockalapú deadlockokat automatikusan is felismerhet. A logikai függőségekből vagy thread pool kapacitásából eredő holtpontokat viszont neked kellhet azonosítanod.

# **5. lecke – Tudásellenőrzés**

## **Elméleti mini ZH**

0/5

**1. Mikor alakulhat ki deadlock az alábbi kódban?**

// Thread 1\
synchronized (a) {\
&#x20;   synchronized (b) { }\
}\
\
// Thread 2\
synchronized (b) {\
&#x20;   synchronized (a) { }\
}

Minden futtatáskor.

Ha mindkét szál megszerzi az első zárát, mielőtt megszerezné a másodikat.

Soha, mert a synchronized szálbiztos.

Csak akkor, ha sleep() is szerepel a kódban.



**2. Hogyan előzhető meg az előző holtpont?**

Mindkét metódusban azonos sorrendben szerezzük meg a zárakat.

Minden változót AtomicInteger típusúvá alakítunk.

Thread.sleep(1000) hívást teszünk a blokkokba.

Minden metódust static típusúvá alakítunk.



**3. Mi történik, ha egy egyszálas fixed pool feladata ugyanabba a poolba bead egy új feladatot, majd meghívja annak get() metódusát?**

A pool automatikusan új szálat hoz létre.

Az új feladat azonnal végrehajtódik.

Thread starvation deadlock keletkezhet.

A Future automatikusan null értéket ad vissza.



**4. Feloldható-e garantáltan két synchronized monitorra váró szál holtpontja interrupt() hívásokkal?**

Igen, mindkét monitor automatikusan felszabadul.

Igen, InterruptedException keletkezik.

Nem, a synchronized monitor megszerzésére várás nem ilyen módon megszakítható.

Csak akkor, ha mindkét szál Runnable.



**5. Melyik jelenség esetén működnek aktívan a szálak, de egymásra reagálva nem érnek el előrehaladást?**

Deadlock

Livelock

Normál blocking

Thread confinement



Válaszok ellenőrzéseÚjrakezdés

## **Gyakorlati feladat – Deadlock felismerése és javítása**

Adott egy éttermi szimuláció következő részlete:

```
import java.util.concurrent.*;

class Restaurant {
    private final BlockingQueue<String> orders =
        new LinkedBlockingQueue<>();

    private int completedOrders = 0;

    public synchronized void placeOrder(String order)
            throws InterruptedException {

        orders.put(order);
    }

    public synchronized void prepareOrder()
            throws InterruptedException {

        String order = orders.take();

        Thread.sleep(2000);

        completedOrders++;

        System.out.println(order + " elkészült");
    }

    public synchronized int getCompletedOrders() {
        return completedOrders;
    }
}
```

Több szakács és több vendég szála használja ugyanazt a `Restaurant` objektumot.

**Feladatod:**

1. Azonosítsd, hogyan alakulhat ki deadlock.
2. Magyarázd el, miért problémás a `Thread.sleep()` elhelyezése.
3. Minimalizáld a kritikus szakaszokat.
4. Tartsd meg a `completedOrders` mező szálbiztosságát.
5. Ne használj tevékeny várakozást.

A leckében szereplő kódrészletek oktatási példák, külön nem futtattam le őket.

**A következő lecke: ExecutorService és thread pool.** Részletesen megvizsgáljuk a fixed és cached pool működését, az `execute()` és `submit()` különbségét, a feladatok sorba állítását, valamint a `shutdown()`, `shutdownNow()` és `awaitTermination()` helyes használatát.

# **6. lecke – ExecutorService és thread pool**

3\. fázis – Részletes tanulás6/14. lecke

Ez szinte biztos ZH-témakör. A legfontosabb, hogy értsd a fixed és cached thread pool közötti különbséget, a feladatok beadását, a megfelelő poolméret kiválasztását és a szabályos leállítást.

## **1. Mi az a thread pool?**

Hagyományos szálkezelésnél minden feladathoz külön hozhatunk létre szálat.

```
Thread t1 = new Thread(new Worker());
Thread t2 = new Thread(new Worker());

t1.start();
t2.start();
```

Az `ExecutorService` használatakor ehelyett feladatokat adunk be egy végrehajtónak.

```
import java.util.concurrent.*;

ExecutorService pool = Executors.newFixedThreadPool(2);

pool.submit(new Worker());
pool.submit(new Worker());
```

A thread pool kezeli a worker szálakat, amelyek a beadott feladatokat végrehajtják. Egy worker szál élete során több különböző feladatot is végrehajthat.

Hat feladat végrehajtása három újrafelhasználható worker szállal, egy lehetséges feladatelosztásban.

### **A legfontosabb különbség**

A feladatok száma nem feltétlenül egyezik meg a szálak számával.

Lehet például 100 feladatunk, amelyeket összesen négy worker szál hajt végre.

| Fogalom           | Jelentés                                                        |
| ----------------- | --------------------------------------------------------------- |
| `Runnable`        | Eredmény nélküli feladat                                        |
| `Callable<T>`     | Eredményt visszaadó feladat                                     |
| `Thread`          | Végrehajtási szál                                               |
| `ExecutorService` | Feladatok végrehajtását szervező interfész                      |
| `Executors`       | Executorok létrehozását segítő osztály                          |
| `Future<T>`       | Egy beadott feladat eredményének és állapotának reprezentációja |

## **2. Fixed thread pool**

```
ExecutorService pool = Executors.newFixedThreadPool(3);
```

Ez egy olyan thread poolt hoz létre, amely legfeljebb három worker szállal hajtja végre a beadott feladatokat.

Ha mindhárom szál foglalt, a további feladatok az executor várakozási sorába kerülnek.

```
for (int i = 0; i < 10; i++) {
    pool.submit(new Worker());
}
```

Nem jön létre tíz worker szál. A három worker dolgozza fel a tíz feladatot.

**Fixed thread pool – interaktív szimuláció**

Feladatok száma

**10**

Worker szálak száma

**3**

Executors.newFixedThreadPool(3)

Worker szálak

**Worker 1**\
Task 1

**Worker 2**\
Task 2

**Worker 3**\
Task 3

Várakozási sor

Task 4

Task 5

Task 6

Task 7

Task 8

Task 9

Task 10

Befejezett feladatok

**0/10**

&#x20;ÚjrakezdésFeladatok befejezése

Egyszerűsített modell, azonos hosszúságú és egymástól független feladatokkal. A valóságban a workerek különböző időpontokban végezhetnek.

### **Mikor használjuk?**

Akkor célszerű fixed thread poolt használni, ha korlátozni szeretnénk az egyszerre működő worker szálak számát, vagy előre tudjuk, hogy hány egymással párhuzamosan működő szereplőre van szükségünk.

### **Előnyei és hátrányai**

| Előny                          | Hátrány                                             |
| ------------------------------ | --------------------------------------------------- |
| Korlátozott szálmennyiség      | A feladatok várakozhatnak                           |
| Szálak újrafelhasználása       | Blokkoló feladatok elfoglalhatják az összes workert |
| Tervezhető erőforrás-használat | Nagyon sok beadott feladat felhalmozódhat           |
| Egyszerű konfiguráció          | Thread starvation deadlock alakulhat ki             |

A `newFixedThreadPool()` gyakorlatilag korlátlan kapacitású belső feladatsort használ. A worker szálak száma korlátozott, a várakozó feladatoké viszont nem a megadott poolmérettel van korlátozva.

## **3. Cached thread pool**

```
ExecutorService pool = Executors.newCachedThreadPool();
```

A cached thread pool dinamikusan kezeli a worker szálak számát.

Új feladat érkezésekor:

1. Ha van újrafelhasználható szabad worker, megpróbálja azt használni.
2. Ha nincs szabad worker, új szálat hozhat létre.
3. A hosszabb ideje kihasználatlan workereket megszünteti.

A standard cached thread pool 60 másodpercig kihasználatlan szálakat szüntet meg.

### **Fontos pontosítás**

**Nem igaz, hogy a cached thread pool minden feladathoz új szálat hoz létre.**

Éppen az a lényege, hogy a korábban létrehozott szálakat lehetőség szerint újrafelhasználja.

A cached pool alapértelmezésben `SynchronousQueue`-t használ a feladatok átadására, nem olyan felhalmozódó várakozási sort, mint a fixed pool.

### **Mi a veszélye?**

```
ExecutorService pool = Executors.newCachedThreadPool();

for (int i = 0; i < 100000; i++) {
    pool.submit(() -> {
        try {
            Thread.sleep(10000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    });
}
```

Ha a feladatok hosszú ideig foglalják a workereket, a pool rendkívül sok szálat próbálhat létrehozni.

Ez jelentős memóriahasználatot, ütemezési többletköltséget, akár erőforrás-kimerülést is okozhat.

## **4. Fixed vs. cached thread pool**

**A két pool összehasonlítása**

Fixed (3)Cached

Egyszerre érkező hosszú feladatok

**8**

Foglalt workerek

# **3**

Várakozó feladatok

# **5**

Worker 1

Worker 2

Worker 3

Task 4 vár

Task 5 vár

Task 6 vár

Task 7 vár

Task 8 vár

A workerek száma korlátozott. A többi feladatnak várakoznia kell.

Feltételezzük, hogy a feladatok még nem fejeződtek be, és elegendő rendszererőforrás áll rendelkezésre.

| Tulajdonság                           | Fixed                           | Cached                                        |
| ------------------------------------- | ------------------------------- | --------------------------------------------- |
| Szálak száma                          | Rögzített felső határ           | Dinamikusan változó                           |
| Szálak újrafelhasználása              | Igen                            | Igen                                          |
| Feladatok várakozási sora             | Van                             | Közvetlen átadás                              |
| Új szál minden foglalt worker esetén  | Nem, a korlát elérése után      | Létrehozhat                                   |
| Kihasználatlan workerek megszüntetése | Alapértelmezésben nem           | Igen                                          |
| Starvation deadlock veszélye          | Jelentős blokkoló függőségeknél | A rögzített poolméretből eredő veszély kisebb |
| Túlzott szálmennyiség veszélye        | Kisebb                          | Jelentős                                      |

### **Melyiket válaszd a ZH-n?**

| Feladat                                  | Ajánlott                                          |
| ---------------------------------------- | ------------------------------------------------- |
| Pontosan öt worker dolgozhat             | Fixed                                             |
| Száz független számítási feladat         | Fixed                                             |
| Ismert számú, egymásra várakozó szereplő | Megfelelő méretű fixed                            |
| Változó számú, rövid aszinkron feladat   | Cached is megfelelő lehet                         |
| Sok, hosszú ideig blokkoló feladat       | Gondosan méretezett pool vagy elkülönített poolok |
| PetShop beadandó                         | Fixed(22) vagy megfelelő cached                   |

## **5. execute() és submit()**

Mindkét metódus feladatok beadására használható, de eltérő lehetőségeket biztosítanak.

### **execute()**

```
pool.execute(new Worker());
```

Szignatúrája:

```
void execute(Runnable command)
```

Nem ad vissza `Future` objektumot.

Akkor használhatjuk, ha nem kell külön nyomon követnünk a feladat eredményét vagy befejeződését.

### **submit()**

```
Future<?> future = pool.submit(new Worker());
```

A legfontosabb overloadjai:

```
Future<?> submit(Runnable task)

<T> Future<T> submit(Callable<T> task)

<T> Future<T> submit(Runnable task, T result)
```

Az utolsó overload segítségével egy `Runnable` sikeres befejezésekor egy előre megadott értéket kaphatunk vissza.

```
Future<String> future = pool.submit(
    () -> System.out.println("Working"),
    "Finished"
);

System.out.println(future.get()); // Finished
```

### **Összehasonlítás**

| Tulajdonság                   | execute()                    | submit()   |
| ----------------------------- | ---------------------------- | ---------- |
| Runnable fogadása             | Igen                         | Igen       |
| Callable fogadása             | Nem                          | Igen       |
| Future visszaadása            | Nem                          | Igen       |
| Konkrét feladat megvárása     | Nincs közvetlen lehetőség    | `get()`    |
| Konkrét feladat törlése       | Nincs Future-alapú lehetőség | `cancel()` |
| Feladat eredményének lekérése | Nem                          | Igen       |

### **Kivételkezelési különbség**

```
pool.execute(() -> {
    throw new RuntimeException("Hiba");
});
```

A standard thread pool esetében a nem kezelt kivétel eljuthat a worker szál uncaught exception handleréhez.

Ezzel szemben:

```
Future<?> future = pool.submit(() -> {
    throw new RuntimeException("Hiba");
});

future.get();
```

A kivételt a `Future` tárolja, és a `get()` egy `ExecutionException` kivételt dob, amelynek az eredeti kivétel az oka.

**ZH-csapda:** ha `submit()`-ot használsz, de soha nem vizsgálod meg a visszaadott Future-t, előfordulhat, hogy nem veszed észre a feladatban keletkezett hibát.

## **6. ExecutorService leállítása**

Ez a lecke egyik legfontosabb része.

### **shutdown()**

```
pool.shutdown();
```

A következő történik:

- Nem fogad el új feladatokat.
- A már futó feladatok tovább működhetnek.
- A korábban beadott, de még várakozó feladatokat is végrehajtja.
- Nem várja meg automatikusan a befejeződésüket.

### **shutdownNow()**

```
pool.shutdownNow();
```

A következő történik:

- Nem fogad el új feladatokat.
- Megpróbálja megszakítani a futó feladatokat.
- Nem indítja el a sorban maradt feladatokat.
- Visszaadja a végrehajtásra váró, el nem indított feladatok listáját.
- Nem garantálja azonnali leállásukat.

Szignatúrája:

```
List<Runnable> shutdownNow()
```

### **Vizuális összehasonlítás**

shutdown()shutdownNow()

Jelenleg futó feladatok

**Task 1**

Tovább futhat

**Task 2**

Tovább futhat

Korábban beadott, várakozó feladatok

**Task 3**

Még lefuthat

**Task 4**

Még lefuthat

**Task 5**

Még lefuthat

**Új feladat beadása**

Elutasítva

Rendezett leállítás: a már elfogadott feladatok végrehajtását engedélyezi.

### **Mi történik shutdown után új feladat beadásakor?**

```
pool.shutdown();

pool.submit(new Worker());
```

A standard executor alapértelmezett elutasítási stratégiája esetében `RejectedExecutionException` keletkezik.

Egy leállított executort nem lehet újraindítani. Új `ExecutorService` példányt kell létrehozni.

## **7. awaitTermination()**

```
boolean terminated =
    pool.awaitTermination(5, TimeUnit.SECONDS);
```

Szignatúrája:

```
boolean awaitTermination(long timeout, TimeUnit unit)
        throws InterruptedException
```

Megvárja, hogy az executor leálljon, leteljen az időkorlát, vagy megszakítsák a várakozó szálat.

| Visszatérési érték | Jelentés                                |
| ------------------ | --------------------------------------- |
| `true`             | Az executor teljesen leállt             |
| `false`            | Lejárt az időkorlát, de még nem állt le |

**Az awaitTermination() önmagában nem kezdeményezi a leállítást!**

Ezért az alábbi kód nem megfelelő:

```
pool.submit(new Worker());

pool.awaitTermination(5, TimeUnit.SECONDS);
```

A helyes sorrend véges feladatok esetén:

```
pool.submit(new Worker());

pool.shutdown();

pool.awaitTermination(5, TimeUnit.SECONDS);
```

### **TimeUnit**

Nem szükséges manuálisan milliszekundumokra átváltanunk az időt.

```
pool.awaitTermination(500, TimeUnit.MILLISECONDS);

pool.awaitTermination(5, TimeUnit.SECONDS);

pool.awaitTermination(1, TimeUnit.MINUTES);
```

## **8. isShutdown() és isTerminated()**

A két metódus nem ugyanazt jelenti.

```
pool.isShutdown();
pool.isTerminated();
```

| Állapot                                            | isShutdown() | isTerminated() |
| -------------------------------------------------- | ------------ | -------------- |
| Normál működés                                     | false        | false          |
| Leállítás kezdeményezve, még vannak futó feladatok | true         | false          |
| Teljes leállás                                     | true         | true           |

### **Hibás várakozás**

```
pool.shutdown();

while (!pool.isTerminated()) {
    // Várakozás
}
```

Ez tevékeny várakozás.

Helyette:

```
pool.shutdown();

pool.awaitTermination(10, TimeUnit.SECONDS);
```

## **9. Teljes program véges feladatokkal**

Nézzünk egy teljes, önálló példát.

```
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

class Worker implements Runnable {
    private final int id;

    public Worker(int id) {
        this.id = id;
    }

    @Override
    public void run() {
        try {
            Thread.sleep(1000);

            System.out.println(
                "Task " + id + " finished by " +
                Thread.currentThread().getName()
            );

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}

public class Main {
    public static void main(String[] args)
            throws InterruptedException {

        ExecutorService pool =
            Executors.newFixedThreadPool(3);

        for (int i = 0; i < 10; i++) {
            pool.submit(new Worker(i));
        }

        pool.shutdown();

        if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
            pool.shutdownNow();
        }
    }
}
```

### **Miért nincs szükség Future objektumokra?**

Mert ebben a példában nem akarjuk egyenként megkapni a feladatok eredményét vagy befejezési állapotát. Az összes elfogadott feladat befejeződését a rendezett executor-leállításon keresztül várjuk meg.

Tíz egy másodperces feladat három workerrel ideális esetben körülbelül négy másodperc alatt végez.

Egy lehetséges ideális feladatelosztás. A konkrét worker-hozzárendelés nem garantált.

## **10. Teljes program folyamatosan futó feladatokkal**

Most legyen három olyan workerünk, amelyek nem fejeződnek be maguktól.

```
import java.util.concurrent.*;

class Worker implements Runnable {

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                System.out.println("Working");

                Thread.sleep(1000);
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
```

Main:

```
public class Main {
    public static void main(String[] args)
            throws InterruptedException {

        ExecutorService pool =
            Executors.newFixedThreadPool(3);

        for (int i = 0; i < 3; i++) {
            pool.submit(new Worker());
        }

        try {
            Thread.sleep(5000);
        } finally {
            pool.shutdownNow();

            if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
                System.err.println("Shutdown failed");
            }
        }
    }
}
```

A Main öt másodperc elteltével kezdeményezi a workerek megszakítását.

### **Miért nem működne itt a shutdown()?**

Mert egyik worker sem érne el természetes módon a `run()` metódus végére.

| Feladat jellege                       | Leállítás                                       |
| ------------------------------------- | ----------------------------------------------- |
| Véges feladatok                       | `shutdown()`                                    |
| Megszakításig futó feladatok          | `shutdownNow()`                                 |
| Vegyes: véges és folyamatos feladatok | Véges feladatok megvárása, majd `shutdownNow()` |

Az utolsó eset pontosan a PetShop beadandó mintája.

## **11. Szabályos, kétfázisú leállítás**

Általános célú executorok esetén gyakori megoldás, hogy először lehetőséget adunk a feladatok normál befejeződésére, majd szükség esetén megszakítjuk őket.

```
public static void stopExecutor(ExecutorService pool) {

    pool.shutdown();

    try {
        if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {

            pool.shutdownNow();

            if (!pool.awaitTermination(10, TimeUnit.SECONDS)) {
                System.err.println("Executor did not terminate");
            }
        }

    } catch (InterruptedException e) {
        pool.shutdownNow();

        Thread.currentThread().interrupt();
    }
}
```

Ezt a mintát érdemes ismerned, de a PetShopban nincs értelme először tíz másodpercet várni a végtelenül futó állatok természetes befejeződésére. Ott eleve tudjuk, hogy meg kell őket szakítanunk.

## **12. Kapcsolat a PetShop beadandóval**

A beadandóban kétféle feladatunk volt.

**Folyamatos feladatok**

# **10**

9 állat + 1 pénztáros

Leállítás:

`shutdownNow()`

**Véges feladatok**

# **12**

3 szülő + 9 gyerek

Megvárás:

`Future.get()`

Ezért a következő struktúrát választottuk:

```
int threadCount =
    pets.size() +
    parents.size() +
    children.size() +
    1;

ExecutorService pool =
    Executors.newFixedThreadPool(threadCount);
```

### **Folyamatos feladatok beadása**

```
pool.submit(cashier);

for (Pet pet : pets) {
    pool.submit(pet);
}
```

### **Véges feladatok beadása**

```
List<Future<?>> customerFutures = new ArrayList<>();

for (Parent parent : parents) {
    customerFutures.add(pool.submit(parent));
}

for (Child child : children) {
    customerFutures.add(pool.submit(child));
}
```

### **Leállítás**

```
for (Future<?> future : customerFutures) {
    future.get();
}

pool.shutdownNow();

pool.awaitTermination(5, TimeUnit.SECONDS);
```

Ez az eredeti Main.java implementáció működése.&#x20;

Main.java



### **Miért nem várjuk meg az összes Future-t?**

Ha az állatok és a pénztáros Future objektumait is eltárolnánk, majd azokra is meghívnánk a `get()` metódust, a Main határozatlan ideig várhatna.

Például:

```
Future<?> cashierFuture = pool.submit(cashier);

cashierFuture.get();

pool.shutdownNow();
```

Ez hibás, mert a pénztáros a megszakításig fut, a Main pedig csak a pénztáros befejeződése után próbálná megszakítani.

### **Használhattunk volna két külön thread poolt?**

Igen. Ez egy lehetséges alternatív architektúra:

```
ExecutorService backgroundPool =
    Executors.newFixedThreadPool(10);

ExecutorService customerPool =
    Executors.newFixedThreadPool(12);
```

A háttérfeladatokat az elsőbe, a vásárlókat a másodikba adjuk be.

```
customerPool.shutdown();

// A vásárlók teljes befejeződésének megvárása

backgroundPool.shutdownNow();
```

Ez jobban elkülöníti a kétféle feladat életciklusát, viszont az eredeti feladathoz egy megfelelő méretű közös pool is teljesen elegendő.

## **13. A poolméret meghatározása ZH-n**

Ne automatikusan a processzormagok számát használd.

Ha számításigényes, egymástól független feladatokat futtatsz, kiindulópont lehet:

```
int cores = Runtime.getRuntime().availableProcessors();

ExecutorService pool =
    Executors.newFixedThreadPool(cores);
```

De egymásra várakozó szereplőknél ez veszélyes lehet.

### **Példa**

Egy szimulációban van:

| Szereplő                       | Darabszám |
| ------------------------------ | --------- |
| Folyamatosan működő gépek      | 5         |
| Folyamatosan működő ügyintézők | 2         |
| Egymásra is várakozó ügyfelek  | 10        |
| Összesen                       | 17        |

Egy ilyen kisméretű szimulációnál egyszerű, biztonságos kiindulópont lehet:

```
ExecutorService pool = Executors.newFixedThreadPool(17);
```

Ez önmagában nem garantálja a program teljes deadlockmentességét, de kiküszöböli azt a problémát, hogy egy szükséges szereplő ne kapjon worker szálat a túl kicsi pool miatt.

**Vizsgán mindig vizsgáld meg, hogy a blokkolt feladatokat feloldó feladatok el tudnak-e indulni.**

## **14. JavaDocs gyorskeresés**

| Mit szeretnél?          | Hol keresd?                                                                                                                                                            | Metódus                          |
| ----------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------- | -------------------------------- |
| Fixed pool létrehozása  | [Executors](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/Executors.html?utm_source=chatgpt.com)                                   | `newFixedThreadPool()`           |
| Cached pool létrehozása | Executors                                                                                                                                                              | `newCachedThreadPool()`          |
| Feladat beadása         | [ExecutorService](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/ExecutorService.html?utm_source=chatgpt.com)                       | `submit()`, `execute()`          |
| Rendezett leállítás     | ExecutorService                                                                                                                                                        | `shutdown()`                     |
| Megszakításos leállítás | ExecutorService                                                                                                                                                        | `shutdownNow()`                  |
| Leállás megvárása       | ExecutorService                                                                                                                                                        | `awaitTermination()`             |
| Executor állapota       | ExecutorService                                                                                                                                                        | `isShutdown()`, `isTerminated()` |
| Időegységek             | [TimeUnit](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/TimeUnit.html?utm_source=chatgpt.com)                                     | Enum Constants                   |
| Elutasított feladat     | [RejectedExecutionException](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/RejectedExecutionException.html?utm_source=chatgpt.com) | Osztályleírás                    |
| Egy feladat eredménye   | [Future](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/Future.html?utm_source=chatgpt.com)                                         | `get()`, `cancel()`              |

Az `Executors` dokumentációjában különösen a poolok létrehozásához tartozó részletes leírásokat olvasd el. Az `ExecutorService` oldalán pedig a leállítási metódusokat és a `submit()` overloadjait.

## **15. Leggyakoribb ZH-hibák**

| Hibás megoldás                                        | Probléma                               |
| ----------------------------------------------------- | -------------------------------------- |
| Túl kicsi fixed thread pool                           | Thread starvation deadlock             |
| Indokolatlanul nagy cached pool terhelés              | Erőforrás-kimerülés                    |
| `submit(task).get()` minden iterációban               | Soros végrehajtás vagy holtpont        |
| `shutdown()` végtelen feladatoknál                    | A feladatok nem állnak le              |
| `shutdownNow()` együttműködés nélküli workereknél     | Nem garantált a leállás                |
| `awaitTermination()` önmagában                        | Nem kezdeményez leállítást             |
| `while (!pool.isTerminated())`                        | Tevékeny várakozás                     |
| `shutdown()` utáni `submit()`                         | Feladat elutasítása                    |
| Elfelejtett `shutdown()`                              | A program nem feltétlenül fejeződik be |
| Figyelmen kívül hagyott Future-k                      | Rejtve maradhatnak a feladatok hibái   |
| Figyelmen kívül hagyott `awaitTermination()` eredmény | Nem tudjuk, sikerült-e a leállás       |

# **6. lecke – Tudásellenőrzés**

## **Elméleti mini ZH**

0/5

**1. Egy háromszálas fixed thread poolba tíz hosszú feladatot adunk be. Egyik sem fejeződött még be. Hány feladat várakozik?**

0

3

7

10



**2. Mindig új szálat hoz létre a cached thread pool?**

Igen.

Nem, lehetőség szerint újrafelhasználja a szabad szálakat.

Nem, mindig egyetlen szálat használ.

Csak Callable esetében.



**3. Mi történik shutdown() meghívásakor a korábban beadott, de még várakozó feladatokkal?**

Automatikusan törlődnek.

InterruptedException-t kapnak.

Továbbra is végrehajthatók.

Mind egyszerre indulnak el.



**4. Mit jelent, ha az awaitTermination() false értékkel tér vissza?**

Az executor biztosan leállt.

Az executor automatikusan újraindul.

Minden futó szál megszakadt.

Az időkorlát lejárt, de az executor még nem állt le.



**5. Mi a probléma a következő kóddal, ha a Worker megszakításig működik?**

pool.submit(new Worker());\
pool.shutdown();\
pool.awaitTermination(5, TimeUnit.SECONDS);

Nincs probléma, a shutdown() megszakítja a workert.

A worker tovább működhet, mert nem kap megszakítást.

A submit() nem fogad Runnable feladatot.

Az awaitTermination() automatikusan shutdownNow()-t hív.



Válaszok ellenőrzéseÚjrakezdés

## **Gyakorlati feladat – Éttermi szimuláció indítása és leállítása**

Adott két már implementált `Runnable` osztály:

```
class Cook implements Runnable {
    // Folyamatosan feldolgozza a rendeléseket.
    // Megszakításkor szabályosan leáll.
}
```

```
class Guest implements Runnable {
    // Rendelést ad le.
    // Megvárja az étel elkészítését.
    // Elfogyasztja az ételt, majd befejeződik.
}
```

Három szakács és tíz vendég van. A vendégek egymásra is várhatnak, ezért biztosítani szeretnénk, hogy minden szereplő egyszerre kaphasson worker szálat.

A Main-t neked kell megírnod.

Feladatod:

1. Hozz létre megfelelő méretű fixed thread poolt.
2. Indítsd el a három szakácsot.
3. Indítsd el a tíz vendéget.
4. Tárold el a vendégekhez tartozó `Future<?>` objektumokat.
5. Várd meg az összes vendég befejeződését.
6. Állítsd le a szakácsokat.
7. Várd meg az executor leállását, és ellenőrizd a visszatérési értéket.
8. Gondold át, hogyan használnál `finally` blokkot az executor biztonságos leállításához.

A leckében szereplő kódrészletek oktatási példák, külön nem fordítottam le és nem futtattam őket.

**A következő lecke: Future és Callable.** Részletesen megvizsgáljuk a feladatok eredményeinek összegyűjtését, a `Future<?>` jelentését, a `get()`, `cancel()`, `isDone()`, `isCancelled()` metódusokat, az időkorlátos várakozást és a konkurens feladatok kivételkezelését.


# **7. lecke – Future, Callable és feladatkoordináció**

3\. fázis – Részletes tanulás7/14. lecke

Ebben a leckében azt tanuljuk meg, hogyan kommunikálhatunk az executorba beadott feladatokkal, hogyan kérhetjük le az eredményüket, hogyan várhatjuk meg a befejeződésüket, és hogyan szakíthatjuk meg őket egyenként.

## **1. Mi az a Future?**

A `Future` egy aszinkron feladat végrehajtását és később elérhető eredményét reprezentáló objektum.

```
ExecutorService pool = Executors.newFixedThreadPool(3);

Future<Integer> future = pool.submit(() -> {
    return 42;
});
```

A `submit()` nem várja meg a számítás befejeződését, hanem visszaad egy `Future` objektumot.

A feladat eredményét később kérhetjük le:

```
int result = future.get();
```

Fontos, hogy a `Future` nem maga a szál, és nem is maga a feladat eredménye. Egy olyan objektum, amelyen keresztül hozzáférhetünk a feladat állapotához és eredményéhez.

## **2. Runnable és Callable**

### **Runnable**

```
class Worker implements Runnable {

    @Override
    public void run() {
        System.out.println("Working");
    }
}
```

A `run()` visszatérési típusa `void`.

```
Future<?> future = pool.submit(new Worker());

future.get();
```

Sikeres végrehajtás esetén a `get()` itt `null` értéket ad vissza. A célunk nem az eredmény lekérése, hanem a feladat befejeződésének megvárása.

### **Callable**

```
import java.util.concurrent.Callable;

class Calculator implements Callable<Integer> {

    private final int number;

    public Calculator(int number) {
        this.number = number;
    }

    @Override
    public Integer call() {
        return number * number;
    }
}
```

Main:

```
ExecutorService pool = Executors.newFixedThreadPool(2);

Future<Integer> future = pool.submit(new Calculator(5));

int result = future.get();

System.out.println(result); // 25

pool.shutdown();
```

### **Összehasonlítás**

| Tulajdonság                           | Runnable           | Callable            |
| ------------------------------------- | ------------------ | ------------------- |
| Interfész                             | `Runnable`         | `Callable<T>`       |
| Metódus                               | `run()`            | `call()`            |
| Visszatérési típus                    | `void`             | `T`                 |
| Checked exception dobható közvetlenül | Nem                | Igen                |
| Beadható `submit()`-tal               | Igen               | Igen                |
| Beadható `execute()`-tal              | Igen               | Nem                 |
| Tipikus Future                        | `Future<?>`        | `Future<T>`         |
| `get()` sikeres eredménye             | Alapesetben `null` | A kiszámított érték |

A `Callable<Integer>` esetében az `Integer` wrapper típust használjuk, mert a Java generikus típusai nem lehetnek primitív típusok.

```
Callable<int> task;      // Hibás
Callable<Integer> task;  // Helyes
```

## **3. Future generikus típusa**

A visszatérési típus alapján választjuk ki a `Future` típusát.

```
Future<Integer> number = pool.submit(() -> 42);

Future<String> message = pool.submit(() -> "Hello");

Future<Boolean> success = pool.submit(() -> true);

Future<?> worker = pool.submit(new Worker());
```

### **Mit jelent a kérdőjel?**

```
Future<?> future;
```

A `?` egy ismeretlen típusparamétert, wildcardot jelent.

Akkor hasznos, ha nem érdekel bennünket a visszaadott eredmény konkrét típusa.

```
List<Future<?>> futures = new ArrayList<>();
```

Ebben a listában különböző típusú Future objektumokat is tárolhatunk.

```
futures.add(pool.submit(() -> 42));
futures.add(pool.submit(() -> "Hello"));
futures.add(pool.submit(new Worker()));
```

Majd mindegyik befejeződését megvárhatjuk:

```
for (Future<?> future : futures) {
    future.get();
}
```

Pontosan ezért volt megfelelő a `Future<?>` használata a PetShop beadandó vásárlóinál.

## **4. A Future legfontosabb metódusai**

| Metódus              | Visszatérési típus | Jelentés                        |
| -------------------- | ------------------ | ------------------------------- |
| `get()`              | `T`                | Megvárja és lekéri az eredményt |
| `get(timeout, unit)` | `T`                | Időkorlátosan vár az eredményre |
| `isDone()`           | `boolean`          | Befejeződött-e a Future         |
| `isCancelled()`      | `boolean`          | Törölték-e a feladatot          |
| `cancel(boolean)`    | `boolean`          | Megpróbálja törölni a feladatot |

## **5. A get() működése**

```
Future<Integer> future = pool.submit(() -> {
    Thread.sleep(3000);
    return 100;
});

int result = future.get();
```

Két lehetőség van:

- Ha a feladat még nem fejeződött be, a `get()` blokkolva várakozik.
- Ha már befejeződött sikeresen, az eredmény azonnal lekérhető.

Egy Future eredményét többször is lekérhetjük.

```
int a = future.get();
int b = future.get();
```

Ez nem indítja újra a feladatot.

### **Future.get() vs. BlockingQueue.take()**

| Tulajdonság                            | `Future.get()`                    | `BlockingQueue.take()`          |
| -------------------------------------- | --------------------------------- | ------------------------------- |
| Blokkolhat                             | Igen                              | Igen                            |
| Adatot ad vissza                       | Igen                              | Igen                            |
| Eltávolítja az eredményt               | Nem                               | Igen                            |
| Többször lekérhető ugyanaz az eredmény | Igen                              | Nem, az elem eltávolítása miatt |
| Tipikus cél                            | Feladat eredménye vagy befejezése | Szálak közötti adatküldés       |

Ez fontos különbség a megfelelő kommunikációs mechanizmus kiválasztásakor.

## **6. A get() helyes elhelyezése**

Ez az egyik leggyakoribb gyakorlati ZH-hiba.

### **Hibás párhuzamosítás**

```
ExecutorService pool = Executors.newFixedThreadPool(4);

for (int i = 0; i < 4; i++) {
    Future<Integer> future = pool.submit(new Calculator(i));

    System.out.println(future.get());
}
```

Hiába van négy worker szálunk, mindig csak egy feladatot adunk be, majd rögtön megvárjuk.

### **Helyes párhuzamosítás**

```
ExecutorService pool = Executors.newFixedThreadPool(4);

List<Future<Integer>> futures = new ArrayList<>();

for (int i = 0; i < 4; i++) {
    futures.add(pool.submit(new Calculator(i)));
}

for (Future<Integer> future : futures) {
    System.out.println(future.get());
}

pool.shutdown();
```

**A Future.get() elhelyezésének hatása**

Külön ciklusokEgy ciklus

Feladatok száma

**4**

Minden feladat 2 másodpercig fut, és elegendő worker áll rendelkezésre.

Ideális futásidő

# **2 mp**

Minden feladatot beadunk, mielőtt bármelyikre várnánk.

**ZH-szabály: először submit, utána get – általában két külön ciklusban.**

### **A get() sorrendje nem a végrehajtási sorrend**

```
Future<Integer> f1 = pool.submit(() -> {
    Thread.sleep(5000);
    return 1;
});

Future<Integer> f2 = pool.submit(() -> {
    Thread.sleep(1000);
    return 2;
});

System.out.println(f1.get());
System.out.println(f2.get());
```

Legalább két worker és normál ütemezés esetén a második feladat hamarabb befejeződhet.

A kiírás sorrendje azonban sikeres végrehajtáskor:

```
1
2
```

Mert a Main először `f1` eredményére vár.

Nem a feladatok végrehajtási sorrendjét határozzuk meg, hanem az eredményeik lekérésének sorrendjét.

## **7. Kivételkezelés**

A `Future.get()` többféle kivételt is dobhat.

| Kivétel                 | Mikor keletkezik?                                   |
| ----------------------- | --------------------------------------------------- |
| `InterruptedException`  | A `get()` metódusban várakozó szálat megszakították |
| `ExecutionException`    | A beadott feladat kivétellel fejeződött be          |
| `CancellationException` | A feladat Future-jét törölték                       |
| `TimeoutException`      | Az időkorlátos `get()` várakozási ideje lejárt      |

A `CancellationException` unchecked exception. A többi felsorolt kivétel checked exception.

### **A) ExecutionException**

```
Future<Integer> future = pool.submit(() -> {
    throw new IllegalArgumentException("Invalid input");
});
```

A `submit()` általában nem továbbítja közvetlenül a feladat futása közben keletkező kivételt a Mainnek.

A Future tárolja azt.

```
try {
    int result = future.get();

} catch (ExecutionException e) {
    System.out.println(e.getCause());
}
```

Az `e.getCause()` segítségével érhetjük el az eredeti kivételt.

### **B) InterruptedException**

```
try {
    future.get();

} catch (InterruptedException e) {
    Thread.currentThread().interrupt();
}
```

Itt rendkívül fontos, hogy **nem feltétlenül a Future-höz tartozó feladatot szakították meg**, hanem azt a szálat, amelyik a `get()` metódusban várakozott.

Ha a Main várakozott, akkor a Main kapta a megszakítást.

A beadott feladat ettől még folytathatja a működését.

## **8. Időkorlátos get()**

Nem mindig szeretnénk korlátlan ideig várni egy feladatra.

```
Future<Integer> future = pool.submit(() -> {
    Thread.sleep(5000);
    return 42;
});
```

```
try {
    int result = future.get(2, TimeUnit.SECONDS);

} catch (TimeoutException e) {
    System.out.println("A feladat még nem készült el.");
}
```

Ha a feladat két másodperc alatt nem fejeződik be, `TimeoutException` keletkezik.

**A timeout nem törli automatikusan a feladatot!**

**Időkorlátos Future.get()**

Feladat futásideje

**5 mp**

Várakozási időkorlát

**2 mp**

`future.get({timeout}, TimeUnit.SECONDS)`

TimeoutException – a worker tovább futhat.

Egyszerűsített modell, amelyben a feladat és a várakozás egyszerre kezdődik.

Ha timeout esetén törölni is szeretnénk a feladatot:

```
try {
    int result = future.get(2, TimeUnit.SECONDS);

} catch (TimeoutException e) {
    future.cancel(true);
}
```

## **9. cancel() – Egy konkrét feladat törlése**

A `shutdownNow()` az egész executor futó feladatait próbálja megszakítani.

A `cancel()` ezzel szemben egyetlen Future-höz tartozó feladatot céloz.

```
future.cancel(true);
```

Szignatúrája:

```
boolean cancel(boolean mayInterruptIfRunning)
```

### **cancel(true) és cancel(false)**

| Feladat állapota  | `cancel(true)`                   | `cancel(false)`                  |
| ----------------- | -------------------------------- | -------------------------------- |
| Még nem indult el | Megakadályozhatja az elindulását | Megakadályozhatja az elindulását |
| Már fut           | Megpróbálja megszakítani         | Engedi tovább futni              |
| Már befejeződött  | Nem törölhető                    | Nem törölhető                    |

Sikeres törlés után a Future `get()` metódusa `CancellationException`-t dob.

### **Példa**

```
Future<?> future = pool.submit(() -> {
    try {
        while (!Thread.currentThread().isInterrupted()) {
            System.out.println("Working");
            Thread.sleep(1000);
        }

    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
});

Thread.sleep(3000);

future.cancel(true);

pool.shutdown();
```

A `cancel(true)` megszakítást kezdeményez a feladatot végrehajtó szálnál.

A worker megfelelően kezeli az `InterruptedException`-t, ezért szabályosan befejezheti a feladatot.

### **Fontos csapda**

```
future.cancel(true);
```

Nem garantálja, hogy a feladat ténylegesen azonnal leállt. Ha a feladat figyelmen kívül hagyja a megszakítást, tovább működhet.

Maga a Future azonban sikeres törlés után már törölt állapotú lesz.

## **10. isDone() és isCancelled()**

```
future.isDone();
future.isCancelled();
```

Az `isDone()` nemcsak sikeres befejeződés esetén ad vissza igaz értéket.

**Future állapotai**

Még nem indult el

Jelenleg fut

Sikeresen befejeződött

Kivétellel fejeződött be

Törölték

isDone()

false

isCancelled()

false

**get()**

Blokkol

### **Tipikus ZH-hiba: tevékeny várakozás**

```
while (!future.isDone()) {
    // Várakozás
}

int result = future.get();
```

Erre semmi szükség, hiszen a `get()` már önmagában is megvárja a feladatot.

Helyesen:

```
int result = future.get();
```

Az `isDone()` akkor hasznos, ha nem akarunk blokkolni, hanem más érdemi munkát szeretnénk végezni, amennyiben az eredmény még nem érhető el.

## **11. invokeAll() és invokeAny()**

Ezek másodlagos fontosságú, de hasznos `ExecutorService` metódusok.

### **invokeAll()**

Több `Callable` feladatot egyszerre ad be, és normál visszatéréskor megvárja mindegyik befejeződését.

```
List<Callable<Integer>> tasks = List.of(
    () -> 10,
    () -> 20,
    () -> 30
);

List<Future<Integer>> futures = pool.invokeAll(tasks);

for (Future<Integer> future : futures) {
    System.out.println(future.get());
}
```

A visszaadott Future-k már befejezett állapotúak. Ez nem jelenti azt, hogy minden feladat sikeres volt: a `get()` továbbra is dobhat `ExecutionException`-t.

### **invokeAny()**

Több feladat közül egy sikeresen befejeződött feladat eredményét adja vissza.

```
List<Callable<Integer>> tasks = List.of(
    () -> 10,
    () -> 20,
    () -> 30
);

int result = pool.invokeAny(tasks);
```

A még be nem fejeződött többi feladat törlését is kezdeményezi.

| Metódus            | Mire vár?                | Visszatérési típus |
| ------------------ | ------------------------ | ------------------ |
| `submit(task)`     | Nem vár a feladat végére | `Future<T>`        |
| `invokeAll(tasks)` | Az összes feladatra      | `List<Future<T>>`  |
| `invokeAny(tasks)` | Egy sikeres feladatra    | `T`                |

A PetShop jellegű feladatokhoz általában a `submit()` és a külön Future-lista biztosítja a legegyszerűbb, jól követhető megoldást.

## **12. Future.get() és memórialáthatóság**

A Future nemcsak várakozási mechanizmust biztosít.

A feladatban végrehajtott műveletek és a sikeres `get()` után következő műveletek között happens-before kapcsolat van.

```
class Worker implements Runnable {
    private int result = 0;

    @Override
    public void run() {
        result = 100;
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

System.out.println(worker.getResult()); // 100
```

Ebben a konkrét példában nem kell `synchronized` a `getResult()` metódusra, mert a Main csak a feladat sikeres befejeződése után olvassa ki az értéket, és más szál nem módosítja azt tovább.

Ez a garancia azonban nem védi meg egymástól az egyidejűleg dolgozó workereket.

Ha két szál ugyanazt a mezőt párhuzamosan növeli, a Future-k megvárása önmagában nem akadályozza meg az elveszett növeléseket.

## **13. Kapcsolat a PetShop beadandóval**

Az eredeti implementációban a következő kód szerepel:

```
List<Future<?>> customerFutures = new ArrayList<>();

for (Parent parent : parents) {
    customerFutures.add(pool.submit(parent));
}

for (Child child : children) {
    customerFutures.add(pool.submit(child));
}

for (Future<?> future : customerFutures) {
    future.get();
}

pool.shutdownNow();

pool.awaitTermination(5, TimeUnit.SECONDS);
```

A három különböző várakozási és leállítási mechanizmus szerepe:

**Future.get()**

Megvárja mindhárom szülő és mind a kilenc gyerek feladatának befejeződését.

**shutdownNow()**

Megszakítást kezdeményez a kilenc állatnál és a pénztárosnál.

**awaitTermination()**

Megvárja az executor teljes leállását, legfeljebb öt másodpercig.

### **Miért nincs Future**

# **8. lecke – BlockingQueue és producer-consumer**

3\. fázis – Részletes tanulás8/14. lecke

Ez az egyik **legfontosabb gyakorlati ZH-témakör**, hiszen a `BlockingQueue` segítségével egyszerre oldhatjuk meg a szálak közötti kommunikációt, a szálbiztos adatátadást és a megfelelő várakozást.

A PetShop beadandóban négy különböző célra is használtuk.

## **1. Mi az a producer-consumer minta?**

Kétféle szereplőnk van:

- **Producer (termelő):** adatokat vagy feladatokat állít elő.
- **Consumer (fogyasztó):** átveszi és feldolgozza az adatokat vagy feladatokat.

A két szereplő között egy közösen használt sor biztosítja a kommunikációt.

Például:

| Producer  | Consumer  | Átadott adat          |
| --------- | --------- | --------------------- |
| Vendég    | Szakács   | Rendelés              |
| Beteg     | Orvos     | Vizsgálati kérelem    |
| Szülő     | Pénztáros | Fizetési kérelem      |
| Gyerek    | Szülő     | Kiválasztott állat    |
| Main      | Worker    | Végrehajtandó feladat |
| Gyártógép | Csomagoló | Elkészült termék      |

Nem szükséges, hogy pontosan egy producer és egy consumer legyen. Tetszőleges számú szál használhatja ugyanazt a `BlockingQueue` objektumot.

## **2. Miért nem elegendő egy egyszerű Queue?**

Tegyük fel, hogy egy szál folyamatosan dolgozza fel a beérkező feladatokat.

```
Queue<String> queue = new LinkedList<>();
```

A consumer:

```
while (true) {
    if (!queue.isEmpty()) {
        String item = queue.poll();

        process(item);
    }
}
```

Ez több szempontból is problémás:

- A `LinkedList` nem szálbiztos.
- A consumer tevékeny várakozást végez.
- Az `isEmpty()` és a `poll()` között másik szál is kiveheti az elemet.
- Nincs megfelelő leállítási mechanizmus.

Egy szálbiztos `ConcurrentLinkedQueue` megoldaná a kollekció konkurens kezelését, de önmagában még nem biztosítana blokkoló várakozást.

### **Helyes megoldás BlockingQueue-val**

```
BlockingQueue<String> queue =
    new LinkedBlockingQueue<>();
```

Producer:

```
queue.put("Task 1");
```

Consumer:

```
String item = queue.take();

process(item);
```

Ha a sor üres, a `take()` megvárja, amíg érkezik egy elem. Nem kell hozzá saját ellenőrző ciklust írnunk.

**A BlockingQueue nemcsak egy szálbiztos kollekció, hanem szálak koordinálására is alkalmas.**

## **3. BlockingQueue létrehozása**

A `BlockingQueue` egy interfész.

```
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
```

```
BlockingQueue<String> queue =
    new LinkedBlockingQueue<>();
```

Hibás lenne:

```
BlockingQueue<String> queue =
    new BlockingQueue<>(); // Fordítási hiba
```

Interfészt nem lehet közvetlenül példányosítani.

### **A legfontosabb implementációk**

| Implementáció           | Kapacitás                | Elemek sorrendje  |
| ----------------------- | ------------------------ | ----------------- |
| `LinkedBlockingQueue`   | Opcionálisan korlátozott | FIFO              |
| `ArrayBlockingQueue`    | Kötelezően korlátozott   | FIFO              |
| `PriorityBlockingQueue` | Logikailag korlátlan     | Prioritás szerint |
| `SynchronousQueue`      | Nincs tárolókapacitása   | Közvetlen átadás  |

A `PriorityBlockingQueue`-val a következő leckében részletesen foglalkozunk.

### **LinkedBlockingQueue**

```
BlockingQueue<String> queue =
    new LinkedBlockingQueue<>();
```

Alapértelmezett kapacitása `Integer.MAX_VALUE`, tehát gyakorlatilag korlátlanként szoktuk kezelni.

Korlátozott kapacitással is létrehozható:

```
BlockingQueue<String> queue =
    new LinkedBlockingQueue<>(10);
```

### **ArrayBlockingQueue**

```
BlockingQueue<String> queue =
    new ArrayBlockingQueue<>(10);
```

Legfeljebb tíz elemet tárolhat. A kapacitást kötelező megadni a konstruktorban, és később nem változtatható meg.

Például egy raktár szimulációjánál hasznos, ha egyszerre legfeljebb tíz feldolgozatlan csomagot szeretnénk tárolni.

## **4. A BlockingQueue legfontosabb metódusai**

Ezt a táblázatot különösen érdemes megtanulnod a ZH-ra.

| Művelet     | Kivételt dobhat | Speciális értéket ad | Blokkol  | Időkorlátosan blokkol  |
| ----------- | --------------- | -------------------- | -------- | ---------------------- |
| Beszúrás    | `add(e)`        | `offer(e)`           | `put(e)` | `offer(e, time, unit)` |
| Kivétel     | `remove()`      | `poll()`             | `take()` | `poll(time, unit)`     |
| Megtekintés | `element()`     | `peek()`             | –        | –                      |

### **Mi történik, ha a sor megtelt?**

| Metódus                | Viselkedés                         |
| ---------------------- | ---------------------------------- |
| `add(e)`               | `IllegalStateException`            |
| `offer(e)`             | `false`                            |
| `put(e)`               | Vár a szabad helyre                |
| `offer(e, time, unit)` | Vár a szabad helyre az időkorlátig |

### **Mi történik, ha a sor üres?**

| Metódus            | Viselkedés                    |
| ------------------ | ----------------------------- |
| `remove()`         | `NoSuchElementException`      |
| `poll()`           | `null`                        |
| `take()`           | Vár egy elemre                |
| `poll(time, unit)` | Vár egy elemre az időkorlátig |
| `peek()`           | `null`                        |
| `element()`        | `NoSuchElementException`      |

A `BlockingQueue` nem engedi `null` értékek behelyezését, mivel például a `poll()` a `null` visszatérési értékkel jelzi, hogy nincs elérhető elem.

## **5. Interaktív BlockingQueue gyakorló**

Próbáld ki a metódusokat egy háromelemű `ArrayBlockingQueue` esetében. Különösen figyeld meg a sor megtelésekor és kiürülésekor jelentkező eltéréseket.

**ArrayBlockingQueue(3)**

2/3 elem

Eleje

## **A**

## **B**

## **–**

Vége

Beszúrandó elem

Producer műveletei

add()

offer()

put()

Consumer műveletei

remove()

poll()

take()

element()

peek()

Végrehajtás eredményeVálassz egy műveletet.

&#x20;VisszaállításEgyszerűsített szimuláció egy producerrel és egy consumerrel.

### **Mikor melyiket használd?**

Ha a feladatleírásban szerepel, hogy „várja meg, amíg érkezik egy kérelem”, szinte biztosan a `take()` lesz megfelelő.

Ha azt írják, hogy „amennyiben nincs elérhető feladat, végezzen más munkát”, a `poll()` lehet jobb választás.

Ha pedig azt írják, hogy „várjon, amíg felszabadul egy hely”, a `put()` a megfelelő művelet.

## **6. A put() és take() működése**

### **put()**

```
void put(E e) throws InterruptedException
```

A metódus behelyezi az elemet a sorba. Ha nincs elegendő hely, megvárja, amíg felszabadul egy hely.

### **take()**

```
E take() throws InterruptedException
```

A metódus kiveszi és visszaadja a sor következő elemét. Ha nincs elérhető elem, várakozik.

Mindkét művelet megszakítható.

Nem kell külön `notify()` hívással értesítenünk a várakozó szálat. A `BlockingQueue` belső implementációja gondoskodik a megfelelő koordinációról.

### **Szükséges-e synchronized?**

Nem, az önálló queue-műveletek már szálbiztosak.

```
public void addTask(Task task)
        throws InterruptedException {

    tasks.put(task);
}

public Task getTask()
        throws InterruptedException {

    return tasks.take();
}
```

Sőt, ahogy a deadlock leckében láttuk, a két metódus felesleges szinkronizálása holtpontot is eredményezhet.

## **7. Teljes producer-consumer program**

Nézzünk egy általános példát, amelynek szerkezetét sok különböző ZH-feladatban alkalmazhatod.

### **Storage.java – Közös erőforrás**

```
import java.util.concurrent.*;

public class Storage {
    private final BlockingQueue<String> items =
        new ArrayBlockingQueue<>(5);

    public void addItem(String item)
            throws InterruptedException {

        items.put(item);
    }

    public String getItem()
            throws InterruptedException {

        return items.take();
    }
}
```

### **Producer.java – Véges feladat**

```
public class Producer implements Runnable {
    private final Storage storage;

    public Producer(Storage storage) {
        this.storage = storage;
    }

    @Override
    public void run() {
        try {
            for (int i = 0; i < 10; i++) {
                String item = "Item " + i;

                storage.addItem(item);
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
```

A producer tíz elemet állít elő. Ha megtelik az öt férőhelyes tároló, várakoznia kell.

### **Consumer.java – Véges feladat**

```
public class Consumer implements Runnable {
    private final Storage storage;

    public Consumer(Storage storage) {
        this.storage = storage;
    }

    @Override
    public void run() {
        try {
            for (int i = 0; i < 10; i++) {
                String item = storage.getItem();

                Thread.sleep(500);

                System.out.println("Processed: " + item);
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
```

Ebben az egyszerű példában a consumer előre tudja, hogy tíz elemet kell feldolgoznia.

### **Main.java**

```
import java.util.concurrent.*;

public class Main {
    public static void main(String[] args)
            throws InterruptedException, ExecutionException {

        Storage storage = new Storage();

        Producer producer = new Producer(storage);
        Consumer consumer = new Consumer(storage);

        ExecutorService pool =
            Executors.newFixedThreadPool(2);

        try {
            Future<?> p = pool.submit(producer);
            Future<?> c = pool.submit(consumer);

            p.get();
            c.get();

        } finally {
            pool.shutdownNow();

            if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
                System.err.println("Shutdown failed");
            }
        }
    }
}
```

Mindkét feladatot beadjuk, mielőtt bármelyik befejeződésére várnánk.

Ha csak egyszálas poolt használnánk, a producer megtöltené a sort, majd a `put()` metódusban blokkolna. A consumer nem tudna elindulni, így thread starvation deadlock keletkezne.

## **8. Hogyan állítsuk le a consumert?**

Az előző példában ismertük a feldolgozandó elemek számát. A gyakorlatban ez nem mindig adott.

Három fontos megoldás létezik.

### **A) Előre ismert elemszám**

```
for (int i = 0; i < expectedItems; i++) {
    Item item = queue.take();

    process(item);
}
```

Akkor megfelelő, ha biztosan tudjuk, hogy pontosan hány elem érkezik.

A PetShop szülője is ezt a mintát használja.

### **B) Megszakításig futó consumer**

```
@Override
public void run() {
    try {
        while (!Thread.currentThread().isInterrupted()) {
            Request request = queue.take();

            process(request);
        }

    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
}
```

Ezt használjuk, ha a consumernek folyamatosan működnie kell, amíg egy központi koordinátor le nem állítja.

A PetShop pénztárosa ilyen.

Fontos, hogy a megszakítást csak akkor kezdeményezzük, amikor a szükséges feldolgozások már megtörténtek. A `shutdownNow()` önmagában nem garantálja a queue-ban maradt elemek feldolgozását.

### **C) Poison pill – Befejezést jelző speciális elem**

Ez egy alternatív megoldás, amelynél egy speciális elemmel jelezzük a consumernek, hogy már nem érkezik több feldolgozandó adat.

```
private static final String STOP = "STOP";
```

Producer:

```
queue.put("Item 1");
queue.put("Item 2");
queue.put(STOP);
```

Consumer:

```
while (true) {
    String item = queue.take();

    if (STOP.equals(item)) {
        break;
    }

    process(item);
}
```

A valódi programban olyan speciális értéket kell választani, amelyet nem lehet összetéveszteni normál adattal.

Több producer esetén csak akkor szabad elküldeni a befejezési jelzéseket, amikor minden producer végzett. A szokásos megoldásban minden consumernek külön befejezési tokenre van szüksége.

| Leállítási módszer | Mikor megfelelő?                                               |
| ------------------ | -------------------------------------------------------------- |
| Ismert elemszám    | Pontosan meghatározott feladatszám                             |
| Interruption       | Folyamatosan működő háttérfeladat                              |
| Poison pill        | A sorban érkező feladatok rendezett feldolgozása és befejezése |

## **9. Request-response – Kérés és válasz**

A producer-consumer minta önmagában csak azt biztosítja, hogy a consumer átvegye a kérést.

De mi történik akkor, ha a producernek meg kell várnia a feldolgozás befejeződését?

Például egy étteremben a vendégnek meg kell várnia, amíg a szakács elkészíti az ételét.

### **Order.java**

```
import java.util.concurrent.*;

public class Order {
    private final String food;

    private final BlockingQueue<Boolean> completed =
        new LinkedBlockingQueue<>();

    public Order(String food) {
        this.food = food;
    }

    public String getFood() {
        return food;
    }

    public void complete() {
        completed.add(true);
    }

    public void awaitCompletion()
            throws InterruptedException {

        completed.take();
    }
}
```

### **Vendég**

```
Order order = new Order("Pizza");

restaurant.placeOrder(order);

order.awaitCompletion();

System.out.println("Megkaptam az ételt.");
```

### **Szakács**

```
Order order = restaurant.getNextOrder();

prepareFood(order.getFood());

order.complete();
```

Ez ugyanaz az architektúra, mint a PetShop `CheckoutRequest` osztályánál.

**Ezt a mintát különösen érdemes megjegyezni a ZH-ra:** a kérésobjektumban eltárolhatjuk a kéréshez tartozó válaszcsatornát is.

### **Nemcsak Boolean lehet a válasz**

Ha a feldolgozás eredményét is szeretnénk átadni:

```
private final BlockingQueue<Integer> result =
    new LinkedBlockingQueue<>();

public void complete(int value) {
    result.add(value);
}

public int awaitResult()
        throws InterruptedException {

    return result.take();
}
```

Így nemcsak azt tudjuk jelezni, hogy elkészült egy feladat, hanem konkrét eredményt is visszaküldhetünk.

## **10. Több szál koordinálása tokenekkel**

Tegyük fel, hogy öt szálnak meg kell várnia egy vezető engedélyét.

```
private final BlockingQueue<Boolean> permission =
    new LinkedBlockingQueue<>();
```

Minden várakozó szál:

```
permission.take();
```

A vezető:

```
for (int i = 0; i < 5; i++) {
    permission.add(true);
}
```

**Öt szál elengedése tokenekkel**

T1

Vár

T2

Vár

T3

Vár

T4

Vár

T5

Vár

Elküldött token

# **0**

Még várakozik

# **5**

permission.add(true)Összes szükséges token elküldése ÚjrakezdésA szimuláció azonnali tokenátvételt feltételez. A valóságban a szálak felébredési sorrendje nem garantált.

Egyetlen token nem elegendő öt szál elengedéséhez, mert a `take()` eltávolítja az elemet.

Erre a konkrét, egyszeri engedélyezési feladatra alternatíva lehetne egy `CountDownLatch(1)` is, amelynél egyetlen `countDown()` után minden várakozó szál továbbhaladhat.

## **11. Időkorlátos BlockingQueue műveletek**

### **Időkorlátos kivétel**

```
String item = queue.poll(3, TimeUnit.SECONDS);

if (item == null) {
    System.out.println("Nem érkezett feladat.");
} else {
    process(item);
}
```

Legfeljebb három másodpercig vár egy elemre.

Ha letelik az idő, `null` értéket ad vissza, nem pedig `TimeoutException`-t.

### **Időkorlátos beszúrás**

```
boolean success =
    queue.offer("Task", 3, TimeUnit.SECONDS);

if (!success) {
    System.out.println("Nem szabadult fel hely.");
}
```

Legfeljebb három másodpercig vár szabad kapacitásra.

| Művelet                             | Időkorlát lejártakor |
| ----------------------------------- | -------------------- |
| `queue.poll(time, unit)`            | `null`               |
| `queue.offer(e, time, unit)`        | `false`              |
| `future.get(time, unit)`            | `TimeoutException`   |
| `pool.awaitTermination(time, unit)` | `false`              |

A különböző konkurens eszközök eltérő módon jelzik az időkorlát lejártát. Ez gyakori vizsgakérdés lehet.

## **12. BlockingQueue és ConcurrentLinkedQueue különbsége**

Mindkettőt használtuk a PetShop beadandóban.

| Tulajdonság                       | ConcurrentLinkedQueue | LinkedBlockingQueue |
| --------------------------------- | --------------------- | ------------------- |
| Szálbiztos                        | Igen                  | Igen                |
| FIFO                              | Igen                  | Igen                |
| `add()`                           | Igen                  | Igen                |
| `offer()`                         | Igen                  | Igen                |
| `poll()`                          | Igen                  | Igen                |
| `peek()`                          | Igen                  | Igen                |
| `put()`                           | Nincs                 | Van                 |
| `take()`                          | Nincs                 | Van                 |
| Kapacitáskorlát                   | Nincs beépített       | Opcionális          |
| Elemre történő blokkoló várakozás | Nincs                 | Van                 |

### **ConcurrentLinkedQueue**

```
ConcurrentLinkedQueue<Pet> pets =
    new ConcurrentLinkedQueue<>();

Pet pet = pets.poll();
```

Ha nincs elem, a `poll()` azonnal `null` értékkel tér vissza.

### **LinkedBlockingQueue**

```
BlockingQueue<Pet> pets =
    new LinkedBlockingQueue<>();

Pet pet = pets.take();
```

Ha nincs elem, a szál várakozik.

**A választás alapja nem pusztán a szálbiztonság, hanem a kívánt várakozási viselkedés.**

## **13. Gyakori hibák**

### **A) Felesleges tevékeny várakozás**

```
while (queue.isEmpty()) {
    // Várakozás
}

Request request = queue.poll();
```

Helyette:

```
Request request = queue.take();
```

Ez a race condition lehetőségét is megszünteti, amely az `isEmpty()` és a `poll()` között jelentkezhetne.

### **B) Sleep-alapú polling**

```
Request request;

while ((request = queue.poll()) == null) {
    Thread.sleep(100);
}
```

Ez nem tiszta busy waiting, hiszen a szál időnként alszik, de továbbra is felesleges polling, ha rendelkezésre áll a `take()`.

A ZH-n ezért könnyen pontlevonás járhat.

### **C) A peek() nem távolítja el az elemet**

```
Request request = queue.peek();

process(request);
```

Ha a következő iterációban ismét `peek()`-et hívunk, és senki nem távolította el az elemet, újra ugyanazt a kérést dolgozhatjuk fel.

### **D) A queue szálbiztos, de az elemei nem feltétlenül azok**

```
BlockingQueue<Pet> queue =
    new LinkedBlockingQueue<>();
```

Ettől a sorban tárolt `Pet` objektumok még nem lesznek automatikusan szálbiztosak.

A queue a behelyezést és az átvételt védi. Ha ugyanazt az állatobjektumot több szál párhuzamosan módosítja, az objektum saját állapotát továbbra is védeni kell.

### **E) A size() alapján történő döntés**

```
if (queue.size() > 0) {
    queue.take();
}
```

A két művelet között egy másik consumer kiveheti az utolsó elemet. Így a `take()` annak ellenére blokkolhat, hogy az ellenőrzéskor még volt elem.

Ha nem szeretnénk várakozni, elegendő:

```
Request request = queue.poll();

if (request != null) {
    process(request);
}
```

## **14. Memórialáthatóság és BlockingQueue**

A `BlockingQueue` használata happens-before garanciát is biztosít.

```
Request request = new Request();

request.setPrice(5000);

queue.put(request);
```

Másik szál:

```
Request request = queue.take();

System.out.println(request.getPrice());
```

A producer behelyezést megelőző módosításai megfelelően láthatóvá válnak a fogadó számára.

Ez azonban nem jelenti azt, hogy az objektum behelyezése után tetszőlegesen módosíthatjuk annak mezőit további szinkronizáció nélkül.

## **15. Kapcsolat a PetShop beadandóval**

A teljes beadandó kommunikációja a következő négy sorra épül.

**Child**

**Parent**

**selectedPets**

BlockingQueue\<Pet>

Kiválasztott állat

**Parent**

**Cashier**

**checkoutQueue**

BlockingQueue\<CheckoutRequest>

Fizetési kérelem

**Cashier**

**Parent**

**requestCompleted**

BlockingQueue\<Boolean>

Fizetés befejeződött

**Parent**

**Child**

**familyFinished**

BlockingQueue\<Boolean>

Hazaindulási engedély

### **A) Parent.selectedPets**

A szülő tudja, hogy hány gyereke van, ezért előre ismert elemszámmal dolgozik.

```
List<Pet> allChosenPets = new ArrayList<>();

for (int i = 0; i < numberOfChildren; i++) {
    allChosenPets.add(selectedPets.take());
}
```

Ez az eredeti `Parent` implementáció része.&#x20;

Parent.java



### **B) PetShop.checkoutQueue**

A szülők a producerek, a pénztáros a consumer.

```
public void goToCheckout(CheckoutRequest request)
        throws InterruptedException {

    checkoutQueue.put(request);
}

public CheckoutRequest getNextCheckout()
        throws InterruptedException {

    return checkoutQueue.take();
}
```

A pénztáros addig fogadja a kéréseket, amíg a Main meg nem szakítja.

### **C) CheckoutRequest.requestCompleted**

Minden fizetési kérelem saját befejezési sorral rendelkezik.

```
public void completeRequest() {
    requestCompleted.add(true);
}

public void awaitRequestCompletion()
        throws InterruptedException {

    requestCompleted.take();
}
```

Ez biztosítja, hogy a szülő a saját fizetésének befejezését várja meg.&#x20;

CheckoutRequest.java



### **D) Parent.familyFinished**

Egy hazaindulási token minden gyereknek:

```
for (int i = 0; i < numberOfChildren; i++) {
    familyFinished.add(true);
}
```

A gyerek pedig:

```
parent.awaitFamilyFinished();
```

### **Miért nem kellett mindenhová put()?**

Az eredeti beadandóban az adatküldéshez `put()`-ot, a befejezési jelzésekhez pedig `add()`-ot használtunk.

Mindegyik sor alapértelmezett kapacitású `LinkedBlockingQueue`, ezért a néhány befejezési token esetén az `add()` megfelelő megoldás. Nem szükséges kapacitásra várni.

## **16. JavaDocs gyorskeresés**

| Dokumentáció                                                                                                                                                 | Keresendő metódusok               |
| ------------------------------------------------------------------------------------------------------------------------------------------------------------ | --------------------------------- |
| [BlockingQueue](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/BlockingQueue.html?utm_source=chatgpt.com)                 | `put`, `take`, `offer`, `poll`    |
| [LinkedBlockingQueue](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/LinkedBlockingQueue.html?utm_source=chatgpt.com)     | Constructors, `remainingCapacity` |
| [ArrayBlockingQueue](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/ArrayBlockingQueue.html?utm_source=chatgpt.com)       | Constructors, kapacitás           |
| [ConcurrentLinkedQueue](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/ConcurrentLinkedQueue.html?utm_source=chatgpt.com) | `offer`, `poll`, `peek`           |
| [Queue](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/Queue.html?utm_source=chatgpt.com)                                            | `add`, `remove`, `element`        |
| [PriorityBlockingQueue](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/PriorityBlockingQueue.html?utm_source=chatgpt.com) | Constructors, rendezés            |

A `BlockingQueue` dokumentációjának elején megtalálható a négyféle metódusviselkedést összehasonlító táblázat. Ezt különösen hasznos tudni, hogy hol keresd a ZH közben.

# **8. lecke – Tudásellenőrzés**

## **Elméleti mini ZH**

0/5

**1. Egy háromelemű ArrayBlockingQueue megtelt. Mi történik a put() meghívásakor?**

false értéket ad vissza.

Felülírja a legrégebbi elemet.

Blokkol, amíg fel nem szabadul egy hely, vagy meg nem szakítják.

Mindig IllegalStateException-t dob.



**2. Mi történik egy üres sor esetén?**

String item = queue.poll();

A szál várakozik.

null értéket kapunk.

NoSuchElementException keletkezik.

InterruptedException keletkezik.



**3. Három gyerek blokkol ugyanazon familyFinished sor take() metódusában. A szülő egyszer meghívja az add(true) metódust. Hány gyerek haladhat tovább ettől az egy jelzéstől?**

Mindhárom.

Kettő.

Egy.

Egyik sem.



**4. Mi a probléma a következő kóddal?**

while (queue.isEmpty()) {\
&#x20;   Thread.sleep(100);\
}\
Request r = queue.poll();

Semmi, ez az ideális megoldás.

Felesleges polling, és más consumer is kiveheti közben az elemet.

A poll() mindig blokkol.

A queue.isEmpty() nem létező metódus.



**5. Mit ad vissza a poll(5, TimeUnit.SECONDS), ha öt másodpercig nem érkezik elem?**

false

TimeoutException

null

Üres objektumot



Válaszok ellenőrzéseÚjrakezdés

## **Gyakorlati feladat – Autószerviz**

Egy autószervizben több ügyfél adhat le javítási kérelmeket. Két szerelő folyamatosan feldolgozza ezeket.

Minden ügyfélnek meg kell várnia, amíg a saját autója elkészül. A szerelők egy javításon 1–3 másodpercig dolgoznak. Ha nincs javítási kérelem, blokkolva várakoznak.

Implementálandó osztályok:

```
class RepairRequest {
    // Ügyfél neve
    // Autó rendszáma
    // Befejezési jelzés
}
```

```
class RepairShop {
    // Javítási kérelmek sora

    // submitRequest()
    // getNextRequest()
}
```

```
class Mechanic implements Runnable {
    // Folyamatosan fogadja a kérelmeket
    // Megjavítja az autót
    // Értesíti az ügyfelet
}
```

```
class Customer implements Runnable {
    // Létrehozza és elküldi a kérelmét
    // Megvárja a javítás befejeződését
}
```

**Követelmények:**

1. Használj `BlockingQueue`-t a javítási kérelmek tárolására.
2. Minden kérelemhez tartozzon saját befejezési jelzés.
3. Ne használj tevékeny várakozást.
4. Ne használj szükségtelen synchronized blokkokat.
5. A két szerelő megszakításkor szabályosan álljon le.
6. A Main öt ügyfelet és két szerelőt indítson, várja meg az ügyfeleket, majd állítsa le a szerelőket.

Ez már kifejezetten PetShop-jellegű gyakorlati feladat. A megoldást egyelőre rád hagyom. A leckében szereplő példákat külön nem fordítottam le és nem futtattam.

**A következő lecke: PriorityBlockingQueue, Comparable és Comparator.** Megtanuljuk, hogyan kell prioritás szerint feldolgozni a kérelmeket, növekvő és csökkenő sorrendet definiálni, több rendezési feltételt kombinálni, valamint kezelni az azonos prioritású elemeket.

# **9. lecke – PriorityBlockingQueue, Comparable és Comparator**

3\. fázis – Részletes tanulás9/14. lecke

Az előző leckében megtanultuk, hogyan kommunikálnak a szálak `BlockingQueue` segítségével. Most azt vizsgáljuk meg, hogyan dolgozhatjuk fel a beérkező feladatokat **érkezési sorrend helyett prioritási sorrendben**.

Ehhez három fontos eszközt kell ismernünk: `PriorityBlockingQueue`, `Comparable` és `Comparator`.

## **1. FIFO vs. prioritási sorrend**

Egy `LinkedBlockingQueue` FIFO elven működik: First In, First Out.

A `PriorityBlockingQueue` ezzel szemben a rendezési szabály alapján választja ki a következő elemet.

Például egy kórházban nem feltétlenül azt a beteget kell először ellátni, aki először érkezett, hanem azt, akinek sürgősebb az ellátása.

**Érkezési sorrend**

**Anna**

Prioritás: 3

**Péter**

Prioritás: 1

**Bence**

Prioritás: 4

**Éva**

Prioritás: 2

LinkedBlockingQueue – kivételi sorrend

1\.

**Anna**

2\.

**Péter**

3\.

**Bence**

4\.

**Éva**

PriorityBlockingQueue – nagyobb szám jelent nagyobb prioritást

1\.

**Bence**

4

2\.

**Anna**

3

3\.

**Éva**

2

4\.

**Péter**

1

Feltételezzük, hogy minden beteg már a sorban van a feldolgozás megkezdésekor.

A prioritásos sorrendhez nekünk kell megadnunk, hogy mi alapján hasonlíthatók össze az elemek.

## **2. PriorityBlockingQueue**

```
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.PriorityBlockingQueue;

BlockingQueue<Integer> queue =
    new PriorityBlockingQueue<>();
```

```
queue.add(30);
queue.add(10);
queue.add(50);
queue.add(20);

System.out.println(queue.take()); // 10
System.out.println(queue.take()); // 20
System.out.println(queue.take()); // 30
System.out.println(queue.take()); // 50
```

Az `Integer` természetes rendezési sorrendje növekvő, ezért mindig a legkisebb elérhető elemet kapjuk meg.

### **A PriorityBlockingQueue tulajdonságai**

| Tulajdonság                          | PriorityBlockingQueue |
| ------------------------------------ | --------------------- |
| Szálbiztos                           | Igen                  |
| Blokkoló kivétel (`take()`)          | Igen                  |
| Üres sor esetén várakozik a `take()` | Igen                  |
| FIFO sorrend                         | Nem                   |
| Prioritás szerinti feldolgozás       | Igen                  |
| Beépített kapacitáskorlát            | Nincs                 |
| `null` érték megengedett             | Nem                   |
| Azonos prioritásnál FIFO garantált   | Nem                   |

Fontos, hogy a következő konstruktor:

```
BlockingQueue<Integer> queue =
    new PriorityBlockingQueue<>(10);
```

**nem tízelemű kapacitáskorlátot jelent.** A 10 csak a belső tároló kezdeti kapacitása. A sor tovább növekedhet.

Ez különbözik az `ArrayBlockingQueue<>(10)` működésétől.

## **3. Comparable – Természetes rendezési sorrend**

Az `Integer` és a `String` osztály már implementálja a `Comparable` interfészt.

Saját osztályoknál viszont nekünk kell meghatároznunk a rendezési szabályt.

```
public interface Comparable<T> {
    int compareTo(T other);
}
```

### **A compareTo() visszatérési értéke**

| Visszatérési érték | Jelentés                             |
| ------------------ | ------------------------------------ |
| Negatív szám       | A `this` előrébb kerül               |
| 0                  | Rendezés szempontjából egyenértékűek |
| Pozitív szám       | Az `other` kerül előrébb             |

Nem kötelező pontosan `-1`, `0` vagy `1` értéket visszaadni. Az előjel számít.

### **Saját osztály rendezése**

```
class Task implements Comparable<Task> {

    private final String name;
    private final int priority;

    public Task(String name, int priority) {
        this.name = name;
        this.priority = priority;
    }

    public int getPriority() {
        return priority;
    }

    public String getName() {
        return name;
    }

    @Override
    public int compareTo(Task other) {
        return Integer.compare(
            this.priority,
            other.priority
        );
    }
}
```

Használata:

```
BlockingQueue<Task> tasks =
    new PriorityBlockingQueue<>();

tasks.add(new Task("A", 3));
tasks.add(new Task("B", 1));
tasks.add(new Task("C", 5));

System.out.println(tasks.take().getName()); // B
System.out.println(tasks.take().getName()); // A
System.out.println(tasks.take().getName()); // C
```

A kisebb prioritási szám kerül előre.

### **Mi van, ha a nagyobb szám jelent nagyobb prioritást?**

Egyszerűen felcseréljük az összehasonlítás paramétereit.

```
@Override
public int compareTo(Task other) {
    return Integer.compare(
        other.priority,
        this.priority
    );
}
```

Ekkor a kivételi sorrend: `C`, `A`, `B`.

## **4. Növekvő és csökkenő rendezés**

**Interaktív compareTo() gyakorló**

NövekvőCsökkenő

**this – A feladat**

# **3**

**other – B feladat**

# **5**

Integer.compare(this.priority, other.priority)

Integer.compare(3, 5)

**Visszatérési érték**

# **-1**

Feldolgozási sorrend

**A**

Első

**B**

Második

Negatív eredmény: a this kerül előrébb.

### **Gyakori hiba: kivonással történő összehasonlítás**

```
@Override
public int compareTo(Task other) {
    return this.priority - other.priority;
}
```

Kis számoknál működhet, de nagy számok esetén túlcsordulás történhet, amely megfordíthatja az eredmény előjelét.

Biztonságosabb:

```
return Integer.compare(this.priority, other.priority);
```

## **5. Comparator – Külső rendezési szabály**

A `Comparable` esetén az osztály saját maga határozza meg a természetes sorrendjét.

A `Comparator` esetén kívülről adjuk meg a rendezési szabályt.

```
import java.util.Comparator;
```

```
public interface Comparator<T> {
    int compare(T first, T second);
}
```

Tegyük fel, hogy a `Task` osztályunk nem implementálja a `Comparable` interfészt.

```
class Task {
    private final String name;
    private final int priority;

    public Task(String name, int priority) {
        this.name = name;
        this.priority = priority;
    }

    public String getName() {
        return name;
    }

    public int getPriority() {
        return priority;
    }
}
```

### **A) Külön Comparator osztállyal**

```
class TaskComparator implements Comparator<Task> {

    @Override
    public int compare(Task a, Task b) {
        return Integer.compare(
            b.getPriority(),
            a.getPriority()
        );
    }
}
```

A queue létrehozása:

```
BlockingQueue<Task> tasks =
    new PriorityBlockingQueue<>(
        10,
        new TaskComparator()
    );
```

### **B) Lambda kifejezéssel**

```
Comparator<Task> comparator = (a, b) ->
    Integer.compare(
        b.getPriority(),
        a.getPriority()
    );
```

```
BlockingQueue<Task> tasks =
    new PriorityBlockingQueue<>(10, comparator);
```

### **C) Comparator.comparingInt() segítségével**

Növekvő sorrend:

```
Comparator<Task> comparator =
    Comparator.comparingInt(Task::getPriority);
```

Csökkenő sorrend:

```
Comparator<Task> comparator =
    Comparator.comparingInt(Task::getPriority)
              .reversed();
```

Közvetlenül a konstruktorban:

```
BlockingQueue<Task> tasks =
    new PriorityBlockingQueue<>(
        10,
        Comparator.comparingInt(Task::getPriority)
                  .reversed()
    );
```

A ZH-n általában ez a legrövidebb és legáttekinthetőbb megoldás.

## **6. Comparable vs. Comparator**

| Tulajdonság                          | Comparable                         | Comparator         |
| ------------------------------------ | ---------------------------------- | ------------------ |
| Csomag                               | `java.lang`                        | `java.util`        |
| Metódus                              | `compareTo(other)`                 | `compare(a, b)`    |
| Paraméterek száma                    | 1                                  | 2                  |
| Rendezés helye                       | Az osztályon belül                 | Az osztályon kívül |
| Természetes rendezési sorrend        | Igen                               | Nem                |
| Több különböző rendezési szabály     | Kevésbé kényelmes                  | Egyszerű           |
| Lambda használata                    | Nem a meglévő osztály rendezéséhez | Igen               |
| Eredeti osztály módosítása szükséges | Általában igen                     | Nem                |

### **Mikor melyiket válaszd?**

Ha a feladatleírás szerint egy objektumtípusnak van egy természetes rendezési sorrendje, használható a `Comparable`.

Ha ugyanazokat az objektumokat különböző szempontok szerint szeretnénk rendezni, a `Comparator` általában jobb.

```
Comparator<Task> byPriority =
    Comparator.comparingInt(Task::getPriority);

Comparator<Task> byName =
    Comparator.comparing(Task::getName);
```

Ugyanaz a `Task` osztály két különböző rendezési szabállyal használható.

## **7. Több rendezési feltétel**

Tegyük fel, hogy egy kórházi szimulációban a betegeket a következő szabály szerint kell kezelni:

1. A nagyobb sürgősségű beteg kerüljön előre.
2. Azonos sürgősségnél a korábban érkező beteg kerüljön előre.

Ez már két rendezési feltétel.

### **Comparable segítségével**

```
@Override
public int compareTo(Patient other) {
    int result = Integer.compare(
        other.priority,
        this.priority
    );

    if (result != 0) {
        return result;
    }

    return Long.compare(
        this.arrivalOrder,
        other.arrivalOrder
    );
}
```

Ha az első összehasonlítás nem nulla, akkor már tudjuk a sorrendet. Csak azonos prioritás esetén vizsgáljuk meg a második feltételt.

### **Comparator segítségével**

```
Comparator<Patient> comparator =
    Comparator.comparingInt(Patient::getPriority)
              .reversed()
              .thenComparingLong(
                  Patient::getArrivalOrder
              );
```

### **Gyakori ZH-hiba: reversed() rossz helyen**

```
Comparator.comparingInt(Patient::getPriority)
          .thenComparingLong(Patient::getArrivalOrder)
          .reversed();
```

Ez mindkét rendezési feltételt megfordítja.

| Implementáció                                   | Prioritás | Érkezési sorszám |
| ----------------------------------------------- | --------- | ---------------- |
| `comparingInt().thenComparingLong()`            | Növekvő   | Növekvő          |
| `comparingInt().reversed().thenComparingLong()` | Csökkenő  | Növekvő          |
| `comparingInt().thenComparingLong().reversed()` | Csökkenő  | Csökkenő         |

A `reversed()` mindig az addig felépített teljes Comparator rendezési szabályát fordítja meg.

## **8. Interaktív PriorityBlockingQueue**

Próbáld ki, hogyan változik a kivételi sorrend a Comparator módosításával.

**Prioritásos betegellátás**

Nagyobb prioritás előreKisebb prioritás előre

Kivételi sorrend – azonos prioritásnál érkezési sorszám szerint

1\.

**Bence**

Érkezési sorszám: 3

Prioritás: 4

2\.

**Anna**

Érkezési sorszám: 1

Prioritás: 3

3\.

**Éva**

Érkezési sorszám: 4

Prioritás: 3

4\.

**Gábor**

Érkezési sorszám: 5

Prioritás: 2

5\.

**Péter**

Érkezési sorszám: 2

Prioritás: 1



take() – Következő beteg

Új beteg neve

Prioritás5

add() – Új beteg érkezik ÚjrakezdésA kivételi sorrend szemléltetése. A rendezési mód váltása itt a queue újrarendezését modellezi; Java-ban egy meglévő PriorityBlockingQueue Comparatorát nem lehet ilyen módon lecserélni.

Figyeld meg, hogy ha később érkezik egy magasabb prioritású beteg, az megelőzheti a még várakozó betegeket.

A már kivett, feldolgozás alatt álló beteget viszont nem szakítja meg automatikusan.

## **9. Azonos prioritás és AtomicLong**

A `PriorityBlockingQueue` nem garantálja az azonos prioritású elemek FIFO sorrendjét.

Ha ezt szeretnénk biztosítani, használhatunk egy egyedi sorszámot.

```
import java.util.concurrent.atomic.AtomicLong;

class Patient {
    private static final AtomicLong NEXT_ID =
        new AtomicLong(0);

    private final long arrivalOrder;
    private final String name;
    private final int priority;

    public Patient(String name, int priority) {
        this.name = name;
        this.priority = priority;

        this.arrivalOrder =
            NEXT_ID.getAndIncrement();
    }

    public long getArrivalOrder() {
        return arrivalOrder;
    }

    public int getPriority() {
        return priority;
    }

    public String getName() {
        return name;
    }
}
```

A `static` miatt az összes `Patient` objektum ugyanazt a számlálót használja.

Az `AtomicLong` biztosítja, hogy párhuzamos objektumlétrehozás esetén se kapjon két beteg azonos sorszámot (a számláló túlcsordulásától eltekintve).

```
BlockingQueue<Patient> patients =
    new PriorityBlockingQueue<>(
        10,
        Comparator.comparingInt(Patient::getPriority)
                  .reversed()
                  .thenComparingLong(
                      Patient::getArrivalOrder
                  )
    );
```

**Fontos pontosítás:** ez az objektumok sorszámkiosztási sorrendjét reprezentálja, nem feltétlenül a tényleges queue-ba helyezés sorrendjét. Ha két szál különböző időpontban helyezi be a már létrehozott objektumokat, a kettő eltérhet.

A ZH-n ezért mindig a feladatban definiált érkezési sorrend alapján alakítsd ki ezt a mezőt.

## **10. PriorityBlockingQueue és párhuzamos feldolgozás**

Tegyük fel, hogy két orvos dolgozik egy kórházban.

```
Patient patient = patients.take();

treat(patient);
```

A queue a kivétel pillanatában elérhető legmagasabb prioritású elemet adja oda, ha ennek megfelelő Comparatort használunk.

Ez viszont nem jelenti azt, hogy a betegek feldolgozása is prioritási sorrendben fejeződik be.

A beteget vettük ki először, B mégis hamarabb végez.

Három fontos szabály:

- A prioritás az aktuálisan sorban található elemek kivételi sorrendjére vonatkozik.
- A később érkező magas prioritású feladat nem szakítja meg a már futó feladatot.
- Több consumer esetén a befejezési sorrend eltérhet a kivételi sorrendtől.

## **11. Starvation – Alacsony prioritású feladatok kiéheztetése**

Ha folyamatosan magas prioritású feladatok érkeznek, előfordulhat, hogy az alacsony prioritású feladatok hosszú ideig nem kerülnek sorra.

Várakozó feladatok

Task 1

## **5**

Task 2

## **5**

Task 3

## **4**

Task 4

## **1**

Az első 5-ös feladatot feldolgozzuk, de érkezik egy új 5-ös.

Task 2

## **5**

Új task

## **5**

Task 3

## **4**

Task 4

## **1**

Az 1-es prioritású feladat továbbra is vár.

Ez nem deadlock, mert a rendszer továbbra is dolgozik. Az adott alacsony prioritású feladat viszont kiéhezhet.

Lehetséges megoldás az *aging*, vagyis a régóta várakozó feladatok prioritásának fokozatos növelése. Ennek megvalósításánál azonban figyelni kell a következő problémára.

## **12. Fontos csapda: módosítható prioritás**

Tegyük fel, hogy a `Task` prioritása módosítható.

```
Task task = new Task("A", 1);

queue.add(task);

task.setPriority(100);
```

A `PriorityBlockingQueue` **nem rendezi át automatikusan az elemeit**, amikor egy már behelyezett objektum rendezéshez használt mezője megváltozik.

Az sem elegendő, ha a prioritást `AtomicInteger` típussal tároljuk. Az atomic típus biztosíthatja az érték láthatóságát, de a queue belső rendezését nem frissíti.

Ezért célszerű:

```
private final int priority;
```

Ha mégis módosítani kell egy sorban várakozó elem prioritását, megfelelő koordináció mellett eltávolíthatjuk és újra behelyezhetjük. A teljes eltávolítás–módosítás–beszúrás műveletsor azonban önmagában nem atomi.

## **13. Iterálás a PriorityBlockingQueue elemein**

Egy gyakori téves feltételezés:

```
for (Task task : queue) {
    System.out.println(task.getPriority());
}
```

Ez nem garantáltan prioritási sorrendben írja ki az elemeket.

A `PriorityBlockingQueue` a következő elem kiválasztását garantálja, nem a teljes belső tároló rendezett bejárását.

| Művelet      | Prioritási sorrend         |
| ------------ | -------------------------- |
| `take()`     | Igen                       |
| `poll()`     | Igen                       |
| `peek()`     | A következő elemet mutatja |
| `iterator()` | Nem garantált              |
| `forEach()`  | Nem garantált              |
| `toString()` | Nem garantált              |

Ha rendezett listát szeretnénk készíteni anélkül, hogy kiürítenénk a sort:

```
List<Task> snapshot = new ArrayList<>(queue);

snapshot.sort(comparator);
```

Ez egy lokális, rendezett másolat lesz. Ha közben más szálak is módosítják a queue-t, nem feltétlenül reprezentálja annak egyetlen pontos időpillanatbeli állapotát.

## **14. Kapcsolat a PetShop beadandóval**

Tegyük fel, hogy a ZH-n a PetShop feladatot annyival módosítják, hogy a pénztáros mindig a drágább állatokhoz tartozó, még várakozó fizetési kérelmeket dolgozza fel először.

Az eredeti megoldás:

```
private BlockingQueue<CheckoutRequest> checkoutQueue;
```

```
this.checkoutQueue = new LinkedBlockingQueue<>();
```

### **A módosított megoldás**

```
this.checkoutQueue =
    new PriorityBlockingQueue<>(
        10,
        Comparator.comparingInt(
            (CheckoutRequest request) ->
                request.getPet().getPrice()
        ).reversed()
    );
```

Ennyi elegendő lenne a fizetési sor rendezési szabályának megváltoztatásához.

A következő metódusokat nem kellene módosítani:

```
public void goToCheckout(CheckoutRequest request)
        throws InterruptedException {

    checkoutQueue.put(request);
}
```

```
public CheckoutRequest getNextCheckout()
        throws InterruptedException {

    return checkoutQueue.take();
}
```

A `Cashier` osztály működése is változatlan maradhatna.

**PetShop – módosított kasszasor**

FIFODrágább előszörOlcsóbb először

Kivételi sorrend

1\.

**Pufi**

ChineseHamster

5000 Ft

2\.

**Gizmó**

SenegalParrot

75 000 Ft

3\.

**Szuzi**

CornSnake

30 000 Ft

4\.

**Macsek**

TurkishAngora

120 000 Ft

5\.

**Piggy**

GuineaPig

12 000 Ft

Feltételezzük, hogy mind az öt fizetési kérelem már a kasszasorban van.

Ez jól mutatja, miért volt hasznos az eredeti kódban `BlockingQueue` interfészt használni a mező típusaként.

Az implementációt lecserélhetjük anélkül, hogy az összes hozzá tartozó metódust át kellene írnunk.

## **15. JavaDocs gyorskeresés**

| Dokumentáció                                                                                                                                                 | Keresendő metódusok                                                     |
| ------------------------------------------------------------------------------------------------------------------------------------------------------------ | ----------------------------------------------------------------------- |
| [PriorityBlockingQueue](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/PriorityBlockingQueue.html?utm_source=chatgpt.com) | Constructors, `take`, `poll`, `comparator`                              |
| [Comparable](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Comparable.html?utm_source=chatgpt.com)                                  | `compareTo`                                                             |
| [Comparator](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/Comparator.html?utm_source=chatgpt.com)                                  | `compare`, `comparingInt`, `comparingLong`, `reversed`, `thenComparing` |
| [Integer](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Integer.html?utm_source=chatgpt.com)                                        | `compare`                                                               |
| [Long](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Long.html?utm_source=chatgpt.com)                                              | `compare`                                                               |
| [AtomicLong](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/atomic/AtomicLong.html?utm_source=chatgpt.com)                | `getAndIncrement`                                                       |

## **16. ZH-ra megjegyzendő kódminták**

| Követelmény                     | Megoldás                           |
| ------------------------------- | ---------------------------------- |
| Növekvő természetes sorrend     | `Integer.compare(this.x, other.x)` |
| Csökkenő természetes sorrend    | `Integer.compare(other.x, this.x)` |
| Külső rendezési szabály         | `Comparator<T>`                    |
| Egész mező szerint rendezés     | `Comparator.comparingInt(T::getX)` |
| Szöveges mező szerint rendezés  | `Comparator.comparing(T::getName)` |
| Sorrend megfordítása            | `.reversed()`                      |
| Másodlagos rendezés             | `.thenComparing(...)`              |
| Szálbiztos prioritásos sor      | `PriorityBlockingQueue<T>`         |
| Várakozás a következő feladatra | `queue.take()`                     |
| Egyedi sorszám generálása       | `AtomicLong.getAndIncrement()`     |

# **9. lecke – Tudásellenőrzés**

## **Elméleti mini ZH**

0/5

**1. Mit ad vissza az első take() hívás?**

BlockingQueue\<Integer> q =\
&#x20;   new PriorityBlockingQueue<>();\
q.add(10);\
q.add(3);\
q.add(7);\
System.out.println(q.take());

10

3

7

Nem meghatározható



**2. Milyen sorrendet határoz meg ez a compareTo()?**

public int compareTo(Task other) {\
&#x20;   return Integer.compare(\
&#x20;       other.priority, this.priority);\
}

Növekvő prioritási sorrendet

Érkezési sorrendet

Csökkenő prioritási sorrendet

Véletlenszerű sorrendet



**3. Mit jelent a PriorityBlockingQueue<>(10) konstruktorban a 10?**

A maximális elemszámot

A kezdeti tárolókapacitást

A maximális prioritást

A consumer szálak számát



**4. Garantálja-e a PriorityBlockingQueue az azonos prioritású elemek érkezési sorrendjét?**

Igen, minden esetben.

Igen, ha több consumer van.

Nem, ehhez további rendezési feltétel szükséges.

Csak akkor, ha put() metódust használunk.



**5. Milyen hatással van egy már sorban lévő objektum prioritási mezőjének módosítása a queue-ra?**

A queue automatikusan újrarendeződik.

A queue automatikusan eltávolítja az objektumot.

IllegalStateException keletkezik.

A queue belső sorrendje nem frissül automatikusan.



Válaszok ellenőrzéseÚjrakezdés

## **Gyakorlati feladat – Kórházi szimuláció**

Egy kórházban a betegek vizsgálati kérelmeket küldenek. Három orvos folyamatosan feldolgozza a kérelmeket.

Minden beteg rendelkezik névvel, 1–5 közötti sürgősségi értékkel és egyedi érkezési sorszámmal. Az 5-ös a legsürgősebb eset. Azonos sürgősség esetén a kisebb sorszámú beteg kerül előre.

```
class Patient implements Comparable<Patient> {
    private final String name;
    private final int priority;
    private final long arrivalOrder;

    // Konstruktor
    // Getterek

    @Override
    public int compareTo(Patient other) {
        // TODO
    }
}
```

```
class Hospital {
    private final BlockingQueue<Patient> patients;

    // Konstruktor

    public void addPatient(Patient patient)
            throws InterruptedException {
        // TODO
    }

    public Patient getNextPatient()
            throws InterruptedException {
        // TODO
    }
}
```

**Feladatod:**

1. Implementáld a `Patient` osztály `compareTo()` metódusát mindkét rendezési feltétel alapján.
2. Generálj egyedi sorszámokat `AtomicLong` segítségével.
3. Implementáld a `Hospital` osztályt `PriorityBlockingQueue` használatával.
4. Implementálj egy folyamatosan működő, megszakítható `Doctor implements Runnable` osztályt.
5. Oldd meg a rendezést másodszor is, ezúttal `Comparable` helyett `Comparator` használatával.

Bónusz: egészítsd ki a programot úgy, hogy minden beteg megvárhassa a saját vizsgálatának befejeződését, a PetShop `CheckoutRequest` mintájához hasonlóan.

A leckében szereplő kódrészletek szemléltető példák, külön nem fordítottam le és nem futtattam őket.

**A következő lecke:&#x20;**`wait()`**,&#x20;**`notify()`**&#x20;és&#x20;**`notifyAll()`**.** Megtanuljuk, hogyan kommunikálhatnak a szálak BlockingQueue nélkül, miért szükséges a synchronized blokk a várakozáshoz, miért kell `while` ciklust használni `if` helyett, és pontosan melyik zárat engedi el a `wait()` metódus.

# **10. lecke – wait(), notify() és notifyAll()**

3\. fázis – Részletes tanulás10/14. lecke

Ebben a leckében megtanuljuk, hogyan lehet a szálakat egy közös feltétel alapján várakoztatni és értesíteni `BlockingQueue` nélkül.

A három legfontosabb vizsgaszabály:

- A `wait()`, `notify()` és `notifyAll()` hívásakor birtokolni kell az érintett objektum monitorát.
- A `wait()` elengedi annak az objektumnak a monitorát, amelyen meghívtuk.
- A várakozási feltételt `while` ciklussal ellenőrizzük, nem `if`-fel.

## **1. Milyen problémát oldanak meg?**

Tegyük fel, hogy egy gyereknek meg kell várnia, amíg a szülő befejezi a vásárlást.

### **Hibás megoldás – tevékeny várakozás**

```
private final AtomicBoolean finished =
    new AtomicBoolean(false);

public void awaitParent() {
    while (!finished.get()) {
        // Várakozás
    }
}
```

A memórialáthatóság megfelelő, de a gyerek folyamatosan ellenőrzi a feltételt, feleslegesen használva a processzort.

### **Jobb megoldás – blokkoló várakozás**

```
private boolean finished = false;

public synchronized void awaitParent()
        throws InterruptedException {

    while (!finished) {
        wait();
    }
}

public synchronized void finish() {
    finished = true;
    notifyAll();
}
```

Ebben az esetben a gyerek szála nem végez folyamatos ellenőrzést. Várakozik, amíg értesítést kap, majd újra megvizsgálja a feltételt.

## **2. A három metódus**

A `wait()`, `notify()` és `notifyAll()` az `Object` osztály metódusai, ezért minden Java-objektum rendelkezik velük.

| Metódus                        | Működés                                                      |
| ------------------------------ | ------------------------------------------------------------ |
| `wait()`                       | Elengedi az adott monitort, és várakozik                     |
| `wait(long millis)`            | Időkorlátosan várakozik                                      |
| `wait(long millis, int nanos)` | Finomabban megadható időkorlátos várakozás                   |
| `notify()`                     | Értesít egy tetszőleges, az adott objektumon várakozó szálat |
| `notifyAll()`                  | Értesíti az adott objektumon várakozó összes szálat          |

Egyik értesítési metódus sem garantálja, hogy az értesített szál azonnal folytathatja a működését. Előbb újra meg kell szereznie a monitort.

## **3. Miért szükséges a synchronized?**

A következő kód hibás:

```
Object lock = new Object();

lock.wait();
```

Futás közben `IllegalMonitorStateException` keletkezhet, mert a hívó szál nem birtokolja a `lock` monitorát.

Helyesen:

```
synchronized (lock) {
    lock.wait();
}
```

Ugyanez érvényes az értesítésre is:

```
synchronized (lock) {
    lock.notifyAll();
}
```

### **Synchronized metódussal**

```
public synchronized void await()
        throws InterruptedException {

    wait();
}
```

Ez egyenértékű a következővel:

```
public void await() throws InterruptedException {
    synchronized (this) {
        this.wait();
    }
}
```

### **Gyakori ZH-csapda**

```
synchronized (lockA) {
    lockB.wait();
}
```

Ha a szál nem birtokolja `lockB` monitorát is, ez hibás.

**Mindig ugyanazon az objektumon hívd meg a várakozási és értesítési metódusokat, amelynek a monitorát megszerezted.**

## **4. Pontosan hogyan működik a wait()?**

Elsőre furcsának tűnhet, hogy egy synchronized blokkon belül várakozunk. Az előző leckékben azt tanultuk, hogy ez akár deadlockot is okozhat.

A `wait()` azonban különleges: várakozás közben elengedi a hozzá tartozó monitort.

**wait() és notifyAll() szimuláció**

1/7. lépés

**Child**

Ellenőrzi a feltételt

**Parent**

Még nem végzett

Monitor tulajdonosa

## **Child**

**finished**

false

A gyerek megszerzi a monitort, és ellenőrzi a finished változót.

ElőzőKövetkező

Egy lehetséges végrehajtási sorrend, leegyszerűsített szálállapotokkal.

A legfontosabb részlet: a `wait()` csak akkor tér vissza normálisan, amikor a szál újra megszerezte az adott monitort.

## **5. Thread.sleep() és wait() különbsége**

| Tulajdonság                    | `Thread.sleep()`      | `wait()`                          |
| ------------------------------ | --------------------- | --------------------------------- |
| Melyik osztály metódusa?       | `Thread`              | `Object`                          |
| Static metódus?                | Igen                  | Nem                               |
| Monitor birtoklása szükséges?  | Nem                   | Igen                              |
| Elengedi az érintett monitort? | Nem                   | Igen                              |
| Megszakítható?                 | Igen                  | Igen                              |
| Értesítéssel felébreszthető?   | Nem                   | Igen                              |
| Tipikus cél                    | Időzített késleltetés | Feltétel teljesülésének megvárása |

### **A wait() minden birtokolt zárat elenged?**

Nem!

```
synchronized (lockA) {
    synchronized (lockB) {
        lockB.wait();
    }
}
```

Várakozás közben:

- `lockB` monitorát elengedi.
- `lockA` monitorát továbbra is birtokolja.

Ezért beágyazott synchronized blokkok esetében a `wait()` használata mellett is kialakulhat deadlock.

## **6. Miért while és nem if?**

Ez az egyik legfontosabb elméleti és gyakorlati vizsgakérdés.

Tegyük fel, hogy több consumer vár arra, hogy egy tárolóban legyen legalább egy elem.

### **Hibás megoldás**

```
public synchronized String consume()
        throws InterruptedException {

    if (items.isEmpty()) {
        wait();
    }

    return items.remove();
}
```

### **Helyes megoldás**

```
public synchronized String consume()
        throws InterruptedException {

    while (items.isEmpty()) {
        wait();
    }

    return items.remove();
}
```

Miért szükséges újra ellenőrizni a feltételt?

### **A) Másik szál megelőzhet**

Tegyük fel, hogy két consumer várakozik, és a producer egyetlen elemet helyez a tárolóba.

**if és while összehasonlítása**

if – hibáswhile – helyes

**Consumer A**

Várakozik

**Consumer B**

Várakozik

Tároló elemszáma

# **0**

1/5. lépésMindkét consumer üres tárolóra vár.

ElőzőKövetkező

### **B) Spurious wakeup – Indokolatlan felébredés**

A Java megengedi, hogy egy várakozó szál explicit értesítés nélkül is visszatérjen a `wait()` metódusból.

Ezt *spurious wakeupnak* nevezzük.

Ha `while` ciklust használunk, ez sem okoz hibát, mert a szál ismét ellenőrzi a feltételt.

### **C) Az értesítés nem feltétlenül nekünk szól**

Lehetséges, hogy különböző szálak különböző feltételek teljesülésére várnak ugyanazon a monitoron.

A `notifyAll()` mindegyiküket értesítheti, de nem biztos, hogy mindegyik feltétele teljesült.

**Az értesítés nem azt jelenti, hogy a feltétel biztosan teljesült. Csak azt, hogy érdemes újra ellenőrizni.**

## **7. notify() és notifyAll() különbsége**

Tegyük fel, hogy öt szál ugyanazon az objektumon várakozik.

notify()notifyAll()

**T1**

WAITING

**T2**

WAITING

**T3**

Értesítve

**T4**

WAITING

**T5**

WAITING

Értesített szálak száma

# **1/5**

Egy tetszőleges szál kap értesítést. Nem garantált, hogy melyik.

| Tulajdonság                        | `notify()`      | `notifyAll()`            |
| ---------------------------------- | --------------- | ------------------------ |
| Hány várakozó szálat értesít?      | Egyet           | Mindegyiket              |
| Kiválasztható a konkrét szál?      | Nem             | Nem szükséges            |
| Elengedi a monitort?               | Nem             | Nem                      |
| Az értesített szál azonnal fut?    | Nem garantált   | Nem garantált            |
| Különböző várakozási feltételeknél | Problémás lehet | Általában biztonságosabb |

### **Mikor használj notifyAll()-t?**

Például amikor:

- minden gyereknek meg kell várnia a szülőt;
- többféle feltételre várnak a szálak;
- több producer és consumer használja ugyanazt a monitort;
- nem tudod garantálni, hogy a `notify()` megfelelő szálat értesítene.

A `notify()` használata bizonyos esetekben hatékonyabb lehet, mert nem ébreszt fel szükségtelenül sok szálat.

**A ZH-n általában a&#x20;**`notifyAll()`**&#x20;a biztonságosabb kiindulópont.**

## **8. Lost notification – Elveszett értesítés**

A `notify()` és a `notifyAll()` nem tárolja el az értesítést a később érkező szálak számára.

### **Hibás implementáció**

```
public synchronized void awaitCompletion()
        throws InterruptedException {

    wait();
}

public synchronized void complete() {
    notifyAll();
}
```

Mi történik, ha a `complete()` hamarabb fut le, mint az `awaitCompletion()`?

A consumer akár határozatlan ideig várhat, annak ellenére, hogy a munka már befejeződött.

### **Helyes implementáció**

```
private boolean completed = false;

public synchronized void awaitCompletion()
        throws InterruptedException {

    while (!completed) {
        wait();
    }
}

public synchronized void complete() {
    completed = true;
    notifyAll();
}
```

Ha a `complete()` fut le először, a `completed` változó értéke már `true`.

A consumer később megérkezik, megvizsgálja a feltételt, és várakozás nélkül továbbhalad.

**Nem az értesítést kell eltárolnunk, hanem az állapotot, amelyről az értesítés szól.**

### **BlockingQueue esetén miért nincs ugyanez a probléma?**

```
queue.add(true);
```

Ha még senki sem várakozik, a token a sorban marad. A később érkező szál is átveheti.

Ezzel szemben:

```
notifyAll();
```

önmagában nem tárol el semmit.

## **9. Teljes példa – Producer-consumer BlockingQueue nélkül**

Most megvalósítjuk a korábbi `Storage` osztály működését hagyományos `Queue`, `synchronized`, `wait()` és `notifyAll()` segítségével.

```
import java.util.Queue;
import java.util.LinkedList;

public class Storage {

    private final Queue<String> items =
        new LinkedList<>();

    private final int capacity;

    public Storage(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException(
                "Invalid capacity"
            );
        }

        this.capacity = capacity;
    }

    public synchronized void put(String item)
            throws InterruptedException {

        while (items.size() >= capacity) {
            wait();
        }

        items.add(item);

        notifyAll();
    }

    public synchronized String take()
            throws InterruptedException {

        while (items.isEmpty()) {
            wait();
        }

        String item = items.remove();

        notifyAll();

        return item;
    }

    public synchronized int size() {
        return items.size();
    }
}
```

### **A put() működése**

Ha megtelt a tároló, a producer elengedi a monitort és várakozik.

Amikor egy consumer eltávolít egy elemet, meghívja a `notifyAll()` metódust. A producer visszaszerezheti a monitort, ismét ellenőrizheti a kapacitást, majd behelyezheti az elemét.

### **A take() működése**

Ha üres a tároló, a consumer várakozik.

Amikor egy producer új elemet helyez be, értesíti a várakozó szálakat. A consumer ismét ellenőrzi, hogy van-e elérhető elem.

**Producer – put()**

Ha tele van:

`wait()`

Ha van hely:

`items.add(item)`

`notifyAll()`

**Consumer – take()**

Ha üres:

`wait()`

Ha van elem:

`items.remove()`

`notifyAll()`

**Közös Queue**

Mindkét művelet ugyanazt a monitort használja.

### **Miért használható itt egyszerű LinkedList?**

Mert minden konkurens hozzáférést ugyanazzal a monitorral védünk.

A `LinkedList` nem lett önmagában szálbiztos, de az azt körülvevő `Storage` osztály szálbiztos hozzáférést biztosít.

### **Miért nincs itt deadlock, pedig synchronized metódusban várunk?**

Mert a `wait()` elengedi a `Storage` monitorát, így a másik szál beléphet, és módosíthatja a feltételt.

A korábbi hibás `synchronized` + `BlockingQueue.take()` kombináció ezzel szemben nem engedte el a külső monitort.

## **10. Kivételek és megszakítás**

A `wait()` megszakítható művelet.

```
public synchronized void awaitCompletion()
        throws InterruptedException {

    while (!completed) {
        wait();
    }
}
```

Ha ezt egy `Runnable` osztályban hívjuk meg:

```
@Override
public void run() {
    try {
        resource.awaitCompletion();

        System.out.println("Completed");

    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
}
```

A megszakított szálnak a `wait()` esetén is vissza kell szereznie az adott monitort, mielőtt az `InterruptedException` kivétel továbbadódhat.

### **Időkorlátos várakozás**

```
synchronized (lock) {
    lock.wait(3000);
}
```

A szál értesítés, megszakítás, indokolatlan felébredés vagy az időkorlát lejárta miatt is felébredhet.

Ez nem garantálja, hogy a várt feltétel teljesült. A monitor visszaszerzése miatt a metódus tényleges visszatérése később is történhet.

### **Fontos csapda**

```
while (!completed) {
    wait(3000);
}
```

Ez nem azt jelenti, hogy összesen legfeljebb három másodpercig várunk. Minden iterációban újra kezdődhet egy három másodperces várakozás.

Ha teljes várakozási időkorlátra van szükségünk, a hátralévő időt is nyilván kell tartani.

## **11. Kapcsolat a PetShop beadandóval**

A beadandóban `BlockingQueue<Boolean>` segítségével oldottuk meg a befejezési jelzéseket. Most nézzük meg, hogyan lehetne ugyanezt `wait()` és `notifyAll()` segítségével implementálni.

### **A) Parent – Hazaindulási jelzés**

Eredeti megoldás:

```
private BlockingQueue<Boolean> familyFinished;
```

A gyerek:

```
public void awaitFamilyFinished()
        throws InterruptedException {

    familyFinished.take();
}
```

A szülő:

```
for (int i = 0; i < numberOfChildren; i++) {
    familyFinished.add(true);
}
```

### **Alternatív megoldás**

```
private boolean familyFinished = false;

public synchronized void awaitFamilyFinished()
        throws InterruptedException {

    while (!familyFinished) {
        wait();
    }
}

public synchronized void finishShopping() {
    familyFinished = true;

    notifyAll();
}
```

Most már elegendő egyetlen `finishShopping()` hívás.

**BlockingQueue**

Három gyerek esetén

true

true

true

Három külön token szükséges.

**wait / notifyAll**

Három gyerek esetén

`finished = true`

Egy állapotváltozás és egy notifyAll().

A `familyFinished` boolean ebben a megoldásban tartós állapotot reprezentál. A később érkező gyerek is továbbhaladhat, ha a szülő már befejezte a vásárlást.

### **B) CheckoutRequest – Fizetés befejezésének jelzése**

Az eredeti `BlockingQueue<Boolean>` helyett:

```
public class CheckoutRequest {

    private final Parent parent;
    private final Pet pet;

    private boolean completed = false;

    public CheckoutRequest(Parent parent, Pet pet) {
        this.parent = parent;
        this.pet = pet;
    }

    public synchronized void completeRequest() {
        completed = true;

        notifyAll();
    }

    public synchronized void awaitRequestCompletion()
            throws InterruptedException {

        while (!completed) {
            wait();
        }
    }

    public Parent getParent() {
        return parent;
    }

    public Pet getPet() {
        return pet;
    }
}
```

A pénztáros és a szülő kódját nem kellene módosítani, mert a metódusok neve és használata ugyanaz maradt.

Ez egy alternatív implementáció, nem az eredeti beadandó módosítása.

## **12. Mikor melyik kommunikációs mechanizmust használd?**

| Követelmény                                  | Ajánlott eszköz                                |
| -------------------------------------------- | ---------------------------------------------- |
| Beérkező kérelmek feldolgozása               | `BlockingQueue`                                |
| Prioritásos kérelmek feldolgozása            | `PriorityBlockingQueue`                        |
| Egy aszinkron feladat eredményének megvárása | `Future`                                       |
| Közös feltétel teljesülésének megvárása      | `wait()` + `notifyAll()`                       |
| Egyetlen logikai jelző szálbiztos kezelése   | `AtomicBoolean`                                |
| Egyszeri jelzés több várakozó szálnak        | `CountDownLatch` vagy `wait()` + `notifyAll()` |
| Több összetartozó állapotváltozó kezelése    | `synchronized`                                 |
| Több külön várakozási feltétel kezelése      | `ReentrantLock` + `Condition`                  |

Ha a ZH feladatleírása konkrét mechanizmust ír elő, természetesen azt kell használnod.

## **13. ZH-ra megjegyzendő általános kódminta**

Szinte minden `wait()` és `notifyAll()` alapú feladat visszavezethető erre a szerkezetre:

```
private final Object lock = new Object();

private boolean condition = false;

public void awaitCondition()
        throws InterruptedException {

    synchronized (lock) {
        while (!condition) {
            lock.wait();
        }
    }
}

public void signalCondition() {
    synchronized (lock) {
        condition = true;

        lock.notifyAll();
    }
}
```

Figyeld meg a négy alapvető elemet:

1. Közös, változatlan referencia a monitorhoz.
2. Megosztott feltétel.
3. A feltétel `while` ciklusos ellenőrzése.
4. Állapotmódosítás és értesítés ugyanazon monitor védelmében.

Itt a `condition` változónak nem kell `AtomicBoolean` típusúnak lennie, mert minden hozzáférés ugyanazon monitor védelmében történik.

### **Miért nem számít tevékeny várakozásnak a while ciklus?**

```
while (!condition) {
    lock.wait();
}
```

Mert a `wait()` blokkolja a szálat. A ciklus nem fut folyamatosan, csak a szál felébredésekor ellenőrzi újra a feltételt.

## **14. Leggyakoribb ZH-hibák**

| Hibás megoldás                                           | Probléma                                    |
| -------------------------------------------------------- | ------------------------------------------- |
| `wait()` synchronized nélkül                             | `IllegalMonitorStateException`              |
| `notifyAll()` synchronized nélkül                        | `IllegalMonitorStateException`              |
| `if (!condition) wait()`                                 | Nem ellenőrzi újra a feltételt              |
| `synchronized(a) { b.wait(); }`                          | Nem megfelelő monitor, ha `b` nincs zárolva |
| `wait()` állapotváltozó nélkül                           | Elveszett értesítés lehetősége              |
| `notify()` több különböző feltételnél                    | Nem megfelelő szál kaphat értesítést        |
| `while (!condition) {}`                                  | Tevékeny várakozás                          |
| `sleep()` synchronized blokkon belül                     | A monitor foglalt marad                     |
| Az állapot védetlen módosítása                           | Race condition és visibility probléma       |
| Annak feltételezése, hogy `notifyAll()` elengedi a zárat | Hibás végrehajtási modell                   |

## **15. JavaDocs gyorskeresés**

| Dokumentáció                                                                                                                                                    | Keresendő metódusok                   |
| --------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------- |
| [Object](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Object.html?utm_source=chatgpt.com)                                             | `wait`, `notify`, `notifyAll`         |
| [Thread](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Thread.html?utm_source=chatgpt.com)                                             | `sleep`, `interrupt`                  |
| [Thread.State](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Thread.State.html?utm_source=chatgpt.com)                                 | `WAITING`, `BLOCKED`, `TIMED_WAITING` |
| [IllegalMonitorStateException](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/IllegalMonitorStateException.html?utm_source=chatgpt.com) | A kivétel jelentése                   |
| [Condition](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/locks/Condition.html?utm_source=chatgpt.com)                      | `await`, `signal`, `signalAll`        |
| [JLS – Wait Sets and Notification](https://docs.oracle.com/javase/specs/jls/se21/html/jls-17.html?utm_source=chatgpt.com#jls-17.2)                              | A várakozás részletes szabályai       |

A vizsgán fontos tudnod, hogy a `wait()` és `notifyAll()` metódusokat az **Object**, nem a Thread dokumentációjában kell keresned.

# **10. lecke – Tudásellenőrzés**

## **Elméleti mini ZH**

0/5

**1. Melyik osztályban vannak definiálva a wait(), notify() és notifyAll() metódusok?**

Thread

Runnable

Object

ExecutorService



**2. Melyik monitort engedi el a szál az alábbi kódban?**

synchronized (a) {\
&#x20;   synchronized (b) {\
&#x20;       b.wait();\
&#x20;   }\
}

Mindkettőt

Csak a-t

Csak b-t

Egyiket sem



**3. Miért kell while ciklust használni a wait() körül?**

Mert az if blokkban nem fordul le a wait().

Mert a feltétel felébredéskor nem feltétlenül teljesül.

Mert a while automatikusan szálbiztossá teszi a változókat.

Mert különben mindig busy waiting alakul ki.



**4. Mi történik, amikor egy szál synchronized blokkon belül meghívja a notifyAll()-t?**

Azonnal elengedi a monitort.

Minden várakozó szál egyszerre futni kezd.

Értesíti a várakozó szálakat, de továbbra is birtokolja a monitort.

Megszakítja az összes várakozó szálat.



**5. A notifyAll() akkor fut le, amikor egyetlen szál sem várakozik. Mi történik?**

Eltárolódik az értesítés a következő szál számára.

Nem történik értesítés; a később érkező szál számára nem marad token.

InterruptedException keletkezik.

A következő wait() automatikusan visszatér.



Válaszok ellenőrzéseÚjrakezdés

## **Gyakorlati feladat – Közös indulás**

Egy buszos kiránduláson öt utas és egy sofőr van.

Minden utas külön szálon fut. Az utasok különböző időpontokban érkeznek meg a buszhoz, majd megvárják az indulást.

A sofőr csak akkor indíthatja el a buszt, ha mind az öt utas megérkezett. Az induláskor minden utas továbbhaladhat.

Adott osztály:

```
class Bus {

    private int arrivedPassengers = 0;

    private boolean departed = false;

    private final int capacity = 5;

    public void arrive() {
        // TODO
    }

    public void awaitAllPassengers()
            throws InterruptedException {
        // TODO
    }

    public void depart() {
        // TODO
    }

    public void awaitDeparture()
            throws InterruptedException {
        // TODO
    }
}
```

**Feladatod:**

1. Implementáld mind a négy metódust.
2. Használj `synchronized`, `wait()` és `notifyAll()` mechanizmust.
3. Biztosítsd, hogy a sofőr megvárja mind az öt utast.
4. Biztosítsd, hogy minden utas megvárja a busz indulását.
5. Kezeld helyesen a különböző várakozási feltételeket.
6. Ne használj `BlockingQueue`-t, atomic típusokat vagy tevékeny várakozást.
7. Gondold át, hogy a `notifyAll()` helyettesíthető-e mindenhol `notify()`-jal.

Bónusz: implementáld a `Passenger`, `Driver` és `Main` osztályokat is, `ExecutorService` használatával.

A leckében szereplő kódrészletek oktatási példák, külön nem fordítottam le és nem futtattam őket.

**A következő lecke: Lock, ReentrantLock és Condition.** Megtanuljuk az explicit zárolást, a `lock()`, `unlock()`, `tryLock()`, `lockInterruptibly()`, `await()`, `signal()` és `signalAll()` metódusokat, a `finally` blokk fontosságát és a több különböző várakozási feltétel hatékony kezelését.

11. lecke – Lock, ReentrantLock és Condition
3. fázis – Részletes tanulás11/14. lecke
Ebben a leckében a synchronized és a wait()/notifyAll() alternatíváit tanuljuk meg.

A ReentrantLock nagyobb szabadságot biztosít a zárolás kezelésében, a Condition pedig lehetővé teszi, hogy különböző feltételekre várakozó szálakat külön-külön értesítsünk.
1. Mi az a Lock?
A Lock egy interfész, amely explicit zárolási lehetőséget biztosít.

A ReentrantLock ennek az egyik leggyakrabban használt implementációja.
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

private final Lock lock = new ReentrantLock();


A synchronized automatikusan megszerzi és elengedi a monitort. A Lock esetében nekünk kell erről gondoskodnunk.
Synchronized megoldás
private int count = 0;

public void increment() {
    synchronized (this) {
        count++;
    }
}


ReentrantLock megoldás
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


Mindkettő megfelelő szálbiztonságot biztosít, ha az összes konkurens hozzáférést ugyanazzal a zárral védjük.
Synchronized
Automatikus zárolás
Kritikus szakasz
Automatikus feloldás


ReentrantLock
lock.lock()

try blokk

finally: unlock()





2. A Lock legfontosabb metódusai
Metódus	Jelentés
lock()	Megszerzi a zárat, szükség esetén várakozik
unlock()	Elengedi a zárat
tryLock()	Várakozás nélkül megpróbálja megszerezni
tryLock(time, unit)	Időkorlátosan próbálja megszerezni
lockInterruptibly()	Megszakítható módon vár a zárra
newCondition()	A zárhoz tartozó Condition objektumot hoz létre
A ReentrantLock ezenfelül további állapotlekérdező metódusokat is biztosít.
ReentrantLock metódus	Jelentés
isLocked()	Birtokolja-e valamelyik szál a zárat?
isHeldByCurrentThread()	Az aktuális szál birtokolja-e?
getHoldCount()	Hányszor szerezte meg az aktuális szál?
hasQueuedThreads()	Várakoznak-e szálak a zárra?
getQueueLength()	A várakozó szálak becsült száma
Az állapotlekérdező metódusokat elsősorban diagnosztizálásra használjuk, nem a zárszerzés helyettesítésére.
3. Miért kötelező a finally blokk?
Hibás megoldás
public void process() {
    lock.lock();

    doSomething();

    lock.unlock();
}


Ha a doSomething() kivételt dob, az unlock() már nem hajtódik végre.

A zár foglalt maradhat, és a többi szál nem tud hozzáférni a védett erőforráshoz.
Helyes megoldás
public void process() {
    lock.lock();

    try {
        doSomething();
    } finally {
        lock.unlock();
    }
}


Kivétel és zárfeloldás szimulációja
[x] A doSomething() kivételt dob
[x] Az unlock() finally blokkban van
lock.lock()

doSomething()

lock.unlock()


A zár felszabadul

Más szálak megszerezhetik a zárat.



Miért a try előtt szerepel a lock.lock()?
Azért, mert csak akkor szabad meghívni az unlock() metódust, ha sikeresen megszereztük a zárat.

Ez különösen fontos a lockInterruptibly() és a tryLock() használatakor.

Ha olyan zárat próbálunk elengedni, amelyet nem birtokolunk, a ReentrantLock esetében IllegalMonitorStateException keletkezik.
4. Mit jelent a reentrant?
A reentrant jelentése: újrabelépő.

Ugyanaz a szál többször is megszerezheti ugyanazt a zárat anélkül, hogy saját magára kellene várnia.
private final ReentrantLock lock =
    new ReentrantLock();

public void methodA() {
    lock.lock();

    try {
        methodB();
    } finally {
        lock.unlock();
    }
}

public void methodB() {
    lock.lock();

    try {
        System.out.println("Working");
    } finally {
        lock.unlock();
    }
}


A ReentrantLock nyilvántartja, hogy az aktuális tulajdonos hányszor szerezte meg a zárat.
Művelet	Hold count	Zár állapota
Kezdőállapot	0	Szabad
methodA: lock()	1	Foglalt
methodB: lock()	2	Foglalt
methodB: unlock()	1	Foglalt
methodA: unlock()	0	Szabad
A zár csak akkor válik más szálak számára elérhetővé, amikor a számláló visszaér nullára.

A Java synchronized monitorjai szintén reentránsak.
5. tryLock() – Nem blokkoló zárszerzés
A synchronized esetében, ha egy másik szál birtokolja a monitort, várakoznunk kell.

A tryLock() lehetővé teszi, hogy megpróbáljuk megszerezni a zárat, de sikertelenség esetén más tevékenységet végezzünk.
if (lock.tryLock()) {
    try {
        // Kritikus szakasz
    } finally {
        lock.unlock();
    }
} else {
    // Más érdemi munka
}


Visszatérési érték	Jelentés
true	Sikeresen megszereztük a zárat
false	Nem sikerült megszerezni a zárat
lock() és tryLock() összehasonlítása
lock()tryLock()tryLock(3, SECONDS)

[x] Egy másik szál birtokolja a zárat
A zár foglalt


A művelet eredménye

Azonnal false értékkel tér vissza. A szál más feladatot végezhet.
Egyszerűsített modell, más versengő szálak és megszakítás nélkül.
Gyakori hiba
lock.tryLock();

try {
    count++;
} finally {
    lock.unlock();
}


A tryLock() visszatérési értékét nem szabad figyelmen kívül hagyni.

Előfordulhat, hogy a szál nem szerezte meg a zárat, mégis belép a kritikus szakaszba, majd megpróbálja elengedni a nem birtokolt zárat.
Másik gyakori hiba
while (!lock.tryLock()) {
    // Várakozás
}


Ez tevékeny várakozás. Ha mindenképpen meg kell szereznünk a zárat, általában egyszerűbb és megfelelőbb a lock().
6. Időkorlátos tryLock()
A tryLock() időkorlátot fogadó változata lehetővé teszi, hogy egy meghatározott ideig várjunk.
import java.util.concurrent.TimeUnit;

public boolean tryProcess()
        throws InterruptedException {

    if (lock.tryLock(3, TimeUnit.SECONDS)) {
        try {
            // Kritikus szakasz

            return true;
        } finally {
            lock.unlock();
        }
    }

    return false;
}


Ha három másodperc alatt nem sikerül megszerezni a zárat, a metódus false értékkel tér vissza.

Ez a művelet megszakítható, ezért InterruptedException-t is dobhat.
Deadlock elkerülése tryLock() segítségével
Tegyük fel, hogy két zárat kell egyszerre birtokolnunk.
public boolean performAction() {

    if (!lockA.tryLock()) {
        return false;
    }

    try {
        if (!lockB.tryLock()) {
            return false;
        }

        try {
            // Mindkét zárat birtokoljuk.
            return true;

        } finally {
            lockB.unlock();
        }

    } finally {
        lockA.unlock();
    }
}


Ha a második zár megszerzése sikertelen, az elsőt is elengedjük.

Ez a konkrét kódszerkezet nem vár határozatlan ideig a második zárra, miközben az elsőt birtokolja.

Viszont ha két szál folyamatosan azonos időpontokban próbálkozik újra, akár livelock is kialakulhat. Ezért a következetes zárolási sorrend továbbra is fontos megoldás.
7. lockInterruptibly()
Az előző leckékben megtanultuk, hogy a synchronized monitor megszerzésére váró szálat nem lehet egyszerűen megszakítással kimozdítani ebből a várakozásból.

A ReentrantLock erre külön metódust biztosít.
public void process() throws InterruptedException {

    lock.lockInterruptibly();

    try {
        // Kritikus szakasz

    } finally {
        lock.unlock();
    }
}


Ha a szál a zár megszerzésére várakozik, és megszakítják, InterruptedException-t kaphat.
Zárszerzési mód	Várakozhat?	Megszakítható várakozás?
synchronized	Igen	Nem
lock()	Igen	Nem
tryLock()	Nem vár a zár felszabadulására	–
tryLock(time, unit)	Igen, időkorlátosan	Igen
lockInterruptibly()	Igen	Igen
Kapcsolat az ExecutorService leállításával
Ha egy worker a lockInterruptibly() metódusban vár, a következő hívás megszakíthatja ezt a várakozást:
pool.shutdownNow();


A szál megfelelő kivételkezelés mellett befejezheti a feladatát.

Ez olyan programoknál előnyös, ahol fontos a gyors és szabályos leállítás.
8. Fairness – Igazságos zárolás
A ReentrantLock konstruktorában megadhatjuk, hogy a zár fair működésű legyen-e.
ReentrantLock lock = new ReentrantLock();


Alapértelmezetten nem fair.
ReentrantLock lock = new ReentrantLock(true);


Fair módban versengés esetén a zár általában a legrégebb óta várakozó szálat részesíti előnyben.
Non-fair lock
Várakozási sorT1
T2
T3

T4 is megszerezheti
Egy újonnan érkező szál megelőzhet másokat.


Fair lock
Várakozási sorT1
T2
T3

T1 előnyben
A régebb óta várakozó szálakat részesíti előnyben.



A fair működés csökkentheti a kiéheztetés veszélyét, de teljesítménybeli többletköltsége lehet.

Fontos, hogy a fair lock sem garantálja az operációs rendszer szálütemezésének igazságosságát. A paraméter nélküli tryLock() ráadásul nem veszi figyelembe a fairness beállítást.
Condition
9. Mi az a Condition?
A Condition az explicit zárakhoz tartozó várakozási és értesítési mechanizmus.
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

private final Lock lock = new ReentrantLock();

private final Condition condition =
    lock.newCondition();


A korábbi wait() és notifyAll() metódusok megfelelői:
Synchronized + Object	Lock + Condition
synchronized(lock)	lock.lock() + try-finally
wait()	condition.await()
notify()	condition.signal()
notifyAll()	condition.signalAll()
wait(timeout)	condition.await(time, unit)
Egyszerű várakozási példa
private final Lock lock = new ReentrantLock();

private final Condition finishedCondition =
    lock.newCondition();

private boolean finished = false;

public void awaitCompletion()
        throws InterruptedException {

    lock.lock();

    try {
        while (!finished) {
            finishedCondition.await();
        }
    } finally {
        lock.unlock();
    }
}

public void complete() {
    lock.lock();

    try {
        finished = true;

        finishedCondition.signalAll();
    } finally {
        lock.unlock();
    }
}


A Condition.await() működése hasonló az Object.wait() működéséhez:
- Elengedi a Conditionhöz tartozó zárat.
- Blokkolva várakozik.
- Felébredésekor újra megszerzi a zárat.
- A metódus visszatérése után újra ellenőrizzük a feltételt.
A signal() és a signalAll() nem engedi el a zárat. Az értesített szálaknak meg kell várniuk, amíg az aktuális tulajdonos meghívja az unlock()-ot.
Ugyanúgy szükséges a while?
Igen.
while (!finished) {
    finishedCondition.await();
}


A Condition esetében is előfordulhat indokolatlan felébredés, és más szálak is megváltoztathatják az állapotot az értesítés és a zár visszaszerzése között.
10. A Condition legfontosabb előnye – több várakozási feltétel
A wait() és notifyAll() esetében egy objektum monitorához egy közös várakozási halmaz tartozik.

A ReentrantLock esetében viszont egyetlen zárhoz több különböző Condition objektumot is létrehozhatunk.
private final Lock lock = new ReentrantLock();

private final Condition notEmpty =
    lock.newCondition();

private final Condition notFull =
    lock.newCondition();


Egy korlátozott kapacitású tároló esetében:
- A consumerek a notEmpty feltételre várnak.
- A producerek a notFull feltételre várnak.
Két külön várakozási csoport, de egyetlen közös zár.
Amikor egy producer behelyez egy elemet, csak a notEmpty feltételre várakozó szálak közül kell értesítenünk valakit.

Amikor egy consumer kivesz egy elemet, csak a notFull feltételre várakozó szálak közül kell értesítenünk valakit.

Ez hatékonyabb lehet, mint minden állapotváltozásnál az összes várakozó szálat felébreszteni.
11. Teljes producer-consumer implementáció ReentrantLockkal
Most harmadszor is megvalósítjuk ugyanazt a korlátozott kapacitású tárolót.

Korábban BlockingQueue-val, majd synchronized és wait() segítségével oldottuk meg. Ezúttal ReentrantLock és két külön Condition objektum segítségével.
import java.util.Queue;
import java.util.ArrayDeque;
import java.util.concurrent.locks.*;

public class Storage {

    private final Queue<String> items =
        new ArrayDeque<>();

    private final int capacity;

    private final Lock lock =
        new ReentrantLock();

    private final Condition notEmpty =
        lock.newCondition();

    private final Condition notFull =
        lock.newCondition();

    public Storage(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException();
        }

        this.capacity = capacity;
    }

    public void put(String item)
            throws InterruptedException {

        lock.lockInterruptibly();

        try {
            while (items.size() >= capacity) {
                notFull.await();
            }

            items.add(item);

            notEmpty.signal();

        } finally {
            lock.unlock();
        }
    }

    public String take()
            throws InterruptedException {

        lock.lockInterruptibly();

        try {
            while (items.isEmpty()) {
                notEmpty.await();
            }

            String item = items.remove();

            notFull.signal();

            return item;

        } finally {
            lock.unlock();
        }
    }

    public int size() {
        lock.lock();

        try {
            return items.size();
        } finally {
            lock.unlock();
        }
    }
}


A put() működése
Ha a tároló megtelt:
while (items.size() >= capacity) {
    notFull.await();
}


A producer a szabad helyre vár.

Ha sikeresen behelyezett egy elemet:
items.add(item);
notEmpty.signal();


Értesít egy elemre várakozó consumert.
A take() működése
Ha a tároló üres:
while (items.isEmpty()) {
    notEmpty.await();
}


A consumer új elemre vár.

Miután kivett egy elemet:
String item = items.remove();
notFull.signal();


Értesít egy szabad helyre várakozó producert.

Figyeld meg a feltételek sorrendjét: amire az egyik szereplő vár, azt a másik szereplő jelzi.
Két Condition interaktív szimulációja
Producer

Végrehajtható


Consumer

Végrehajtható



Tárolt elemek: 2/3put()
take()

A tároló kapacitása 3 elem.
 VisszaállításA szimulációban a felébresztett szál a zár felszabadulása után rögtön folytatódik. Valós végrehajtáskor a konkrét ütemezés eltérhet.
Próbáld meg először megtölteni, majd teljesen kiüríteni a tárolót. Mindkét esetben figyeld meg, hogy melyik Condition aktiválódik.
12. A három producer-consumer megoldás összehasonlítása
Tulajdonság	BlockingQueue	Synchronized + wait	Lock + Condition
Szálbiztos tárolás	Beépített	Saját implementáció	Saját implementáció
Blokkoló várakozás	take() / put()	wait()	await()
Értesítés	Automatikus	notifyAll()	signalAll() / signal()
Zárkezelés	Automatikus	Automatikus	Manuális
Külön várakozási csoportok	Belső implementáció	Egy monitoron nem	Igen
Implementáció nehézsége	Alacsony	Közepes	Magasabb
Hibalehetőségek	Kevesebb	Több	Több
Ha a ZH nem ír elő konkrét mechanizmust, és egyszerű producer-consumer feladatról van szó, általában a BlockingQueue a legjobb választás.

Ha összetett, saját feltételeket kell kezelni, a Condition hasznosabb lehet.
13. A Condition további metódusai
Metódus	Jelentés
await()	Megszakítható várakozás
awaitUninterruptibly()	Nem szakítható meg a szokásos interruption mechanizmussal
await(time, unit)	Időkorlátos várakozás
awaitNanos(nanos)	Nanomásodperces időkorlát, becsült hátralévő idő visszaadása
awaitUntil(deadline)	Megadott időpontig történő várakozás
signal()	Egy várakozó szál értesítése
signalAll()	Minden várakozó szál értesítése
Időkorlátos várakozás helyesen
Ha összesen legfeljebb három másodpercig szeretnénk egy feltételre várni:
public boolean awaitCompletion()
        throws InterruptedException {

    long remaining =
        TimeUnit.SECONDS.toNanos(3);

    lock.lockInterruptibly();

    try {
        while (!finished) {

            if (remaining <= 0) {
                return false;
            }

            remaining =
                finishedCondition.awaitNanos(remaining);
        }

        return true;

    } finally {
        lock.unlock();
    }
}


Az awaitNanos() segítségével nem indítjuk újra a teljes három másodperces várakozási időt minden felébredéskor.

Ez a példa a Conditionre történő várakozást korlátozza. A kezdeti zárszerzés és a zár visszaszerzése további időt vehet igénybe.
14. Synchronized és ReentrantLock összehasonlítása
Tulajdonság	synchronized	ReentrantLock
Kölcsönös kizárás	Igen	Igen
Memórialáthatóság	Igen	Igen
Reentrancy	Igen	Igen
Automatikus zárfeloldás	Igen	Nem
finally szükséges a zárfeloldáshoz	Nem	Igen
Nem blokkoló zárszerzés	Nem	tryLock()
Időkorlátos zárszerzés	Nem	Igen
Megszakítható zárszerzés	Nem	Igen
Fairness konfigurálható	Nem	Igen
Több Condition egyetlen zárhoz	Nem	Igen
Deadlock kialakulhat	Igen	Igen
Fontos ZH-csapda
private final ReentrantLock lock =
    new ReentrantLock();


Az alábbi két kódrészlet nem ugyanazt a zárolási mechanizmust használja.
synchronized (lock) {
    count++;
}


lock.lock();

try {
    count++;
} finally {
    lock.unlock();
}


Az első a ReentrantLock objektum belső Java-monitorát szerzi meg, a második a ReentrantLock által kezelt explicit zárat.
A két szál egyszerre is beléphet a kritikus szakaszába!

Ezért ugyanannak a megosztott változónak a védelméhez következetesen ugyanazt a zárolási mechanizmust kell használnod.
15. Kapcsolat a PetShop beadandóval
A) Állat kiválasztása
Az eredeti megoldás:
public synchronized boolean select() {
    if (!isSelected) {
        isSelected = true;
        return true;
    }

    return false;
}


ReentrantLock segítségével:
private final Lock selectionLock =
    new ReentrantLock();

private boolean isSelected = false;

public boolean select() {
    selectionLock.lock();

    try {
        if (!isSelected) {
            isSelected = true;
            return true;
        }

        return false;

    } finally {
        selectionLock.unlock();
    }
}

public boolean isSelected() {
    selectionLock.lock();

    try {
        return isSelected;
    } finally {
        selectionLock.unlock();
    }
}


A két metódus ugyanazt a zárat használja. Az eredeti beadandóhoz azonban továbbra is a feladatban előírt synchronized megoldást kell alkalmazni.
B) Szülő és gyerekek kommunikációja
A familyFinished jelzőt és a hozzá tartozó várakozást Conditionnel is megvalósíthatnánk.
private final Lock familyLock =
    new ReentrantLock();

private final Condition familyFinishedCondition =
    familyLock.newCondition();

private boolean familyFinished = false;

public void awaitFamilyFinished()
        throws InterruptedException {

    familyLock.lockInterruptibly();

    try {
        while (!familyFinished) {
            familyFinishedCondition.await();
        }
    } finally {
        familyLock.unlock();
    }
}

public void finishShopping() {
    familyLock.lock();

    try {
        familyFinished = true;

        familyFinishedCondition.signalAll();

    } finally {
        familyLock.unlock();
    }
}


A gyerekeknek nem kell tudniuk, hogy a szülő BlockingQueue, wait() vagy Condition segítségével implementálta a várakozást.

Továbbra is egyszerűen meghívhatják:
parent.awaitFamilyFinished();


Ez jól szemlélteti az enkapszuláció előnyét: a belső megvalósítás változhat anélkül, hogy a metódust használó osztályokat módosítanunk kellene.
16. Melyik szinkronizációs eszközt válaszd a ZH-n?
Feladatleírásban szereplő követelmény	Eszköz
Több szál növel egy számlálót	AtomicInteger
Egy erőforrás csak egyszer foglalható le	AtomicBoolean.compareAndSet()
Több összetartozó mezőt kell védeni	synchronized
Csak akkor dolgozzon, ha elérhető a zár	tryLock()
Legfeljebb két másodpercig várjon a zárra	tryLock(2, TimeUnit.SECONDS)
Zárra várás közben is megszakítható legyen	lockInterruptibly()
Egy közös feltételre várjon	wait() + notifyAll()
Különböző feltételekre váró csoportok legyenek	Lock + Condition
Feladatokat adjanak át egymásnak a szálak	BlockingQueue
Prioritás szerint dolgozzák fel a feladatokat	PriorityBlockingQueue
Várja meg egy feladat eredményét	Future.get()
Nem érdemes szükségtelenül ReentrantLock-ot használni olyan esetben, amelyet egy egyszerű atomic művelet vagy synchronized metódus is megfelelően megold.
17. Leggyakoribb ZH-hibák
Hibás megoldás	Probléma
Elfelejtett unlock()	Tartósan foglalt zár
unlock() nincs finally blokkban	Kivételnél elmaradhat a feloldás
tryLock() eredményének figyelmen kívül hagyása	Zár nélküli kritikus szakasz
while (!lock.tryLock()) {}	Tevékeny várakozás
await() a hozzá tartozó zár megszerzése nélkül	IllegalMonitorStateException
signal() zár birtoklása nélkül	IllegalMonitorStateException
if használata await() körül	Hibás feltételkezelés
Rossz Condition értesítése	A szükséges szálak várakozva maradhatnak
Állapotmódosítás zár nélkül	Race condition
synchronized(lock) és lock.lock() keverése	Két különböző zár
Különböző sorrendben megszerzett zárak	Deadlock
Feleslegesen hosszú kritikus szakasz	Rossz párhuzamosítás
18. JavaDocs gyorskeresés
Dokumentáció	Keresendő metódusok
Lock	lock, unlock, tryLock, lockInterruptibly, newCondition
ReentrantLock	Constructors, isLocked, getHoldCount, fairness
Condition	await, signal, signalAll, awaitNanos
java.util.concurrent.locks	Csomagáttekintés
TimeUnit	Időegységek és átváltás
A Condition dokumentációjában különösen hasznos a korlátozott kapacitású buffer példája, amely két külön Condition objektumot használ.
11. lecke – Tudásellenőrzés
Elméleti mini ZH
0/5
1. Miért kell az unlock() metódust finally blokkban meghívni?
Mert máshol nem fordul le.
Mert kivétel esetén is el kell engedni a zárat.
Mert a finally automatikusan megszerzi a zárat.
Mert az unlock() checked exceptiont dob.



2. Mit ad vissza a paraméter nélküli tryLock(), ha egy másik szál birtokolja a zárat?
null
true
false
InterruptedException-t dob



3. Melyik metódussal lehet megszakítható módon, időkorlát nélkül várni egy zár megszerzésére?
lock()
tryLock()
unlock()
lockInterruptibly()



4. Mi történik, amikor egy szál meghívja a Condition.await() metódust, miközben birtokolja a hozzá tartozó ReentrantLockot?
Várakozik, de végig birtokolja a zárat.
Elengedi a zárat, várakozik, majd visszatérés előtt újra megszerzi.
Azonnal befejeződik a szál.
Minden másik szálat értesít.



5. Egy korlátozott tárolóban melyik Conditiont kell jeleznie a consumernek egy elem eltávolítása után?
notEmpty
notFull
Mindig mindkettőt
Egyiket sem



Válaszok ellenőrzéseÚjrakezdés
Gyakorlati feladat – Parkolóház
Egy parkolóházban öt parkolóhely van. Több autó külön szálon működik. Ha a parkoló megtelt, az újonnan érkező autóknak blokkolva kell várakozniuk.

A parkolóház vezetője meg szeretné várni, amíg az összes autó elhagyja a parkolót, hogy bezárhassa azt.
Parkolóház – 5 férőhely1.

2.

3.

4.

5.


Autók
Szabad parkolóhelyre várnak.notFull


Vezető
Üres parkolóházra vár.empty




Adott a következő osztály:
import java.util.concurrent.locks.*;

class ParkingGarage {

    private final int capacity = 5;

    private int occupiedSpaces = 0;

    private boolean closing = false;

    private final Lock lock =
        new ReentrantLock();

    private final Condition notFull =
        lock.newCondition();

    private final Condition empty =
        lock.newCondition();

    public boolean enter()
            throws InterruptedException {
        // TODO
    }

    public void leave() {
        // TODO
    }

    public void closeAndAwaitEmpty()
            throws InterruptedException {
        // TODO
    }

    public int getOccupiedSpaces() {
        // TODO
    }
}


Feladatod:
1. Implementáld mind a négy metódust ReentrantLock segítségével.
2. Ha a parkoló megtelt, az autók várakozzanak a notFull Conditionön.
3. Távozáskor értesíts egy várakozó autót.
4. A bezárás megkezdése után ne léphessen be új autó. A már belépésre várakozó autók is kapjanak értesítést, és térjenek vissza false értékkel.
5. A vezető várakozzon az empty Conditionön, amíg az utolsó autó is el nem hagyta a parkolót.
6. Mindenhol megfelelően kezeld a zárolást, a finally blokkokat és a várakozási feltételeket.
7. Ne használj tevékeny várakozást, synchronized-ot vagy atomic típusokat.
Feltételezzük, hogy minden sikeresen belépő autó pontosan egyszer hívja meg a leave() metódust.

Bónusz: implementálj egy tryEnter() metódust, amely akkor is azonnal false értékkel tér vissza, ha maga a zár nem szerezhető meg.

A leckében szereplő kódrészletek oktatási példák, külön nem fordítottam le és nem futtattam őket.
A hátralévő leckék
1–11. lecke teljesítve

12. Szálbiztos kollekciók

13. Programarchitektúra és szabályos leállítás

14. ZH-megoldási stratégia és JavaDocs


A következő leckében a ConcurrentHashMap, ConcurrentLinkedQueue, Collections.synchronizedList(), Collections.synchronizedMap() és CopyOnWriteArrayList használatát tanuljuk meg. Különösen fontos lesz a putIfAbsent(), computeIfAbsent(), compute(), merge() és a konkurens iterálás.

# **12. lecke – Szálbiztos kollekciók**

3\. fázis – Részletes tanulás12/14. lecke

Ebben a leckében azt tanuljuk meg, hogyan kezelhet több szál közösen listákat, mapeket, halmazokat és sorokat.

A legfontosabb, hogy **egy szálbiztos kollekció használata még nem teszi automatikusan szálbiztossá az összes rajta végzett összetett műveletet.**

## **1. Hagyományos és szálbiztos kollekciók**

A hagyományos Java-kollekciók többsége nem szálbiztos.

```
List<String> names = new ArrayList<>();
Map<String, Integer> scores = new HashMap<>();
Queue<String> tasks = new LinkedList<>();
Set<String> users = new HashSet<>();
```

Ha több szál párhuzamosan módosítja ezeket, megfelelő védelem nélkül elveszhetnek módosítások, hibás állapot vagy kivétel keletkezhet.

### **A legfontosabb szálbiztos alternatívák**

| Hagyományos kollekció   | Szálbiztos alternatíva           |
| ----------------------- | -------------------------------- |
| `ArrayList`             | `Collections.synchronizedList()` |
| `ArrayList`             | `CopyOnWriteArrayList`           |
| `HashMap`               | `ConcurrentHashMap`              |
| `HashMap`               | `Collections.synchronizedMap()`  |
| `HashSet`               | `ConcurrentHashMap.newKeySet()`  |
| `HashSet`               | `Collections.synchronizedSet()`  |
| `LinkedList` mint Queue | `ConcurrentLinkedQueue`          |
| `Queue`                 | `LinkedBlockingQueue`            |
| `PriorityQueue`         | `PriorityBlockingQueue`          |

Két alapvetően különböző megközelítés létezik.

**Synchronized collections**

Egy meglévő kollekció szinkronizált burkolása.

**Concurrent collections**

Kifejezetten konkurens hozzáférésre tervezett implementáció.

A concurrent kollekciók általában jobban támogatják a párhuzamos hozzáférést. Az ábra az elvi különbséget mutatja, nem a konkrét belső implementációt.

## **2. Collections.synchronizedList()**

Egy hagyományos listából egyszerűen készíthetünk szálbiztos burkolót.

```
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

private final List<String> names =
    Collections.synchronizedList(new ArrayList<>());
```

Ezután több szál is meghívhatja az önálló listaműveleteket:

```
names.add("Anna");
names.add("Péter");

names.remove("Anna");

int size = names.size();
```

Nem szükséges minden egyes `add()` hívást külön synchronized blokkba helyezni.

### **Fontos: az eredeti listát ne használd közvetlenül!**

```
List<String> original = new ArrayList<>();

List<String> safe =
    Collections.synchronizedList(original);

safe.add("Anna");      // Szinkronizált hozzáférés
original.add("Péter"); // Megkerüli a védelmet!
```

A burkoló nem másolja le az eredeti listát. Minden hozzáférésnek a szinkronizált burkolón keresztül kell történnie, vagy ugyanazt a zárat kell követnie.

## **3. Összetett műveletek problémája**

Tegyük fel, hogy egy nevet csak akkor szeretnénk hozzáadni a listához, ha még nem szerepel benne.

```
List<String> names =
    Collections.synchronizedList(new ArrayList<>());
```

**Hibás megoldás:**

```
if (!names.contains("Anna")) {
    names.add("Anna");
}
```

A `contains()` és az `add()` külön-külön szálbiztos, de együtt nem alkotnak atomi műveletet.

**Check-then-act szimuláció**

Külön műveletekKözös synchronized

A lista tartalma

Üres lista

1/5. lépésKezdetben üres a lista.

ElőzőKövetkező

### **Helyes megoldás**

```
synchronized (names) {
    if (!names.contains("Anna")) {
        names.add("Anna");
    }
}
```

Most az ellenőrzés és a hozzáadás együtt történik.

Figyeld meg, hogy a `names` objektumot zároljuk, nem a `this`-t.

Ha valójában egyedi elemeket szeretnénk tárolni, még egyszerűbb megoldás egy megfelelő szálbiztos `Set` használata.

## **4. Iterálás synchronizedList esetén**

A következő kód konkurens módosítás esetén nem megfelelő:

```
for (String name : names) {
    System.out.println(name);
}
```

Az iteráció több műveletből áll, amelyek között más szál módosíthatja a listát.

### **Helyes megoldás**

```
synchronized (names) {
    for (String name : names) {
        System.out.println(name);
    }
}
```

Ugyanez érvényes az explicit `Iterator` használatára is.

### **Jobb megoldás hosszabb feldolgozás esetén**

Ha az elemek feldolgozása hosszú időt vesz igénybe, készíthetünk egy másolatot.

```
List<String> snapshot;

synchronized (names) {
    snapshot = new ArrayList<>(names);
}

for (String name : snapshot) {
    System.out.println(name);
}
```

Így csak a másolat elkészítésének idejére foglaljuk a zárat.

A másolat természetesen nem követi az eredeti lista későbbi változásait, és a benne tárolt objektumokról sem készít automatikusan mély másolatot.

## **5. Collections.synchronizedMap()**

A listákhoz hasonlóan a mapekhez is készíthetünk szinkronizált burkolót.

```
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

private final Map<String, Integer> scores =
    Collections.synchronizedMap(new HashMap<>());
```

Az egyedi műveletek szálbiztosak:

```
scores.put("Anna", 10);

Integer score = scores.get("Anna");

scores.remove("Anna");
```

Az összetett műveletekre azonban továbbra is figyelni kell.

### **Hibás számlálás**

```
int oldScore = scores.getOrDefault("Anna", 0);

scores.put("Anna", oldScore + 1);
```

Két szál ugyanazt a régi értéket olvashatja ki, ezért elveszhet egy növelés.

### **Helyes megoldás**

```
synchronized (scores) {
    int oldScore = scores.getOrDefault("Anna", 0);

    scores.put("Anna", oldScore + 1);
}
```

### **Iterálás**

```
synchronized (scores) {
    for (Map.Entry<String, Integer> entry
            : scores.entrySet()) {

        System.out.println(
            entry.getKey() + ": " + entry.getValue()
        );
    }
}
```

Fontos, hogy a `scores` mapet zároljuk, nem a `scores.entrySet()` által visszaadott objektumot.

A mapek konkurens használatára azonban gyakran jobb választás a `ConcurrentHashMap`.

# **ConcurrentHashMap**

## **6. ConcurrentHashMap alapjai**

```
import java.util.concurrent.ConcurrentHashMap;

private final Map<String, Integer> scores =
    new ConcurrentHashMap<>();
```

A `ConcurrentHashMap` eleve konkurens hozzáférésre készült. A lekérdezések általában nem blokkolnak, és sok módosítás is párhuzamosan történhet.

```
scores.put("Anna", 10);
scores.put("Péter", 20);

scores.get("Anna");

scores.remove("Péter");
```

### **SynchronizedMap vs. ConcurrentHashMap**

| Tulajdonság                     | SynchronizedMap              | ConcurrentHashMap         |
| ------------------------------- | ---------------------------- | ------------------------- |
| Szálbiztos műveletek            | Igen                         | Igen                      |
| Egy közös külső monitorra épül  | Igen                         | Nem                       |
| Párhuzamos olvasás              | A közös zár korlátozza       | Jól támogatott            |
| Párhuzamos módosítás            | A közös zár korlátozza       | Jól támogatott            |
| Iteráláshoz külső zár szükséges | Igen                         | Nem                       |
| `null` kulcs és érték           | Az eredeti maptől függ       | Nem engedélyezett         |
| Összetett atomi műveletek       | Vannak, illetve külső zárral | Kifejezetten támogatottak |

### **Miért nem engedélyezett a null?**

```
scores.put("Anna", null); // NullPointerException
scores.put(null, 10);     // NullPointerException
```

Így egy `get()` által visszaadott `null` egyértelműen azt jelenti, hogy az adott kulcshoz a lekérdezés pillanatában nincs hozzárendelt érték.

## **7. A ConcurrentHashMap legfontosabb metódusai**

Ezekkel számos összetett műveletet saját synchronized blokk nélkül megvalósíthatunk.

| Metódus                           | Jelentés                          |
| --------------------------------- | --------------------------------- |
| `put(key, value)`                 | Beszúr vagy felülír               |
| `putIfAbsent(key, value)`         | Csak hiányzó kulcshoz szúr be     |
| `get(key)`                        | Lekérdez                          |
| `getOrDefault(key, default)`      | Lekérdez alapértelmezett értékkel |
| `computeIfAbsent(key, function)`  | Hiányzó kulcshoz értéket számít   |
| `computeIfPresent(key, function)` | Létező kulcs értékét módosítja    |
| `compute(key, function)`          | Atomi értékszámítás               |
| `merge(key, value, function)`     | Beszúr vagy összekombinál         |
| `replace(key, old, new)`          | Feltételes értékcsere             |
| `remove(key, value)`              | Feltételes eltávolítás            |

A `ConcurrentHashMap` ezeket a feltételes és számítási műveleteket az érintett kulcshoz tartozó bejegyzésen atomikusan kezeli.

## **8. putIfAbsent() – Csak akkor szúrj be, ha még nincs**

Tegyük fel, hogy több szál próbálja ugyanazt a felhasználónevet regisztrálni.

### **Hibás megoldás**

```
if (!users.containsKey(username)) {
    users.put(username, user);
    return true;
}

return false;
```

Ez egy klasszikus check-then-act race condition.

### **Helyes megoldás**

```
public boolean register(String username, User user) {
    return users.putIfAbsent(username, user) == null;
}
```

A `putIfAbsent()` a korábbi értéket adja vissza, vagy `null`-t, ha nem volt korábbi hozzárendelés.

```
ConcurrentHashMap<String, Integer> map =
    new ConcurrentHashMap<>();

Integer a = map.putIfAbsent("Anna", 10);
Integer b = map.putIfAbsent("Anna", 20);
```

| Művelet                 | Visszatérési érték | Anna aktuális értéke |
| ----------------------- | ------------------ | -------------------- |
| Első `putIfAbsent()`    | `null`             | 10                   |
| Második `putIfAbsent()` | 10                 | 10                   |

Ez hasonló az `AtomicBoolean.compareAndSet(false, true)` használatához: a feltétel ellenőrzése és a módosítás egyetlen atomi műveletként történik.

## **9. computeIfAbsent()**

Akkor hasznos, ha egy kulcshoz csak akkor szeretnénk új objektumot létrehozni, ha még nem tartozik hozzá érték.

Például minden felhasználóhoz saját számlálót szeretnénk tárolni.

```
private final ConcurrentHashMap<String, AtomicInteger>
    counters = new ConcurrentHashMap<>();
```

### **Helyes implementáció**

```
public void increment(String username) {

    AtomicInteger counter = counters.computeIfAbsent(
        username,
        key -> new AtomicInteger(0)
    );

    counter.incrementAndGet();
}
```

A `computeIfAbsent()`:

- Ha létezik az érték, visszaadja azt.
- Ha nem létezik, meghívja a megadott függvényt.
- A kiszámított nem null értéket eltárolja és visszaadja.

A számláló példájában feltételezzük, hogy a mapből közben nem töröljük vagy cseréljük le a számlálókat.

### **Gyakorlati alkalmazás: felhasználónként saját queue**

```
private final ConcurrentHashMap<
    String, BlockingQueue<String>
> messages = new ConcurrentHashMap<>();
```

```
public void sendMessage(String username, String message)
        throws InterruptedException {

    BlockingQueue<String> queue =
        messages.computeIfAbsent(
            username,
            key -> new LinkedBlockingQueue<>()
        );

    queue.put(message);
}
```

Ezzel minden felhasználónak saját üzenetsora lehet.

### **Nagyon fontos csapda**

```
ConcurrentHashMap<String, List<String>> map =
    new ConcurrentHashMap<>();

map.computeIfAbsent(
    "Anna",
    key -> new ArrayList<>()
).add("Hello");
```

Ez nem garantáltan szálbiztos.

A map atomi módon létrehozza vagy visszaadja a listát, de a lista továbbra is egy hagyományos `ArrayList`.

Helyette például:

```
map.computeIfAbsent(
    "Anna",
    key -> Collections.synchronizedList(
        new ArrayList<>()
    )
).add("Hello");
```

**A szálbiztos mapben tárolt objektumok nem válnak automatikusan szálbiztossá.**

## **10. compute() és computeIfPresent()**

### **compute()**

Az adott kulcshoz tartozó értéket atomikusan kiszámítja.

```
scores.compute("Anna", (key, oldValue) -> {
    if (oldValue == null) {
        return 1;
    }

    return oldValue + 1;
});
```

Rövidebben:

```
scores.compute("Anna",
    (key, value) -> value == null ? 1 : value + 1
);
```

A függvény két paramétert kap:

| Paraméter | Jelentés                                        |
| --------- | ----------------------------------------------- |
| `key`     | Az érintett kulcs                               |
| `value`   | A kulcshoz tartozó jelenlegi érték, vagy `null` |

### **computeIfPresent()**

Csak akkor módosítja az értéket, ha létezik az adott hozzárendelés.

```
scores.computeIfPresent(
    "Anna",
    (key, value) -> value + 5
);
```

Ha Anna még nem szerepel a mapben, nem történik beszúrás.

### **Mi történik, ha a függvény null-t ad vissza?**

```
scores.compute("Anna", (key, value) -> null);
```

A bejegyzés törlődik, ha létezett.

Ez például olyan feladatnál hasznos, ahol egy számláló nullára csökkenésekor a hozzá tartozó kulcsot el szeretnénk távolítani.

A `compute()` és a kapcsolódó metódusok függvényeit tartsd röviden. Ne helyezz beléjük hosszú `sleep()` hívást, blokkoló queue-műveletet vagy más mapbejegyzések módosítását.

## **11. merge() – Számlálás egyszerűen**

A `merge()` az egyik leghasznosabb metódus konkurens összesítéseknél.

```
scores.merge("Anna", 1, Integer::sum);
```

Ha Anna még nem szerepel a mapben, az értéke 1 lesz.

Ha már szerepel, a jelenlegi értékhez hozzáadunk 1-et.

### **Példa – Szavak gyakorisága**

```
private final ConcurrentHashMap<String, Integer>
    frequencies = new ConcurrentHashMap<>();
```

```
public void countWord(String word) {
    frequencies.merge(word, 1, Integer::sum);
}
```

Több szál párhuzamosan dolgozhat fel szövegeket anélkül, hogy az adott szóhoz tartozó számlálónál elveszett növelések történnének.

A következő két megoldás ebben a példában azonos célt szolgál:

```
frequencies.merge(word, 1, Integer::sum);
```

```
frequencies.compute(
    word,
    (key, value) -> value == null ? 1 : value + 1
);
```

A `merge()` rövidebb és könnyebben olvasható.

## **12. Interaktív ConcurrentHashMap gyakorló**

**ConcurrentHashMap**

| **Kulcs** | **Érték** |
| --------- | --------- |
| Anna      | 10        |
| Bence     | 20        |



Kulcs

Érték

get()

put()

putIfAbsent()

computeIfAbsent()

computeIfPresent()

compute()

merge()

remove()

Visszatérési érték

**Válassz egy metódust.**

&#x20;VisszaállításA compute és merge műveleteknél összeadást, a computeIfAbsent esetében a megadott érték létrehozását modellezzük. Ez oktatási szimuláció, nem Java-futtatókörnyezet.

### **Mikor melyiket válaszd?**

| Feladat                                | Metódus              |
| -------------------------------------- | -------------------- |
| Egyedi felhasználónév regisztrálása    | `putIfAbsent()`      |
| Hiányzó felhasználói queue létrehozása | `computeIfAbsent()`  |
| Meglévő pontszám növelése              | `computeIfPresent()` |
| Összetett feltételes értékmódosítás    | `compute()`          |
| Előfordulások számlálása               | `merge()`            |
| Feltételes értékcsere                  | `replace()`          |

## **13. replace() és feltételes remove()**

Ezek a metódusok az atomic típusok `compareAndSet()` műveletéhez hasonlítanak.

```
scores.put("Anna", 10);

boolean success = scores.replace(
    "Anna",
    10,
    20
);
```

Csak akkor cseréli le az értéket 20-ra, ha a jelenlegi érték 10.

Hasonlóan:

```
boolean removed = scores.remove("Anna", 20);
```

Csak akkor távolítja el a bejegyzést, ha az aktuális érték 20.

Mindkét művelet atomi.

## **14. Iterálás ConcurrentHashMap esetén**

```
for (Map.Entry<String, Integer> entry
        : scores.entrySet()) {

    System.out.println(entry.getKey());
}
```

Ehhez nem szükséges külső synchronized blokk.

A `ConcurrentHashMap` iterátora *weakly consistent*, vagyis gyengén konzisztens.

Ez azt jelenti, hogy konkurens módosítás esetén:

- nem dob `ConcurrentModificationException`-t pusztán a konkurens módosítás miatt;
- láthat bizonyos, az iteráció kezdete után történt változásokat;
- nem garantált, hogy az összes közben történt változást látja;
- nem garantált, hogy egyetlen konkrét időpillanat teljes állapotát reprezentálja.

Ha pontos, több kulcsot érintő tranzakcióra vagy konzisztens pillanatfelvételre van szükséged, további koordináció szükséges.

**A&#x20;**`synchronized(map)`**&#x20;önmagában nem állítja meg a ConcurrentHashMap normál műveleteit.** Ehhez minden érintett hozzáférésnek követnie kellene ugyanazt a külső zárolási szabályt.

# **További szálbiztos kollekciók**

## **15. ConcurrentLinkedQueue**

Ezt már a PetShop beadandóban is használtuk.

```
import java.util.concurrent.ConcurrentLinkedQueue;

private final Queue<Pet> pets =
    new ConcurrentLinkedQueue<>();
```

A `ConcurrentLinkedQueue` szálbiztos, FIFO sorrendű, nem blokkoló sor.

```
pets.add(pet);

Pet firstPet = pets.peek();

Pet removedPet = pets.poll();
```

| Metódus     | Működés                                    |
| ----------- | ------------------------------------------ |
| `add(e)`    | Elem hozzáadása                            |
| `offer(e)`  | Elem hozzáadása                            |
| `poll()`    | Első elem kivétele, üres sornál `null`     |
| `peek()`    | Első elem megtekintése, üres sornál `null` |
| `remove(e)` | Adott elem eltávolítása                    |
| `isEmpty()` | Üresség ellenőrzése                        |
| `size()`    | Elemszám meghatározása                     |

### **Fontos különbség a BlockingQueue-hoz képest**

```
Pet pet = pets.poll();
```

Ha nincs elem, nem várakozik, hanem azonnal `null`-t ad vissza.

A `ConcurrentLinkedQueue` nem biztosít `take()` és `put()` metódust.

### **A size() problémája**

A `ConcurrentLinkedQueue.size()` az elemek bejárását igényli, ezért nem konstans idejű művelet. Konkurens módosítások esetén az eredmény pontatlan is lehet.

Ne használd gyakran, különösen ne tevékeny várakozásra vagy összetett művelet biztonságos előfeltételeként.

## **16. CopyOnWriteArrayList**

```
import java.util.concurrent.CopyOnWriteArrayList;

List<String> listeners =
    new CopyOnWriteArrayList<>();
```

Ez egy olyan szálbiztos lista, amelynek minden tényleges módosításakor új belső tömb készül.

### **Mikor előnyös?**

Akkor, amikor nagyon sok olvasás és viszonylag kevés módosítás történik.

Például:

- eseményfigyelők listája;
- ritkán változó konfigurációk;
- feliratkozók listája;
- gyakran bejárt, ritkán módosított objektumgyűjtemény.

### **Mikor hátrányos?**

Ha több szál folyamatosan új elemeket helyez el vagy töröl a listából, minden módosítás tömbmásolást eredményezhet, ami jelentős többletköltség.

### **Iterálás**

```
CopyOnWriteArrayList<String> list =
    new CopyOnWriteArrayList<>();

list.add("A");
list.add("B");

Iterator<String> iterator = list.iterator();

list.add("C");

while (iterator.hasNext()) {
    System.out.println(iterator.next());
}
```

A kiírás:

```
A
B
```

A `C` nem jelenik meg, mert az iterator a létrehozásakor érvényes állapotot járja be.

### **addIfAbsent()**

A `CopyOnWriteArrayList` rendelkezik egy hasznos atomi metódussal:

```
list.addIfAbsent("Anna");
```

Csak akkor adja hozzá az elemet, ha még nem szerepel a listában.

A visszatérési érték jelzi, hogy történt-e beszúrás.

## **17. Szálbiztos Set**

Tegyük fel, hogy minden autó rendszámát pontosan egyszer szeretnénk regisztrálni.

Nem szükséges ehhez `ConcurrentHashMap<String, Boolean>` objektumot közvetlenül használnunk.

```
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

private final Set<String> licensePlates =
    ConcurrentHashMap.newKeySet();
```

```
public boolean registerCar(String plate) {
    return licensePlates.add(plate);
}
```

A `Set.add()` visszatérési értéke:

| Eredmény | Jelentés                              |
| -------- | ------------------------------------- |
| `true`   | Az elem új volt, sikeresen hozzáadtuk |
| `false`  | Az elem már szerepelt a halmazban     |

Ezért felesleges lenne a következő:

```
if (!licensePlates.contains(plate)) {
    licensePlates.add(plate);
}
```

Egyetlen atomi `add()` elegendő.

### **Alternatív megoldás**

```
Set<String> plates =
    Collections.synchronizedSet(new HashSet<>());
```

Ez szintén megfelelő lehet, de az iterálásnál a szinkronizált kollekciókra vonatkozó szabályokat kell követni.

## **18. Az iterátorok összehasonlítása**

| Kollekció                        | Iterátor viselkedése           |
| -------------------------------- | ------------------------------ |
| `ArrayList`                      | Fail-fast                      |
| `HashMap`                        | Fail-fast                      |
| `Collections.synchronizedList()` | Külső szinkronizáció szükséges |
| `Collections.synchronizedMap()`  | Külső szinkronizáció szükséges |
| `ConcurrentHashMap`              | Weakly consistent              |
| `ConcurrentLinkedQueue`          | Weakly consistent              |
| `CopyOnWriteArrayList`           | Snapshot                       |

**Mi történik, ha iterálás közben érkezik egy új elem?**

**Fail-fast**

A

B

C

Kivétel lehetséges

ConcurrentModificationException keletkezhet.

**Weakly consistent**

A

B

C

D?

Változó nézet

Az új elem megjelenhet, de nem garantált.

**Snapshot**

A

B

C

Az eredeti nézet marad

A létrehozáskor meglévő elemeket járja be.

A fail-fast viselkedés nem garantált hibafelismerési mechanizmus. Nem szabad arra építeni a program helyességét, hogy a hibás konkurens hozzáférés mindig kivételt fog dobni.

## **19. Kapcsolat a PetShop beadandóval**

Az eredeti PetShop osztályban két különböző szálbiztos kollekciót használtunk.

```
private ConcurrentLinkedQueue<Pet> pets;

private BlockingQueue<CheckoutRequest> checkoutQueue;
```

### **Miért ConcurrentLinkedQueue az állatokhoz?**

Az állatok egy közösen hozzáférhető gyűjteményben találhatók.

```
public void addPet(Pet pet) {
    pets.add(pet);
}
```

Az állatok kiválasztásánál lokális listát készítettünk:

```
public Pet getRandomPet() {
    List<Pet> allPets = new ArrayList<>(pets);

    if (allPets.isEmpty()) {
        return null;
    }

    int index = ThreadLocalRandom.current()
        .nextInt(allPets.size());

    return allPets.get(index);
}
```

A lokális `ArrayList` nem igényel szinkronizációt, mert minden hívás saját listát készít.

Az állatok viszont továbbra is megosztott objektumok.

```
Pet pet = petShop.getRandomPet();

if (pet != null && pet.select()) {
    // Sikeres kiválasztás
}
```

A `select()` szálbiztonsága továbbra is szükséges, mert két gyerek ugyanazt az állatot választhatja ki a saját lokális listájából.

### **Lehetséges alternatívák**

| Kollekció                        | Alkalmazhatóság                                                                        |
| -------------------------------- | -------------------------------------------------------------------------------------- |
| `ConcurrentLinkedQueue<Pet>`     | Az eredeti megoldás                                                                    |
| `CopyOnWriteArrayList<Pet>`      | Jó lehet, ha sok a kiválasztás és kevés a módosítás                                    |
| `Collections.synchronizedList()` | Megfelelő zárolással használható                                                       |
| Nem módosítható lista            | Jó lehet, ha minden állatot indulás előtt hozzáadunk                                   |
| `BlockingQueue<Pet>`             | Akkor megfelelő, ha az állatokat kivétellel osztjuk ki, és várni kell elérhető állatra |

Mivel az eredeti szimulációban az állatok gyűjteménye az indítás után nem változott, egy megfelelően publikált, nem módosítható lista is elegendő lehetett volna. Az állatok belső módosítható állapotát ettől még védeni kellene.

### **Miért BlockingQueue a fizetési kérelmekhez?**

Mert a pénztárosnak blokkolva kell várnia, ha nincs feldolgozható kérelem.

```
CheckoutRequest request = checkoutQueue.take();
```

Itt nem elegendő pusztán a szálbiztos tárolás. A várakozási viselkedés is követelmény.

## **20. Melyik kollekciót válaszd a ZH-n?**

Részletesebb döntési táblázat:

| Követelmény                                  | Ajánlott kollekció               |
| -------------------------------------------- | -------------------------------- |
| Szálbiztos map                               | `ConcurrentHashMap`              |
| Kulcsonkénti számlálás                       | `ConcurrentHashMap` + `merge()`  |
| Egyedi regisztráció                          | `ConcurrentHashMap.newKeySet()`  |
| Sok olvasás, kevés listaírás                 | `CopyOnWriteArrayList`           |
| Általános szálbiztos lista                   | `Collections.synchronizedList()` |
| Nem blokkoló FIFO sor                        | `ConcurrentLinkedQueue`          |
| Várakozás beérkező kérelmekre                | `LinkedBlockingQueue`            |
| Korlátozott kapacitású tároló                | `ArrayBlockingQueue`             |
| Prioritásos feldolgozás                      | `PriorityBlockingQueue`          |
| Kizárólag egyetlen szál által használt lista | `ArrayList`                      |

## **21. Leggyakoribb ZH-hibák**

| Hibás megoldás                                       | Probléma                       |
| ---------------------------------------------------- | ------------------------------ |
| Megosztott `ArrayList` védelem nélkül                | Race condition                 |
| Megosztott `HashMap` védelem nélkül                  | Nem szálbiztos                 |
| `containsKey()` + `put()`                            | Check-then-act probléma        |
| `get()` + `put()` számlálásnál                       | Lost update                    |
| SynchronizedList iterálása külső zár nélkül          | Nem megfelelően védett bejárás |
| `synchronized(this)` a lista saját monitorja helyett | Eltérő zárak lehetnek          |
| Szálbiztos mapben hagyományos lista tárolása         | A lista nem lesz szálbiztos    |
| `while (queue.isEmpty()) {}`                         | Tevékeny várakozás             |
| Gyakran módosított `CopyOnWriteArrayList`            | Felesleges tömbmásolások       |
| `size()` alapján összetett döntés                    | Az állapot közben megváltozhat |
| Minden lokális kollekció szinkronizálása             | Felesleges védelem             |

## **22. JavaDocs gyorskeresés**

| Dokumentáció                                                                                                                                                 | Keresendő metódusok                                             |
| ------------------------------------------------------------------------------------------------------------------------------------------------------------ | --------------------------------------------------------------- |
| [ConcurrentHashMap](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/ConcurrentHashMap.html?utm_source=chatgpt.com)         | `putIfAbsent`, `compute`, `computeIfAbsent`, `merge`, `replace` |
| [Collections](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/Collections.html?utm_source=chatgpt.com)                                | `synchronizedList`, `synchronizedMap`, `synchronizedSet`        |
| [ConcurrentLinkedQueue](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/ConcurrentLinkedQueue.html?utm_source=chatgpt.com) | `poll`, `offer`, `peek`, `size`                                 |
| [CopyOnWriteArrayList](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/CopyOnWriteArrayList.html?utm_source=chatgpt.com)   | `addIfAbsent`, `iterator`                                       |
| [Map](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/Map.html?utm_source=chatgpt.com)                                                | `compute`, `merge`, `entrySet`                                  |
| [Set](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/Set.html?utm_source=chatgpt.com)                                                | `add`, `contains`, `remove`                                     |

A `compute()` és `merge()` metódusoknál különösen a függvény paramétereit, a visszatérési értéket és az atomicitási garanciát érdemes ellenőrizned.

# **12. lecke – Tudásellenőrzés**

## **Elméleti mini ZH**

0/5

**1. Garantáltan atomi-e a következő művelet ConcurrentHashMap esetén?**

if (!map.containsKey(key)) {\
&#x20;   map.put(key, value);\
}

Igen, mert a map szálbiztos.

Nem, két külön műveletből áll.

Igen, ha a map final.

Igen, ha csak két szál használja.



**2. Mi lesz Anna értéke?**

map.put("Anna", 10);\
map.merge("Anna", 5, Integer::sum);

5

10

15

null



**3. Melyik kollekció a legalkalmasabb sok olvasás és nagyon kevés módosítás esetén, ha listára van szükségünk?**

HashMap

ArrayBlockingQueue

CopyOnWriteArrayList

PriorityBlockingQueue



**4. Szálbiztossá válik-e automatikusan a ConcurrentHashMapben tárolt ArrayList?**

Igen.

Nem, csak maga a map szálbiztos.

Igen, ha computeIfAbsent() hozta létre.

Igen, ha final a map.



**5. Melyik megoldással ellenőrizhető és regisztrálható atomikusan egy még nem létező felhasználónév?**

containsKey() majd put()

get() majd put()

putIfAbsent()

size() majd put()



Válaszok ellenőrzéseÚjrakezdés

## **Gyakorlati feladat – Webshop**

Egy webshopban több vásárló és raktári dolgozó szála működik egyszerre.

Minden termékhez tartozik egy készletmennyiség. A vásárlók csökkenthetik, a raktári dolgozók növelhetik a készletet.

Közös raktárkészlet – ConcurrentHashMap

Laptop

5 db

Monitor

12 db

Billentyűzet

8 db

Egér

20 db

**Customer**

Készlet csökkentése

**WarehouseWorker**

Készlet növelése

Adott osztály:

```
import java.util.concurrent.ConcurrentHashMap;

class Warehouse {

    private final ConcurrentHashMap<String, Integer>
        stock = new ConcurrentHashMap<>();

    public void addProduct(String product, int amount) {
        // TODO
    }

    public boolean purchase(String product, int amount) {
        // TODO
    }

    public int getStock(String product) {
        // TODO
    }

    public void printStock() {
        // TODO
    }
}
```

**Feladatod:**

1. Implementáld az `addProduct()` metódust `merge()` használatával.
2. Implementáld a `purchase()` metódust úgy, hogy a készlet soha ne válhasson negatívvá.
3. A vásárlás csak megfelelő készlet esetén legyen sikeres.
4. A készletlekérdezés nem létező termék esetén adjon vissza 0-t.
5. A teljes készlet kiírása konkurens módosítások mellett se dobjon `ConcurrentModificationException`-t.
6. Ne használj explicit `synchronized` blokkot. A feltételes vásárlást például a `replace()` metódus atomi változatával is megpróbálhatod implementálni.

Feltételezzük, hogy minden átadott mennyiség pozitív, és a készlet nem lépi túl az `int` értéktartományát.

**Bónusz:** tárolj egy szálbiztos halmazban minden olyan rendelési azonosítót, amelyet már feldolgoztunk. Gondold át, hogy a rendelés regisztrálása és a készlet csökkentése együtt is atomi művelet-e.

A leckében szereplő kódrészletek oktatási példák, külön nem fordítottam le és nem futtattam őket.

**A hátralévő leckék**

1–12. lecke anyaga áttekintve

**13. Programarchitektúra és szabályos leállítás**

14\. ZH-megoldási stratégia és JavaDocs

**A következő lecke** összekapcsolja az eddig tanultakat. Megnézzük, hogyan tervezz meg egy teljes konkurens programot a feladatleírástól kezdve, hogyan oszd fel az osztályok felelősségét, hogyan kezeld a szálak közötti függőségeket, a memórialáthatóságot, a kivételeket és a szabályos leállítást.

# **13. lecke – Programarchitektúra és szabályos leállítás**

3\. fázis – Részletes tanulás13/14. lecke

Most összekapcsoljuk az eddig tanultakat. A gyakorlati ZH-n nem elegendő ismerni az egyes konkurens eszközöket: egy teljes programot kell megtervezned, amelyben a szereplők párhuzamosan dolgoznak, kommunikálnak és megfelelő sorrendben fejezik be a működésüket.

Ebben a leckében elsősorban a **PetShophoz hasonló szimulációs feladatok általános megoldási mintáival** foglalkozunk.

## **1. Egy konkurens program általános felépítése**

A legtöbb ilyen ZH-feladatban öt különböző osztálytípust lehet azonosítani.

**Main – Koordinátor**

Létrehozza az objektumokat, elindítja a feladatokat, megvárja a befejeződésüket és leállítja az executort.

**Shared resource – Közös erőforrás**

Tárolja a megosztott adatokat, számlálókat, kollekciókat és kommunikációs sorokat.

PetShop, Hospital, Warehouse

**Véges életciklusú szereplő**

Végrehajt egy feladatsort, esetleg más szereplőkre vár, majd befejeződik.

Parent, Child, Customer, Patient

**Folyamatosan működő szereplő**

Újra és újra elvégez valamilyen tevékenységet, amíg meg nem szakítják.

Cashier, Doctor, Mechanic, Pet

**Request – Kommunikációs objektum**

Tartalmazza a kérés adatait és esetleg a válasz fogadására szolgáló mechanizmust.

CheckoutRequest, RepairRequest, Order

Nem kell minden osztálynak `Runnable`-t implementálnia. Csak azoknak, amelyek önálló végrehajtandó feladatként működnek.

| PetShop osztály   | Runnable? | Szerep                         |
| ----------------- | --------- | ------------------------------ |
| `Main`            | Nem       | Koordinátor                    |
| `PetShop`         | Nem       | Közös erőforrás                |
| `CheckoutRequest` | Nem       | Kommunikációs objektum         |
| `Pet`             | Igen      | Folyamatos feladat             |
| `Cashier`         | Igen      | Folyamatos feladat             |
| `Customer`        | Igen      | Szereplők absztrakt ősosztálya |
| `Parent`          | Örökli    | Véges feladat                  |
| `Child`           | Örökli    | Véges feladat                  |
| `State`           | Nem       | Enum                           |

## **2. A feladatleírás átalakítása architektúrává**

Tegyük fel, hogy a következő mondatokat olvasod egy ZH-ban.

| Feladatleírás                                         | Implementációs következmény                         |
| ----------------------------------------------------- | --------------------------------------------------- |
| Minden vásárló önálló szálon működik                  | `Customer implements Runnable`                      |
| Az alkalmazottak folyamatosan dolgoznak               | Megszakítható ciklus                                |
| Az üzlet nyilvántartja a vásárlók számát              | `AtomicInteger`                                     |
| A vásárlók kérelmeket küldenek                        | `BlockingQueue<Request>`                            |
| A sürgősebb kérelmek kerülnek előre                   | `PriorityBlockingQueue`                             |
| A vásárló megvárja saját kérésének feldolgozását      | Kérésenkénti válaszcsatorna                         |
| Egy erőforrást csak egy vásárló választhat            | `synchronized` vagy CAS                             |
| A család együtt indul haza                            | Közös feltétel vagy külön token minden családtagnak |
| A dolgozók akkor állnak le, ha minden vásárló végzett | `Future.get()`, majd `shutdownNow()`                |
| Nem lehet tevékeny várakozást használni               | Blokkoló műveletek                                  |

A ZH-n már a feladat olvasása közben érdemes ezeket a kifejezéseket összekapcsolnod a megfelelő Java-eszközökkel.

## **3. Tervezd meg előre a kommunikációt**

A PetShop működését nem célszerű rögtön Java-kód formájában elképzelni. Először azt kell meghatározni, hogy melyik szereplő kinek milyen információt küld, és kire vár.

Egy gyermek kommunikációs útvonala; a szülő a család összes gyermekének választását összegyűjti, és minden szükséges fizetést megvár.

A kommunikációs csatornák tervezésénél mindig határozd meg:

| Kérdés                          | Példa             |
| ------------------------------- | ----------------- |
| Ki küldi az adatot?             | Parent            |
| Ki fogadja az adatot?           | Cashier           |
| Mi az adat típusa?              | `CheckoutRequest` |
| Hol tároljuk a queue-t?         | PetShop           |
| Kell-e blokkolva várakozni?     | Igen              |
| Kell-e válasz a kérésre?        | Igen              |
| Közös vagy kérésenkénti válasz? | Kérésenkénti      |

A legfontosabb, hogy a kommunikáló szálak ugyanazokat az objektumokat használják. Ha mindegyik saját queue-t hoz létre, nem tudnak egymásnak üzeneteket küldeni.

## **4. Objektumok életciklusa és szálak életciklusa**

Egy objektum létezése nem jelenti azt, hogy külön szálon fut.

```
Pet pet = new ChineseHamster("Pufi", 2);
```

Itt létrehoztunk egy objektumot, de még nem fut a `run()` metódusa.

```
pool.submit(pet);
```

Ekkor beadjuk a végrehajtandó feladatot az executornak.

A beadás után a `Pet` objektumhoz más szálak is hozzáférhetnek:

```
pet.select();
pet.getState();
```

Ezek a metódusok azon a szálon futnak, amelyik meghívta őket. Nem kerülnek automatikusan át a `Pet.run()` metódusát végrehajtó worker szálra.

**Ez egy nagyon fontos ZH-csapda:** egy `Runnable` objektum normál metódusainak hívása nem eredményez automatikusan aszinkron végrehajtást.

Ezért kellett a `Pet` osztály megosztott mezőit védeni.

## **5. Véges és folyamatos feladatok elkülönítése**

A ZH-feladat tervezésekor az összes szereplőt sorold be életciklus szerint.

**Véges feladat**

```
public void run() {
    enter();
    performTask();
    leave();
}
```

Magától befejeződik, ha teljesítette a feladatát.

**Megvárás:** `Future.get()`

**Folyamatos feladat**

```
public void run() {
    while (!Thread.currentThread()
                  .isInterrupted()) {
        performTask();
    }
}
```

Külön leállítási mechanizmusra van szüksége.

**Leállítás:** interruption

A folyamatos ciklusnak természetesen érdemi munkát kell végeznie, vagy megfelelő blokkoló műveletet kell használnia.

A kétféle feladatot nem szabad válogatás nélkül ugyanúgy megvárni. Ha egy végtelenül futó worker Future-jére meghívod a `get()` metódust, a Main határozatlan ideig várhat.

## **6. Megfelelő objektuminicializálás és safe publication**

A Main-ben lehetőleg először hozz létre minden szükséges objektumot, állítsd be a kapcsolataikat, és csak utána indítsd el a szálakat.

### **Helyes sorrend**

```
PetShop shop = new PetShop();

Pet pet = new ChineseHamster("Pufi", 2);
shop.addPet(pet);

Parent parent = new Parent("Anna", shop, 1);
Child child = new Child("Jancsi", parent);

Cashier cashier = new Cashier(shop);

ExecutorService pool =
    Executors.newFixedThreadPool(4);

pool.submit(pet);
pool.submit(cashier);

Future<?> parentFuture = pool.submit(parent);
Future<?> childFuture = pool.submit(child);
```

Az executorba történő beadás előtti műveletek megfelelő memórialáthatósággal rendelkeznek a beadott feladat számára.

### **Hibás tervezési minta**

```
Parent parent = new Parent("Anna", shop, 1);

pool.submit(parent);

// Az objektum további konfigurálása
// már konkurens hozzáférés mellett történne.
```

Ez nem automatikusan hibás, ha a későbbi módosításokat megfelelően koordináljuk, de szükségtelenül megnehezítheti a programot.

### **Milyen mező legyen final?**

```
class Worker implements Runnable {

    private final String name;

    private final Storage storage;

    private final BlockingQueue<Request> requests;

    private final AtomicInteger completedTasks =
        new AtomicInteger(0);

    // ...
}
```

Általában `final` lehet:

- a szereplő neve, azonosítója;
- a közös erőforrás referenciája;
- a kommunikációs queue referenciája;
- a lock objektum referenciája;
- az atomic objektum referenciája;
- a kezdetben meghatározott kapacitás.

A `final` nem jelenti azt, hogy a hivatkozott objektum nem módosítható. Egy `final BlockingQueue` tartalma továbbra is változhat.

## **7. A megosztott állapot osztályozása**

Mielőtt megírnád a metódusokat, vizsgáld meg az osztályok összes mezőjét.

| Mező                             | Kezelés                                                      |
| -------------------------------- | ------------------------------------------------------------ |
| Változatlan név                  | `final String`                                               |
| Változatlan objektumreferencia   | `final`                                                      |
| Közös számláló                   | `AtomicInteger`                                              |
| Közös állapotjelző               | `AtomicBoolean` vagy megfelelő zárolás                       |
| Egyszer lefoglalható erőforrás   | `synchronized` vagy CAS                                      |
| Összetartozó állapotmezők        | Közös zár                                                    |
| Megosztott map                   | `ConcurrentHashMap`                                          |
| Kérelemsor                       | `BlockingQueue`                                              |
| Egyetlen szál lokális eredményei | `ArrayList` vagy más normál kollekció                        |
| Feltételre várakozás             | `wait()` / `Condition` vagy megfelelő magasabb szintű eszköz |

Ne válassz automatikusan atomic típust minden `int` és `boolean` mezőhöz. Először döntsd el, hogy egyáltalán megosztott-e a változó, és szükséges-e több mező együttes védelme.

# **Szabályos leállítás**

## **8. InterruptedException megfelelő kezelése**

A következő metódusok megszakítható várakozást biztosítanak:

| Metódus                | Mire vár?              |
| ---------------------- | ---------------------- |
| `Thread.sleep()`       | Idő eltelésére         |
| `Thread.join()`        | Szál befejeződésére    |
| `BlockingQueue.take()` | Elemre                 |
| `BlockingQueue.put()`  | Szabad kapacitásra     |
| `Future.get()`         | Feladat befejeződésére |
| `Object.wait()`        | Értesítésre            |
| `Condition.await()`    | Értesítésre            |
| `lockInterruptibly()`  | Zárra                  |
| `awaitTermination()`   | Executor leállására    |

### **Hibás megszakításkezelés**

```
@Override
public void run() {
    while (!Thread.currentThread().isInterrupted()) {
        try {
            Request request = queue.take();

            process(request);

        } catch (InterruptedException e) {
            System.out.println("Interrupted");
        }
    }
}
```

Mi a probléma?

Amikor a `take()` `InterruptedException`-t dob, a megszakítási jelző törlődik. A catch blokk nem állítja vissza, és nem lép ki a ciklusból.

A worker ezért a következő iterációban ismét folytathatja a működését.

### **Három megfelelő megoldás**

**A) A catch blokk a cikluson kívül van.**

```
@Override
public void run() {
    try {
        while (!Thread.currentThread().isInterrupted()) {
            Request request = queue.take();

            process(request);
        }
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
}
```

**B) A catch blokk a cikluson belül van, és kilépünk.**

```
@Override
public void run() {
    while (!Thread.currentThread().isInterrupted()) {
        try {
            Request request = queue.take();

            process(request);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            break;
        }
    }
}
```

**C) A catch blokkban visszatérünk.**

```
catch (InterruptedException e) {
    Thread.currentThread().interrupt();
    return;
}
```

Mindhárom használható. A ZH-n általában az első változatot ajánlom, mert egyszerű és áttekinthető.

**Megszakításkezelés szimulációja**

A catch blokk meghívja a Thread.currentThread().interrupt() metódust.

A catch blokk break utasítással kilép a ciklusból.

1

A worker a take()-ben várakozik.

flag: false

2

A Main megszakítást kezdeményez.

flag: true

3

InterruptedException keletkezik.

flag: false

4

A catch blokk végrehajtódik.

flag: false

**A ciklus tovább folytatódik.**

A jelző hamis maradt, és nincs kilépési utasítás.

A szimuláció egy cikluson belüli catch blokkot és isInterrupted() ciklusfeltételt feltételez.

## **9. isInterrupted() és interrupted() különbsége**

Ez könnyen lehet elméleti vizsgakérdés.

| Metódus                  | Melyik szál jelzőjét vizsgálja?             | Törli a jelzőt? |
| ------------------------ | ------------------------------------------- | --------------- |
| `thread.isInterrupted()` | A megadott Thread objektumét                | Nem             |
| `Thread.interrupted()`   | Az aktuálisan futó szálét                   | Igen            |
| `thread.interrupt()`     | A megadott szálnál kezdeményez megszakítást | –               |

Például:

```
Thread.currentThread().interrupt();

boolean a = Thread.currentThread().isInterrupted();
boolean b = Thread.currentThread().isInterrupted();

boolean c = Thread.interrupted();
boolean d = Thread.currentThread().isInterrupted();
```

Az értékek:

```
a = true
b = true
c = true
d = false
```

A `Thread.interrupted()` kiolvassa és törli a megszakítási jelzőt.

A folyamatos workereknél általában a következőt érdemes használni:

```
while (!Thread.currentThread().isInterrupted()) {
    // Munka
}
```

## **10. Erőforrások felszabadítása finally blokkban**

Tegyük fel, hogy egy vásárló belép a boltba, vásárol, majd távozik.

### **Hibás megoldás**

```
@Override
public void run() {
    try {
        shop.enterShop();

        shopping();

        shop.leaveShop();

    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
}
```

Ha a `shopping()` megszakítás miatt kivételt dob, a vásárló nem kerül ki a bolt nyilvántartásából.

### **Helyes megoldás**

```
@Override
public void run() {
    shop.enterShop();

    try {
        shopping();

    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();

    } finally {
        shop.leaveShop();
    }
}
```

Így minden sikeres belépéshez tartozik egy távozás.

Ugyanez az elv más erőforrásoknál is használható.

| Megszerzés                     | Felszabadítás                       |
| ------------------------------ | ----------------------------------- |
| `lock.lock()`                  | `lock.unlock()`                     |
| `shop.enterShop()`             | `shop.leaveShop()`                  |
| `garage.enter()`               | `garage.leave()`                    |
| Adatbázis-kapcsolat megnyitása | Kapcsolat bezárása                  |
| Erőforrás lefoglalása          | Erőforrás visszaadása, ha szükséges |

### **Feltételes erőforrásszerzés**

Ha a belépés sikertelen is lehet, csak sikeres belépés után szabad távozni.

```
@Override
public void run() {
    try {
        if (!garage.enter()) {
            return;
        }

        try {
            Thread.sleep(2000);

        } finally {
            garage.leave();
        }

    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
    }
}
```

A `finally` nem feltétlenül csak kivételkezelési eszköz. Normál befejeződés és `return` esetén is végrehajtódik.

## **11. Main – A vegyes életciklusú program általános sablonja**

Ez a PetShop-jellegű feladatok egyik legfontosabb újrahasználható mintája.

```
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

public class Main {

    public static void main(String[] args)
            throws InterruptedException, ExecutionException {

        List<Runnable> backgroundTasks = new ArrayList<>();
        List<Runnable> finiteTasks = new ArrayList<>();

        // Objektumok létrehozása.
        // Listák feltöltése.

        int threadCount =
            backgroundTasks.size() + finiteTasks.size();

        ExecutorService pool =
            Executors.newFixedThreadPool(threadCount);

        List<Future<?>> futures = new ArrayList<>();

        try {
            // 1. Háttérfeladatok elindítása
            for (Runnable task : backgroundTasks) {
                pool.submit(task);
            }

            // 2. Véges feladatok elindítása
            for (Runnable task : finiteTasks) {
                futures.add(pool.submit(task));
            }

            // 3. Véges feladatok megvárása
            for (Future<?> future : futures) {
                future.get();
            }

        } finally {
            // 4. Folyamatos feladatok leállítása
            pool.shutdownNow();

            // 5. A teljes leállás megvárása
            if (!pool.awaitTermination(
                    5, TimeUnit.SECONDS)) {

                System.err.println("Shutdown failed");
            }
        }

        // 6. Eredmények kiírása
    }
}
```

Ez a sablon nem üres feladatlistákat feltételez, és olyan kis szimulációra alkalmas, amelyben minden szereplő számára biztosítani szeretnénk egy workert.

### **Miért fontos a finally?**

Ha az egyik `future.get()` `ExecutionException`-t dob, a Main akkor is megpróbálja leállítani a háttérfeladatokat.

A `finally` azonban nem oldja meg azt az esetet, amikor valamelyik Future soha nem fejeződik be. Ilyenkor a program el sem jut a finally blokkig, amíg a várakozás meg nem szakad vagy időkorlát miatt véget nem ér.

## **12. Mi történik, ha egy szereplő hibával leáll?**

A konkurens programokban egyetlen szál hibája más szálak működését is megakadályozhatja.

Tegyük fel, hogy a PetShop pénztárosa egy kivétel miatt leáll, mielőtt elküldené a fizetés befejezéséről szóló jelzést.

**Cashier**

Kivétellel leáll

**Parent**

A requestCompleted.take() metódusban vár.

**Child**

A familyFinished.take() metódusban vár.

**Main**

A customerFuture.get() metódusban vár.

Egyetlen hiba miatt az egész program megakadhat.

Ez nem klasszikus, két monitorból álló deadlock, hanem egy olyan várakozási lánc, amelynek a feloldásához szükséges szereplő már nem működik.

### **Hogyan lehet robusztusabbá tenni a programot?**

A sikeres befejezés mellett a sikertelen feldolgozást is jelezhetjük.

```
enum RequestStatus {
    SUCCESS,
    FAILED
}
```

```
private final BlockingQueue<RequestStatus> result =
    new LinkedBlockingQueue<>();
```

```
public void complete(RequestStatus status) {
    result.add(status);
}

public RequestStatus awaitResult()
        throws InterruptedException {

    return result.take();
}
```

A feldolgozó szál:

```
Request request = queue.take();

try {
    process(request);

    request.complete(RequestStatus.SUCCESS);

} catch (RuntimeException e) {
    request.complete(RequestStatus.FAILED);
}
```

A kérés küldője így nemcsak a sikeres befejezésről szerezhet tudomást.

Ez a minta a feldolgozás közben keletkező `RuntimeException` kezelését szemlélteti. Megszakításra, sorban maradt kérésekre és egyéb leállítási esetekre külön szabályt kell kialakítani.

A ZH-n elsősorban a feladatban előírt hibakezelést valósítsd meg. Nem kell szükségtelenül túlbonyolítani a szimulációt.

## **13. ThreadLocalRandom – Véletlenszám-generálás szálakban**

A szimulációs feladatokban gyakran kell véletlenszerű várakozási időt, állapotot vagy erőforrást választani.

```
import java.util.concurrent.ThreadLocalRandom;
```

### **Véletlenszerű várakozás 2–5 másodperc között**

```
Thread.sleep(
    ThreadLocalRandom.current().nextInt(2000, 5001)
);
```

A felső határ kizárólagos.

### **Véletlenszerű boolean**

```
boolean needsFood =
    ThreadLocalRandom.current().nextBoolean();
```

### **Véletlenszerű enum érték**

```
State[] states = State.values();

State randomState = states[
    ThreadLocalRandom.current().nextInt(states.length)
];
```

### **Véletlenszerű listaelem**

```
if (!items.isEmpty()) {
    int index = ThreadLocalRandom.current()
        .nextInt(items.size());

    Item item = items.get(index);
}
```

Az utolsó példa akkor biztonságos ilyen formában, ha az `items` lista szálhoz kötött vagy közben nem módosul. Egy konkurensen változó listánál az üresség ellenőrzése, az index generálása és az elem lekérése közötti időben megváltozhat a lista mérete.

A `ThreadLocalRandom` konkurens környezetben elkerülheti a közösen használt `Random` példányon kialakuló versengést.

## **14. Tevékeny várakozás elkerülése**

A ZH-n külön figyelj arra, hogy egy várakozó szál ne ellenőrizze szükségtelenül folyamatosan ugyanazt a feltételt.

| Kerülendő megoldás                | Megfelelő alternatíva             |
| --------------------------------- | --------------------------------- |
| `while (queue.isEmpty()) {}`      | `queue.take()`                    |
| `while (!future.isDone()) {}`     | `future.get()`                    |
| `while (!pool.isTerminated()) {}` | `pool.awaitTermination()`         |
| `while (!finished.get()) {}`      | `wait()` vagy `Condition.await()` |
| `while (!lock.tryLock()) {}`      | `lock.lock()`                     |
| `while (thread.isAlive()) {}`     | `thread.join()`                   |
| Ismételt `poll()` és `sleep()`    | Blokkoló `take()`                 |

### **Kapcsolat a PetShop állatválasztásával**

A beadandóban a gyerek addig próbálkozott véletlenszerű állatválasztással, amíg sikerrel nem járt.

A működés egyszerűsítve:

```
while (!Thread.currentThread().isInterrupted()) {

    Pet pet = petShop.getRandomPet();

    if (pet != null && pet.select()) {
        return pet;
    }

    Thread.sleep(100);
}
```

Ez sleep-alapú polling. Nem folyamatosan terheli a processzort, de rendszeresen újrapróbálkozik.

Az eredeti feladat véletlenszerű próbálkozási követelménye miatt ez érthető megoldás volt. Egy másképpen megfogalmazott feladatnál viszont érdemes lehet az elérhető erőforrásokat külön `BlockingQueue`-ban tárolni:

```
Pet pet = availablePets.take();
```

Így nem próbálkozunk folyamatosan már lefoglalt állatok kiválasztásával. Ez azonban megváltoztatja az erőforrás-kiválasztási algoritmust, tehát csak akkor használható, ha a feladat megengedi.

## **15. Egy konkurens program teljes életciklusa**

**PetShop – Életciklus**

1/8

1\. Inicializálás2. Háttérfeladatok indítása3. Véges feladatok indítása4. Vásárlók megvárása5. Vásárlók befejeződtek6. shutdownNow()7. awaitTermination()8. Eredmények

Háttérfeladatok

Nincs elindítva

Vásárlók

Nincs elindítva

Executor

Létrehozás előtt

A Main létrehozza az összes szükséges objektumot és közös erőforrást.

ElőzőKövetkező

A program sikeres, megszakításokkal együttműködő végrehajtását szemléltetjük.

## **16. Hogyan tesztelj egy konkurens programot?**

Egyetlen sikeres futtatás nem bizonyítja, hogy a program szálbiztos.

A különböző futtatások során a szálak eltérő sorrendben hajthatják végre a műveleteket.

### **A legfontosabb tesztesetek**

| Teszt                                       | Mit ellenőriz?                                |
| ------------------------------------------- | --------------------------------------------- |
| Egyetlen producer és consumer               | Alapvető kommunikáció                         |
| Sok producer, egy consumer                  | Egyidejű kérések                              |
| Egy producer, sok consumer                  | Egy elem többszöri feldolgozásának elkerülése |
| Üres queue                                  | Megfelelő blokkolás                           |
| Megtelt queue                               | Kapacitáskezelés                              |
| Egyszerre ugyanazt az erőforrást választják | Race condition                                |
| Worker megszakítása `sleep()` közben        | Leállítás                                     |
| Worker megszakítása `take()` közben         | Leállítás                                     |
| Többszöri programfuttatás                   | Ütemezéstől függő hibák                       |
| Végső számlálók ellenőrzése                 | Konzisztencia                                 |

### **Invariánsok ellenőrzése**

Az invariáns olyan összefüggés, amelynek a program megfelelően koordinált állapotaiban teljesülnie kell.

A PetShop esetén ilyen például:

```
shop.getCurrentVisitors() == 0
```

a sikeres befejeződés után.

További invariánsok:

- Egy állatot legfeljebb egyszer választanak ki.
- Minden fizetési kérelmet legfeljebb egyszer dolgoznak fel.
- Minden sikeres fizetés ára beleszámít a bevételbe.
- Minden sikeresen belépő vásárló távozik.
- Normál befejezés után az executor leállt.

A tesztelésnél ne a konzolra írt üzenetek pontos globális sorrendjét ellenőrizd, ha a feladat nem ír elő ilyen sorrendet. A párhuzamos működés természetes következménye, hogy a sorrend változhat.

## **17. Általános ZH-ellenőrzőlista**

## **Beadás előtti ellenőrzés**

0/17

**Architektúra**

Minden önálló szereplő Runnable vagy Callable.

A közös erőforrások valóban közösek.

Minden szükséges objektum létrejön a feladatok indítása előtt.

**Szálbiztonság**

A megosztott változók megfelelően védettek.

Az összetett check-then-act műveletek atomiak.

A lokális változók nincsenek feleslegesen szinkronizálva.

A kritikus szakaszok mérete minimális.

**Kommunikáció**

A szálak ugyanazokat a megfelelő queue-kat használják.

Minden szükséges kéréshez megérkezhet a válasz.

A várakozás nem busy waiting.

A kommunikációs sorrend nem okoz deadlockot.

**Leállítás**

A thread pool mérete elegendő.

Minden szükséges feladatot beadok, mielőtt várakoznék.

Csak a véges feladatokat várom meg leállítás előtt.

Az InterruptedException kezelése megfelelő.

Az erőforrások felszabadítása finally blokkban történik.

Az executor szabályosan leáll.

Lista visszaállítása

## **18. JavaDocs gyorskeresés**

| Dokumentáció                                                                                                                                          | Keresendő részek                                             |
| ----------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------ |
| [Thread](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/Thread.html?utm_source=chatgpt.com)                                   | `interrupt`, `interrupted`, `isInterrupted`, `sleep`, `join` |
| [ExecutorService](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/ExecutorService.html?utm_source=chatgpt.com)      | `shutdown`, `shutdownNow`, `awaitTermination`                |
| [Future](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/Future.html?utm_source=chatgpt.com)                        | `get`, `cancel`, `isDone`                                    |
| [ThreadLocalRandom](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/ThreadLocalRandom.html?utm_source=chatgpt.com)  | `current`, `nextInt`, `nextBoolean`                          |
| [BlockingQueue](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/BlockingQueue.html?utm_source=chatgpt.com)          | `put`, `take`, Memory consistency effects                    |
| [java.util.concurrent](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/package-summary.html?utm_source=chatgpt.com) | Memory consistency properties                                |

# **13. lecke – Tudásellenőrzés**

## **Elméleti mini ZH**

0/5

**1. Egy Child szála meghívja egy Pet objektum select() metódusát. Melyik szálon fut le a select()?**

A Pet saját worker szálán.

A Child aktuális worker szálán.

Mindig a Main szálon.

Az executor automatikusan új szálat indít hozzá.



**2. Mi történik az interruption flaggel, amikor a Thread.sleep() InterruptedException-t dob?**

Igaz marad minden esetben.

Törlődik.

A szál azonnal megszűnik.

Az executor automatikusan leáll.



**3. Miért használunk finally blokkot a vásárló távozásához?**

Mert az AtomicInteger csak finally blokkban működik.

Mert kivétel vagy megszakítás esetén is nyilván kell tartani a távozást.

Mert a finally új szálat indít.

Mert a leaveShop() mindig kivételt dob.



**4. Mi a helyes sorrend, ha a programban véges és megszakításig futó feladatok is vannak?**

Minden Future.get(), majd shutdownNow().

shutdown(), majd minden feladat beadása.

Minden feladat beadása, a véges feladatok megvárása, shutdownNow(), awaitTermination().

awaitTermination(), majd shutdownNow(), végül submit().



**5. Mit bizonyít egyetlen sikeres futtatás egy konkurens program esetében?**

A program garantáltan deadlockmentes.

Minden megosztott változó szálbiztos.

Az adott futtatás sikeres volt, de más ütemezés esetén lehetnek hibák.

A synchronized blokkok feleslegesek.



Válaszok ellenőrzéseÚjrakezdés

## **Gyakorlati tervezési feladat – Repülőtér**

Most még ne implementáld az egész programot. Először csak az architektúrát tervezd meg.

Egy repülőtéren 12 utas, három biztonsági ellenőr és két check-in ügyintéző dolgozik párhuzamosan.

Az utasok először leadják a check-in kérelmüket, majd megvárják annak feldolgozását. Ezután biztonsági ellenőrzésre jelentkeznek, amelynek befejezését szintén megvárják. A biztonsági ellenőrzésnél az elsőbbségi utasokat előbb kell kiszolgálni.

Az ügyintézők és a biztonsági ellenőrök folyamatosan dolgoznak, amíg minden utas be nem fejezte a folyamatot. A repülőtér nyilvántartja az aktuálisan bent tartózkodó utasok és a sikeresen ellenőrzött utasok számát.

**Tervezési kérdések:**

1. Milyen osztályokat hoznál létre?
2. Melyik osztály implementálná a `Runnable` interfészt?
3. Milyen megosztott mezőkre lenne szükség, és milyen típusokat választanál hozzájuk?
4. Hány különböző kommunikációs csatorna lenne szükséges? Hol tárolnád ezeket?
5. Hogyan valósítanád meg az elsőbbségi utasok kezelését?
6. Hogyan biztosítanád, hogy minden utas a saját kérelmének feldolgozását várja meg?
7. Mekkora fixed thread poolt hoznál létre?
8. Melyik feladatok Future objektumait tárolnád el?
9. Hogyan történne a szabályos leállítás?
10. Milyen invariánsokat ellenőriznél a program végén?

Ez a gyakorlat már majdnem egy teljes ZH tervezési része. A konkrét megoldást egyelőre nem adom meg.

A leckében szereplő kódrészletek oktatási minták, külön nem fordítottam le és nem futtattam őket.

**A felkészülés állása**

1–13. lecke anyaga áttekintve

**14. ZH-megoldási stratégia és JavaDocs**

4\. fázis – Közös próbavizsga

**A következő, utolsó leckében** elkészítjük a gyakorlati ZH teljes megoldási stratégiáját: milyen sorrendben írd meg az osztályokat, hogyan gazdálkodj az idővel, hogyan keresd meg gyorsan a szükséges metódusokat a JavaDocsban, és milyen tipikus hibákat ellenőrizz közvetlenül a beadás előtt.

