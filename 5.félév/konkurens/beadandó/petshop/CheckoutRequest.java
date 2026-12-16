package petshop;

import petshop.customer.Parent;
import petshop.pet.Pet;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class CheckoutRequest {
    private Parent parent;
    private Pet pet;
    private BlockingQueue<Boolean> requestCompleted;

    public CheckoutRequest(Parent parent, Pet pet) {
        this.parent = parent;
        this.pet = pet;
        this.requestCompleted = new LinkedBlockingQueue<>();
    }

    public Parent getParent() {
        return parent;
    }

    public Pet getPet() {
        return pet;
    }

    public void completeRequest() {
        requestCompleted.add(true);
    }

    public void awaitRequestCompletion() throws InterruptedException {
        requestCompleted.take();
    }
}