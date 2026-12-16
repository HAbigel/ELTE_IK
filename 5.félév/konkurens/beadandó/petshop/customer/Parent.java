package petshop.customer;

import petshop.PetShop;
import petshop.pet.Pet;
import petshop.CheckoutRequest;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.ArrayList;
import java.util.List;

public class Parent extends Customer {
    private int numberOfChildren;
    private BlockingQueue<Pet> selectedPets;
    private BlockingQueue<Boolean> familyFinished;

    public Parent(String name, PetShop petShop, int numberOfChildren) {
        super(name, petShop);
        this.numberOfChildren = numberOfChildren;
        this.selectedPets = new LinkedBlockingQueue<>();
        this.familyFinished = new LinkedBlockingQueue<>();
    }

    public void addSelectedPet(Pet pet) throws InterruptedException {
        // helyezzük az állatot a selectedPets sorba
        selectedPets.put(pet);
    }

    public void awaitFamilyFinished() throws InterruptedException {
        // vegyünk ki egy tokent a familyFinished sorból
        familyFinished.take();
    }

    @Override
    public void run() {
        // 1. lépjünk be a boltba
        getPetShop().enterShop();
        try{
            // 2. várjuk meg, amíg minden gyerek befejezi a választást
            // 3. kérjük le a kiválasztott állatokat
            List<Pet> allChosenPets = new ArrayList<>();
            for (int i = 0; i < numberOfChildren; i++) {
                allChosenPets.add(selectedPets.take());
            }

            // 4. küldjük el a fizetési kérelmeket
            for(Pet pet : allChosenPets){
                CheckoutRequest checkoutRequest = new CheckoutRequest(this, pet);
                getPetShop().goToCheckout(checkoutRequest);
                checkoutRequest.awaitRequestCompletion();
            }

            // 5. jelezzük a gyerekeknek, hogy indulhatnak haza
            for (int i = 0; i < numberOfChildren; i++) {
                familyFinished.add(true);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            // 6. hagyjuk el a boltot
            getPetShop().leaveShop();
        }

    }
}