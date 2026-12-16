import petshop.*;
import petshop.pet.*;
import petshop.customer.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

public class Main {
    public static void main(String[] args) throws Exception {
        List<Pet> pets = new ArrayList<>();
        List<Parent> parents = new ArrayList<>();
        List<Child> children = new ArrayList<>();
        
        // 1. hozzuk létre a PetShop példányt
        PetShop shop = new PetShop();
        
        // 2. hozzuk létre az állatokat és adjuk hozzá őket a bolthoz (legalább annyi állat legyen, mint gyerek)
        pets.add(new ChineseHamster("Pufi", 2, State.FINE));
        pets.add(new ChineseHamster("Hambi", 2, State.FINE));
        pets.add(new ChineseHamster("Nyami", 2, State.FINE));
        pets.add(new CornSnake("Szuzi", 3, State.FINE));
        pets.add(new CornSnake("Szissz", 3, State.FINE));
        pets.add(new GuineaPig("Piggy", 1, State.FINE));
        pets.add(new GuineaPig("Bolyhos", 1, State.FINE));
        pets.add(new SenegalParrot("Gizmó", 1, State.FINE));
        pets.add(new TurkishAngora("Macsek", 3, State.FINE));

        for (Pet pet : pets) {
            shop.addPet(pet);
        }

        // 3. hozzuk létre a pénztárost, a szülőket és a gyerekeiket (mindent az indítás előtt)
        Cashier cashier = new Cashier(shop);
        
        parents.add(new Parent("Anna", shop, 2));
        children.add(new Child(parents.get(0), "Jancsi"));
        children.add(new Child(parents.get(0), "Csilla"));     

        parents.add(new Parent("Nina", shop, 4));
        children.add(new Child(parents.get(1), "Alíz"));
        children.add(new Child(parents.get(1), "Zsófi"));
        children.add(new Child(parents.get(1), "Enikő"));
        children.add(new Child(parents.get(1), "Pálma"));

        parents.add(new Parent("Petra", shop, 3));
        children.add(new Child(parents.get(2), "Róbert"));
        children.add(new Child(parents.get(2), "Péter"));
        children.add(new Child(parents.get(2), "Laci"));
        
        // 4. hozzuk létre az ExecutorService-t (legyen elegendő szál az ÖSSZES feladathoz, különben a szimuláció holtpontra juthat)
        int threadCount = pets.size() + parents.size() + children.size() + 1;
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        
        // 5. indítsuk el az állatokat, a pénztárost, a szülőket és a gyerekeket
        pool.submit(cashier);
        for (Pet pet : pets) {
            pool.submit(pet);
        }

        List<Future<?>> customerFutures = new ArrayList<>();

        for (Parent parent : parents) {
            customerFutures.add(pool.submit(parent));
        }

        for (Child child : children) {
            customerFutures.add(pool.submit(child));
        }

        // 6. várjuk meg az összes vásárlói feladat (szülők és gyerekek) befejezését
        for (Future<?> future : customerFutures) {
                future.get();
        }

        // 7. shutdownNow()
        pool.shutdownNow();

        // 8. awaitTermination()
        pool.awaitTermination(5, TimeUnit.SECONDS);

        // 9. írjuk ki a napi bevételt
        System.out.println("Bevétel: " + shop.getRevenue() + " Ft");

    }
}