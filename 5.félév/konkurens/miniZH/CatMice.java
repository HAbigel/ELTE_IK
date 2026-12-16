import java.util.ArrayList;
import java.util.List;

public class CatMice {

    private static Resources resources = new Resources();
    private static List<Thread> workers = new ArrayList<>();

    public static void main(String[] args) {

        for (int i = 0; i < Configuration.NUMBER_OF_CHILDREN; ++i) {
            Thread child = new Thread(() -> childAction()); // Indítsd el a childAction()-t szálként!
            workers.add(child);
            child.start();
        }

        for (int i = 0; i < Configuration.NUMBER_OF_CATS; ++i) {
            Thread cat = new Thread(() -> catAction()); // Indítsd el a catAction()-t szálként! (1 pont a két szálindítás együtt)
            workers.add(cat);
            cat.start();
        }

        new Thread(() -> loggingAction()).start();

        for (Thread worker : workers) {
            try{
                worker.join();
            } catch(InterruptedException e){
                e.printStackTrace();
            }
            // Várd be a `worker` szálat! (1 pont)
        }

        IO.println("All mice have been caught!");
        logStatus();
    }

    private static void childAction() {
        while (resources.getCatFoodStock() >= Configuration.FOOD_PER_FEEDING) {
            resources.tryToFeedCats();
            sleepForMsec(Configuration.FEEDING_FREQUENCY);
        }
        IO.println("A child has finished feeding the cats.");
    }

    private static void catAction() {
        while (!isOver()) {
            if (resources.tryToCatchMouse()) {
                sleepForMsec(Configuration.MOUSE_HUNTING_TIME);
            } else {
                // Az éhes macska vár, amíg a gyerekek ételt tesznek a táljába.
                sleepForMsec(Configuration.SLEEP_TIME);
            }
        }
        IO.println("A cat has finished hunting.");
    }

    private static void loggingAction() {
        while (!isOver()) {
            logStatus();
            sleepForMsec(Configuration.LOGGING_FREQUENCY);
        }
    }

    private static void logStatus() {
        IO.println(
                "Mice caught: " + resources.getCaughtMice() +
                "\nFood in bowl: " + resources.getFoodInBowl() +
                "\nCat food remaining: " + resources.getCatFoodStock() +
                "\n**************");
    }

    private static boolean isOver() {
        return resources.getCaughtMice() >= Configuration.MOUSE_COUNT;
    }

    public static void sleepForMsec(int msec) {
        // Várj be a `msec` ezredmásodpercig! (1 pont)
        try{
            Thread.sleep(msec);
        } catch(InterruptedException e){
            e.printStackTrace();
        }
    }
}
