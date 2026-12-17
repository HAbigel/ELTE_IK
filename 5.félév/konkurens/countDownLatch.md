# **CountDownLatch – Example ZH task**

## **Task: Restaurant opening**

A restaurant has five employees and one manager. Each employee prepares their workstation, which takes a random 100–500 milliseconds.

The manager must wait until **all five employees have finished preparing** before opening the restaurant.

Requirements:

- Use `ExecutorService` to run all six participants concurrently.
- Use `CountDownLatch` for communication.
- Do not use active waiting or `synchronized`.
- Shut down the executor properly.

## **Solution**

```
import java.util.concurrent.*;

public class Restaurant {

    private static final int EMPLOYEE_COUNT = 5;

    // The manager must wait for 5 completion signals.
    private static final CountDownLatch latch =
        new CountDownLatch(EMPLOYEE_COUNT);

    private static void employeeAction(int id) {
        try {
            // Simulate preparation.
            Thread.sleep(
                ThreadLocalRandom.current().nextInt(100, 501)
            );

            System.out.println("Employee " + id + " is ready");

            // Decrease the latch counter by one.
            latch.countDown();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void managerAction() {
        try {
            // Block until the latch counter reaches zero.
            latch.await();

            System.out.println("Restaurant is open!");

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static void main(String[] args)
            throws InterruptedException {

        ExecutorService pool =
            Executors.newFixedThreadPool(EMPLOYEE_COUNT + 1);

        pool.submit(() -> managerAction());

        // Start all employees.
        for (int i = 1; i <= EMPLOYEE_COUNT; i++) {
            final int id = i;
            pool.submit(() -> employeeAction(id));
        }

        // All tasks finish naturally.
        pool.shutdown();

        if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
            pool.shutdownNow();
        }
    }
}
```

## **How CountDownLatch works**

**CountDownLatch(5)**

# **0**

Emp. 1

Emp. 2

Emp. 3

Emp. 4

Emp. 5

**Manager**\
Restaurant is open!

Employee finishes – countDown() Reset

## **Important methods for the ZH**

| Method                             | Meaning                               |
| ---------------------------------- | ------------------------------------- |
| `new CountDownLatch(5)`            | Initializes the counter to 5          |
| `latch.countDown()`                | Decreases the counter by one          |
| `latch.await()`                    | Blocks until the counter reaches zero |
| `latch.await(5, TimeUnit.SECONDS)` | Waits with a timeout; returns boolean |
| `latch.getCount()`                 | Returns the current counter           |

## **Important exam traps**

- `countDown()` does **not** block the calling thread.
- `await()` does not decrease the counter.
- When the counter reaches zero, **all waiting threads** can continue.
- If `await()` is called after the counter has reached zero, it returns immediately.
- A `CountDownLatch` cannot be reset or reused.
- No additional `synchronized` block is necessary.

## **Connection to your previous ZH tasks**

In **AuctionHouse**, you could use a `CountDownLatch(1)` to make the auctioneer wait for the first NFT instead of using `wait()` and `notifyAll()`.

```
private static final CountDownLatch firstNFT =
    new CountDownLatch(1);
```

Artist, after successfully creating an NFT:

```
firstNFT.countDown();
```

Auctioneer, before starting auctions:

```
firstNFT.await();
```

Subsequent `countDown()` calls have no effect once the counter reaches zero.

You would still need synchronization to protect `nftIdx`, `remainingNftPrice` and the NFT array. You would also need separate handling if every artist could terminate without producing an NFT.

[CountDownLatch – JavaDocs](https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/concurrent/CountDownLatch.html?utm_source=chatgpt.com)

The restaurant solution is an illustrative example and has not been separately compiled or tested.