import java.util.List;
import java.util.Map;
import java.util.Queue;

// A készlet, a korlátos sor és a szálak kezeléséhez szükséges importok.
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * Egy koncertre negyfajta jegy kaphato: az A, B, C es D szektorokba.
 * Mindegyik jegyfajtabol 5 erheto el, osszesen tehat 20 jegy kaphato.
 * Mindegyik vasarlo eseten adott, melyik szektorba tartozo jegyet szeretne venni.
 */
public class TicketSaleSimulator {
    private static final int SLEEP_TIME_MIN = 100;
    private static final int SLEEP_TIME_MAX = 500;
    private static final int SHUTDOWN_TIME = 15000;

    private static final List<String> TICKET_TYPES = List.of("SECTOR A", "SECTOR B", "SECTOR C", "SECTOR D");

    private static final int TICKET_COUNT_PER_SELLER = 5;
    private static final int SELLER_COUNT = TICKET_TYPES.size();
    private static final int CUSTOMER_COUNT = SELLER_COUNT * TICKET_COUNT_PER_SELLER;

    // Szálbiztos map: minden szektorhoz a raktáron maradt jegyek száma tartozik.
    // A final a referenciát védi a lecseréléstől, nem a map tartalmát.
    private static final Map<String, Integer> TICKET_INVENTORY = new ConcurrentHashMap<>();

    // Pontosan egy jegy lehet a közös sorban. Az offer() nem vár szabad helyre:
    // ha már van benne jegy, false értékkel tér vissza, nem írja felül azt.
    // A skeleton Queue típusát megtartjuk; a konkrét implementáció szálbiztos.
    private static final Queue<String> TICKET_QUEUE = new ArrayBlockingQueue<>(1);

    // Közös monitor: a készlet és a sor frissítése, illetve a vásárló
    // peek() + poll() műveletpárja együtt védett. Minden szereplő ezt használja.
    private static final Object TICKET_LOCK = new Object();

    // 4 eladó + 20 vásárló = 24 worker. Minden szereplő el tud indulni.
    private static final ExecutorService EXECUTOR =
            Executors.newFixedThreadPool(SELLER_COUNT + CUSTOMER_COUNT);

