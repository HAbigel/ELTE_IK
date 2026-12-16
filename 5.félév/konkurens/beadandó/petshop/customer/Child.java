package petshop.customer;

import petshop.pet.Pet;

import java.util.concurrent.ThreadLocalRandom;

public class Child extends Customer {
    private Parent parent;

    public Child(Parent parent, String name) {
        super(name, parent.getPetShop());
        this.parent = parent;
    }

    @Override
    public void run() {
        try {
            // 1. lépjen be a boltba
            getPetShop().enterShop();

            // 2. nézelődjön 1-3 másodpercig
            ThreadLocalRandom random = ThreadLocalRandom.current();
            Thread.sleep(random.nextInt(1000, 3001));
            
            // 3. válasszon egy elérhető állatot
            Pet selectedPet = choosePet();

            // 4. sikeres választás esetén: parent.addSelectedPet(selectedPet);
            // 5. jelezze a szülőnek, hogy befejezte a választást
            parent.addSelectedPet(selectedPet);

            // 6. várja meg, amíg a szülő engedélyezi a család távozását
            parent.awaitFamilyFinished();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            // 7. lépjen ki a boltból
            getPetShop().leaveShop();
        }
    }

    private Pet choosePet() throws InterruptedException {
        Pet chosenPet;
        while (!Thread.currentThread().isInterrupted()) {

            chosenPet = getPetShop().getRandomPet();
            if (chosenPet != null && chosenPet.select()) {
                return chosenPet;
            }
            Thread.sleep(100);
        }

        throw new InterruptedException();
    }

}