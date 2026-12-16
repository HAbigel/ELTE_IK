import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

public class AuctionHouse {
    static class NFT {
        public final int artistIdx;
        public final int price;

        public NFT(int artistIdx, int price) {
            this.artistIdx = artistIdx;
            this.price = price;
        }
    }

    static class AuctionOffer {
        public int offeredSum;
        public String collectorName;

        public AuctionOffer(int offeredSum, String collectorName) {
            this.offeredSum = offeredSum;
            this.collectorName = collectorName;
        }
    }

    static int failCount = 0;

    static final int MAX_NFT_PRICE = 100;
    static final int MAX_NFT_IDX = 100_000;
    static final int MAX_COLLECTOR_OFFER = MAX_NFT_IDX / 100;

    private static final int COLLECTOR_MIN_SLEEP = 10;
    private static final int COLLECTOR_MAX_SLEEP = 20;
    private static final int MAX_AUCTION_OFFERS = 10;

    static final int ARTIST_COUNT = 10;
    static final int COLLECTOR_COUNT = 5;

    static final int INIT_ASSETS = MAX_NFT_IDX / 10 * MAX_NFT_PRICE;

    static int nftIdx = 0;
    static int remainingNftPrice = INIT_ASSETS;
    static NFT[] nfts = new NFT[MAX_NFT_IDX];

    static int totalCommission = 0;
    static int noAuctionAvailableCount = 0;
    static int soldItemCount = 0;

    // 1. feladat: ugyanaz a monitor védi az NFT-tömböt, az indexet és a keretet.
    // Ezek összetartozó adatok, ezért az ellenőrzés és a módosítás egy kritikus szakasz.
    private static final Object nftLock = new Object();

    // Az első NFT-re váró árverésvezető akkor is tovább tud lépni, ha minden
    // művész befejeződött. A számlálót kizárólag nftLock alatt érjük el.
    private static int finishedArtists = 0;

    // 2. feladat: az aukció megnyitása, lezárása és a licit beadása ugyanazon
    // monitor alatt történik. Így nem lehet egy már lezárt aukcióra licitálni.
    // A monitor a noAuctionAvailableCount növelését is védi.
    private static final Object auctionLock = new Object();

    // null: nincs aukció. Minden új aukcióhoz új BlockingQueue objektum készül.
    // Minden hozzáférés auctionLock alatt történik, ezért nem kell volatile.
    private static BlockingQueue<AuctionOffer> auctionQueue = null;

    // 3. feladat: csak a legalább egyszer nyert gyűjtők nevét kell eltárolni.
    // A Set kiszűri az ismétlődéseket; a newKeySet() szálbiztos halmazt készít.
    private static final Set<String> owners = ConcurrentHashMap.newKeySet();


    public static void main(String[] args) throws InterruptedException {
        // Task 1
        List<Thread> artists = makeArtists();

        // Task 2
        Thread auctioneer = makeAuctioneer(artists);

        // Task 3
        List<Thread> collectors = makeCollectors(auctioneer);

        // Először az összes művészt indítjuk el, hogy az árverésvezető
        // isAlive() ellenőrzése ne tévessze össze a még el nem indított
        // művészeket a már befejeződött művészekkel.
        for (Thread artist : artists) {
            artist.start();
        }

        // Az árverésvezető a gyűjtők előtt indul, ugyanebből az okból:
        // a gyűjtők csak addig dolgoznak, amíg az árverésvezető él.
        auctioneer.start();
        for (Thread collector : collectors) {
            collector.start();
        }

        // Minden szál elindult, csak most kezdünk várakozni. A join() blokkol,
        // amíg a megadott szál be nem fejeződik; nincs tevékeny várakozás.
        // A sikeres join() a szál módosításait láthatóvá teszi a Main számára.
        for (Thread artist : artists) {
            artist.join();
        }
        auctioneer.join();
        for (Thread collector : collectors) {
            collector.join();
        }

        // A feladat szerint minden szereplő magától befejeződik;
        // ezért normál működéskor nem kell interrupt() vagy System.exit().

        runChecks();
    }

    // ------------------------------------------------------------------------
    // Task 1