    public static void main(String[] args) {
        // Jegykeszlet feltoltese
        TICKET_TYPES.forEach(str -> TICKET_INVENTORY.put(str, TICKET_COUNT_PER_SELLER));

        try {
            // Minden jegytípushoz pontosan egy eladót indítunk. A lambda Runnable,
            // ezért a sellerAction az executor egyik worker szálán fut le.
            for (String ticketType : TICKET_TYPES) {
                EXECUTOR.submit(() -> sellerAction(ticketType));
            }

            // Minden szektorhoz pontosan 5 vásárlót rendelünk, így a kereslet
            // jegytípusonként pontosan egyezik az induló készlettel.
            int nextCustomerId = 1;
            for (String ticketType : TICKET_TYPES) {
                for (int i = 0; i < TICKET_COUNT_PER_SELLER; i++) {
                    // A lambda final vagy effectively final lokális változót
                    // foghat be. Minden iteráció saját azonosítót kap.
                    final int customerId = nextCustomerId++;
                    EXECUTOR.submit(() -> customerAction(customerId, ticketType));
                }
            }

            // A feladat 15 másodperces szimulációt kér. A Main alszik,
            // miközben a workerek önállóan működnek. A get() időkorlát nélküli lenne.
            Thread.sleep(SHUTDOWN_TIME);

        } catch (InterruptedException e) {
            // Külső megszakítás esetén megőrizzük a jelzést. A finally blokk
            // ettől függetlenül kezdeményezi a leállást.
            Thread.currentThread().interrupt();
        } finally {
            // A 15 másodperc végén (vagy hiba esetén) megszakítjuk az esetleg
            // még működő szereplőket. Az alvók InterruptedException-t kapnak.
            EXECUTOR.shutdownNow();

            try {
                // A shutdownNow() nem várja meg a workereket; ezt külön tesszük.
                // Az egy másodperces türelmi idő a leállás ellenőrzésére szolgál.
                if (!EXECUTOR.awaitTermination(1, TimeUnit.SECONDS)) {
                    System.err.println("Executor did not terminate in time.");
                }
            } catch (InterruptedException e) {
                // A leállásra váró Main megszakítását sem nyeljük el.
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * Ez a jegyarus mukodesenek megvalositasa.
     */
    private static void sellerAction(String ticketType) {
        System.out.printf("Started seller for %s%n", ticketType);

        try {
            // Addig próbálkozunk, amíg az adott szektor készlete el nem fogy,
            // vagy a Main megszakítással le nem állítja a szimulációt.
            while (!Thread.currentThread().isInterrupted()) {
                boolean published = false;

                synchronized (TICKET_LOCK) {
                    // A készlet ellenőrzése és a sorba helyezés egyetlen
                    // kritikus szakaszban történik. Nincs negatív készlet.
                    int remaining = TICKET_INVENTORY.get(ticketType);
                    if (remaining <= 0) {
                        break;
                    }

                    // Az offer() csak akkor sikerül, ha a közös sor üres.
                    // Nem használunk blokkoló put()-ot a monitor birtokában:
                    // az megakadályozná, hogy a vásárló megszerezze a zárat
                    // és kivegye a sort megtöltő jegyet.
                    if (TICKET_QUEUE.offer(ticketType)) {
                        // Csak sikeres sorba helyezés után csökkentjük a készletet.
                        // Ha tele volt a sor, nem veszítünk el egyetlen jegyet sem.
                        TICKET_INVENTORY.put(ticketType, remaining - 1);
                        published = true;
                    }
                }

                // Csak ténylegesen elérhetővé tett jegyről írunk ki üzenetet.
                // A konzolírás a záron kívül van; az üzenetek sorrendje emiatt
                // eltérhet a párhuzamos műveletek tényleges sorrendjétől.
                if (published) {
                    System.out.println("New ticket available for " + ticketType);
                }

                // Sikeres és sikertelen próbálkozás után is véletlen ideig alszunk,
                // ahogy a feladat kéri. A zárat már elengedtük.
                sleepRandom();
            }
        } catch (InterruptedException e) {
            // A sleep() törli az interrupt jelzőt, amikor kivételt dob.
            // Visszaállítjuk a jelzőt, majd nem próbálkozunk tovább.
            Thread.currentThread().interrupt();
        }

        // Megszakításkor sem állítjuk valótlanul, hogy elfogyott a készlet.
        // A map lekérdezése szálbiztos; csak ez az eladó módosítja saját szektorát.
        if (TICKET_INVENTORY.get(ticketType) == 0) {
            System.out.printf("Tickets for %s sold out%n", ticketType);
        }
    }

    /**
     * Ez a vasarlo mukodesenek megvalositasa.
     */
    private static void customerAction(int customerId, String ticketType) {
        try {
            // Minden vásárló legfeljebb egy, a saját szektorának megfelelő jegyet vesz.
            while (!Thread.currentThread().isInterrupted()) {
                boolean purchased = false;

                synchronized (TICKET_LOCK) {
                    // A peek() megmutatja a sor első elemét, de nem veszi ki.
                    // Üres sornál null-t ad; a ticketType.equals(null) biztonságos.
                    String availableTicket = TICKET_QUEUE.peek();

                    if (ticketType.equals(availableTicket)) {
                        // A peek() és a poll() ugyanazon zár védelmében van.
                        // Így két vásárló nem veheti meg ugyanazt a jegyet,
                        // és nem kerülhet közben másik szektor jegye a sor elejére.
                        TICKET_QUEUE.poll();
                        purchased = true;
                    }
                }

                // Csak sikeres kivétel után írjuk ki a vásárlást és térünk vissza.
                // A return befejezi a Runnable feladatot, nem az egész JVM-et.
                if (purchased) {
                    System.out.printf("Customer %d got a ticket to %s%n", customerId, ticketType);
                    return;
                }

                // A feladat véletlen várakozás utáni újraellenőrzést kér.
                // A take() idegen szektor jegyét is kivenné, ezért nem használjuk.
                // A sleep() alatt egyetlen közös zárat sem birtoklunk.
                sleepRandom();
            }
        } catch (InterruptedException e) {
            // A Main shutdownNow() hívása megszakíthatja a várakozást.
            // A jelző visszaállítása után a vásárló szabályosan befejeződik.
            Thread.currentThread().interrupt();
        }
    }

    // Mindkét szereplő 100–500 ms közötti véletlen ideig vár.
    // A nextInt felső határa kizárólagos, ezért a maximumhoz 1-et adunk.
    // A kivételt továbbadjuk, hogy a hívó befejezhesse a futását.
    private static void sleepRandom() throws InterruptedException {
        Thread.sleep(ThreadLocalRandom.current().nextInt(SLEEP_TIME_MIN, SLEEP_TIME_MAX + 1));
    }
}