    private static List<Thread> makeArtists() {
        // A metódus csak létrehozza a szálakat; a Main indítja el őket.
        List<Thread> artists = new ArrayList<>();

        for (int i = 0; i < ARTIST_COUNT; i++) {
            // A lambda csak final vagy effectively final lokális változót
            // használhat. Minden művész megkapja a saját, 0-tól induló indexét.
            final int artistIdx = i;

            Thread artist = new Thread(() -> {
                try {
                    while (!Thread.currentThread().isInterrupted()) {
                        // A művész minden kísérlet előtt 20 ms-ot vár.
                        // A sleep és az ár generálása a záron kívül történik,
                        // így a többi művészt nem akadályozzuk feleslegesen.
                        sleepForMsec(20);

                        // A leírás és a TODO explicit 100..1000 tartományt kér.
                        // MAX_NFT_PRICE az eredeti skeletonban 100, és az
                        // INIT_ASSETS kiszámításában van szerepe; nem írjuk át.
                        int price = getRandomBetween(100, 1000);

                        synchronized (nftLock) {
                            // Ellenőrzés és módosítás ugyanazon monitor alatt:
                            // másik művész közben nem használhatja el a helyet
                            // vagy a még rendelkezésre álló pénzt.
                            if (nftIdx >= nfts.length || price > remainingNftPrice) {
                                break;
                            }

                            // Az új NFT a következő szabad helyre kerül, majd
                            // frissítjük a darabszámot és levonjuk az árát.
                            nfts[nftIdx] = new NFT(artistIdx, price);
                            nftIdx++;
                            remainingNftPrice -= price;

                            // Az első NFT elkészültekor az árverésvezető
                            // elindíthatja az első aukcióját. A notifyAll()
                            // nem engedi el a monitort; ez a blokk végén történik.
                            if (nftIdx == 1) {
                                nftLock.notifyAll();
                            }
                        }
                    }
                } catch (InterruptedException e) {
                    // A sleep kivétel esetén törli a megszakítási jelzőt.
                    // Visszaállítjuk, majd a művész run() metódusa befejeződik.
                    Thread.currentThread().interrupt();
                } finally {
                    // A befejezést kivétel esetén is nyilvántartjuk. Ha egyetlen
                    // NFT sem készült, a várakozó árverésvezető sem ragad bent.
                    synchronized (nftLock) {
                        finishedArtists++;
                        nftLock.notifyAll();
                    }
                }
            }, "Artist" + (i + 1));

            // A még el nem indított szálat eltároljuk a Main számára.
            artists.add(artist);
        }

        return artists;
    }

    // ------------------------------------------------------------------------
    // Task 2

    private static Thread makeAuctioneer(List<Thread> artists) {
        // Egyetlen árverésvezető fut; csak ő módosítja a totalCommission,
        // soldItemCount és owners adatokat. A Main a join() után olvassa őket.
        return new Thread(() -> {
            try {
                // A futás elején még üres lehet az NFT-tömb. Nem pollolunk:
                // a wait() elengedi nftLock-ot, így a művészek alkothatnak.
                synchronized (nftLock) {
                    while (nftIdx == 0 && finishedArtists < artists.size()) {
                        nftLock.wait();
                    }

                    // Rendkívüli eset: minden művész NFT nélkül fejeződött be.
                    if (nftIdx == 0) {
                        return;
                    }
                }

                // Pontosan 100 további aukció indul, miután minden művész
                // szála befejeződött. A művészeket addig is kiszolgáljuk.
                int extraAuctions = 0;
                while (!Thread.currentThread().isInterrupted()) {
                    boolean artistsWorking = artists.stream().anyMatch(Thread::isAlive);
                    if (!artistsWorking) {
                        if (extraAuctions >= 100) {
                            break;
                        }
                        extraAuctions++;
                    }

                    // Csak a már kitöltött tartományból választunk. A zárolás
                    // garantálja az index és a tömbelem konzisztens olvasását.
                    NFT nft;
                    synchronized (nftLock) {
                        nft = nfts[getRandomBetween(0, nftIdx - 1)];
                    }
                    // Az NFT mezői final-ok, az objektum árát ezután a zár
                    // nélkül is használhatjuk. Az aukció nem törli az NFT-t.

                    // Minden aukciónak saját, külön queue-ja van. A lokális
                    // referencia az aukció teljes élettartama alatt változatlan.
                    BlockingQueue<AuctionOffer> currentAuction =
                            new ArrayBlockingQueue<>(MAX_AUCTION_OFFERS);

                    // A közös referencián keresztül közzétesszük az új aukciót.
                    synchronized (auctionLock) {
                        auctionQueue = currentAuction;
                    }

                    AuctionOffer winningOffer = null;
                    try {
                        for (int round = 0; round < MAX_AUCTION_OFFERS; round++) {
                            // Legfeljebb 1 ms-ig blokkolunk egy licitre. NEM
                            // birtokoljuk auctionLock-ot, így a gyűjtők
                            // közben szabadon be tudják adni ajánlataikat.
                            AuctionOffer offer = currentAuction.poll(1, TimeUnit.MILLISECONDS);

                            if (offer == null) {
                                // A timeout és a lezárás között éppen érkezhet
                                // egy licit. A monitor alatt még egyszer,
                                // várakozás nélkül ellenőrizzük a sort, majd
                                // ha üres, atomikusan lezárjuk az aukciót.
                                // Így nem marad elveszett, már elfogadott licit.
                                synchronized (auctionLock) {
                                    offer = currentAuction.poll();
                                    if (offer == null) {
                                        auctionQueue = null;
                                        break;
                                    }
                                }
                            }

                            // Mindig az eddigi legnagyobb ajánlatot tartjuk meg.
                            // Egyenlő összegnél a korábban feldolgozott nyer.
                            if (winningOffer == null || offer.offeredSum > winningOffer.offeredSum) {
                                winningOffer = offer;
                            }
                        }
                    } finally {
                        // A licitkörök végén, illetve megszakításkor is lezárjuk
                        // a közös referenciát. Ez ugyanaz a zár, mint beadáskor.
                        synchronized (auctionLock) {
                            auctionQueue = null;
                        }
                    }

                    // A jutalék alapja az NFT ára + a nyertes ajánlat összege.
                    // Licit nélkül is jár a 10% alapjutalék (egész aritmetika).
                    int auctionPrice = nft.price;
                    if (winningOffer != null) {
                        auctionPrice += winningOffer.offeredSum;

                        // Csak tényleges licit esetén számolunk el eladást,
                        // és a győztes nevét az egyedi neveket tároló halmazba írjuk.
                        soldItemCount++;
                        owners.add(winningOffer.collectorName);
                    }
                    totalCommission += auctionPrice / 10;

                    // Két aukció között legalább 3 ms szünet: a közös queue
                    // null, de nem foglalunk zárat, ezért a gyűjtők ezt látják.
                    sleepForMsec(3);
                }
            } catch (InterruptedException e) {
                // A wait(), poll(timeout) és sleep megszakítható. A szál
                // visszaállítja a jelzőt és befejezi a működését.
                Thread.currentThread().interrupt();
            }
        }, "Auctioneer");
    }

    // ------------------------------------------------------------------------
    // Task 3

    private static List<Thread> makeCollectors(Thread auctioneer) {
        // A Main számára összegyűjtjük a COLLECTOR_COUNT darab gyűjtő szálat.
        List<Thread> collectors = new ArrayList<>();

        for (int i = 1; i <= COLLECTOR_COUNT; i++) {
            // A lambda egy saját, változatlan nevet kap (Collector1, ...).
            final String collectorName = "Collector" + i;

            Thread collector = new Thread(() -> {
                // Ez lokális változó, minden gyűjtőnek saját példánya van.
                // Queue-referencia alapján azonosítjuk a legutóbbi aukcióját.
                BlockingQueue<AuctionOffer> lastAuction = null;

                try {
                    // A Main az árverésvezetőt a gyűjtők előtt indítja el.
                    // Az isAlive() így valóban a befejeződést ellenőrzi.
                    while (auctioneer.isAlive() && !Thread.currentThread().isInterrupted()) {
                        // A skeleton szerint ezredmásodperc (10..20 ms).
                        // A véletlen várakozás a záron kívül történik.
                        sleepForMsec(getRandomBetween(COLLECTOR_MIN_SLEEP, COLLECTOR_MAX_SLEEP));

                        // Ha várakozás közben véget ért az aukcióvezetés,
                        // már nincs újabb licitálási kísérlet.
                        if (!auctioneer.isAlive()) {
                            break;
                        }

                        // Az ajánlat elkészítése nem igényel zárolást.
                        int offeredSum = getRandomBetween(1, MAX_COLLECTOR_OFFER);
                        AuctionOffer offer = new AuctionOffer(offeredSum, collectorName);

                        synchronized (auctionLock) {
                            // A közös queue ellenőrzése és a licit beadása
                            // egy kritikus szakasz, ezért az aukciót az
                            // árverésvezető közben nem tudja lezárni vagy lecserélni.
                            BlockingQueue<AuctionOffer> currentAuction = auctionQueue;
                            if (currentAuction == null) {
                                // A ++ önmagában nem atomi. Ugyanaz a monitor
                                // védi az összes gyűjtő számlálónövelését.
                                noAuctionAvailableCount++;
                            } else if (currentAuction != lastAuction) {
                                // Az objektumazonosság (== / !=) megmondja,
                                // hogy ez ugyanaz az aukció-e, mint az előző.
                                // Az offer() nem vár szabad helyre, tehát a
                                // közös monitor alatt sem okoz blokkoló várást.
                                if (currentAuction.offer(offer)) {
                                    // Csak sikeres beadás után jegyezzük meg
                                    // az aukciót, így egyszer licitálunk rá.
                                    lastAuction = currentAuction;
                                }
                            }
                        }
                    }
                } catch (InterruptedException e) {
                    // Megszakításkor a jelző visszaállítása után kilépünk.
                    Thread.currentThread().interrupt();
                }
            }, collectorName);

            // A Main fogja elindítani és join()-nal megvárni a szálat.
            collectors.add(collector);
        }

        return collectors;
    }

    // ------------------------------------------------------------------------
    // Tester

    private static String isOK(boolean condition) {
        if (!condition)   ++failCount;
        return isOkTxt(condition);
    }

    private static String isOkTxt(boolean condition) {
        return condition ? "GOOD" : "BAD ";
    }

    private static void runChecks() {
        if (Thread.activeCount() == 1) {
            System.out.printf("%s Only the current thread is running%n", isOK(true));
        } else {
            System.out.printf("%s %d threads are active, there should be only one%n", isOK(Thread.activeCount() == 1), Thread.activeCount());
        }

        System.out.printf("%s nftIdx > 0%n", isOK(nftIdx > 0));

        int soldPrice = IntStream.range(0, nftIdx).map(idx-> nfts[idx].price).sum();
        System.out.printf("%s Money is not lost: %d + %d = %d%n", isOK(soldPrice + remainingNftPrice == INIT_ASSETS), soldPrice, remainingNftPrice, INIT_ASSETS);

        System.out.printf("%s [Only Task 2] Total commission not zero: %d > 0%n", isOK(totalCommission > 0), totalCommission, INIT_ASSETS);

        System.out.printf("%s [Only Task 3] Sold item count not zero: %d > 0%n", isOK(soldItemCount > 0), soldItemCount, INIT_ASSETS);
        System.out.printf("%s [Only Task 3] Some collectors have become owners of NFTs: %d > 0%n", isOK(owners.size() > 0), owners.size(), INIT_ASSETS);
        System.out.printf("%s [Only Task 3] Sometimes, collectors found no auction: %d > 0%n", isOK(noAuctionAvailableCount > 0), noAuctionAvailableCount, INIT_ASSETS);

        System.out.printf("%s Altogether %d condition%s failed%n", isOkTxt(failCount == 0), failCount, failCount == 1 ? "" : "s");

        // forcibly shutting down the program (don't YOU ever do this)
        System.exit(42);
    }

    // ------------------------------------------------------------------------
    // Utilities

    private static int getRandomBetween(int min, int max) {
        return ThreadLocalRandom.current().nextInt(min, max+1);
    }

    // A várakozás megszakítását nem nyeljük el: a hívó run() metódus
    // kezeli az InterruptedException-t, így a szereplő szabályosan leállhat.
    private static void sleepForMsec(int msec) throws InterruptedException {
        Thread.sleep(msec);
    }
}
