package petshop.pet;

import petshop.State;

import java.util.concurrent.ThreadLocalRandom;

public abstract class Pet implements Runnable {
    protected String name;
    protected int age;
    protected State state;
    protected boolean needsFood, needsWater, isSelected;

    public Pet(String name, int age, State state) {
        this.name = name;
        this.age = age;
        this.state = state;
        this.needsFood = false;
        this.needsWater = false;
        this.isSelected = false;
    }

    public abstract int getPrice();

    public synchronized String getName() {
        return name;
    }

    public synchronized int getAge() {
        return age;
    }

    public synchronized State getState() {
        return state;
    }

    public synchronized boolean isNeedsFood() {
        return needsFood;
    }

    public synchronized boolean isNeedsWater() {
        return needsWater;
    }

    public synchronized boolean isSelected() {
        return isSelected;
    }

    public synchronized boolean select() {
        // csak az első kiválasztáskor adjunk vissza igaz értéket
        if(!isSelected){
            isSelected = true;
            return true;
        } else {
            return false;
        }
    }

    @Override
    public void run() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        State[] states = State.values();

        while(!Thread.currentThread().isInterrupted()) {
            try {
                // 1. módosítsuk az állapotot és a szükségleteket
                synchronized(this){
                    state = states[random.nextInt(states.length)];
                    needsFood = random.nextBoolean();
                    needsWater = random.nextBoolean();
                }
                // 2. várjunk 2-5 másodpercet (Thread.sleep + ThreadLocalRandom)
                Thread.sleep(random.nextInt(2000, 5001));

            } catch (InterruptedException e) {
                // 3. kezeljük a megszakítást és a leállást
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    @Override
    public String toString() {
        // jelenítsük meg a nevet és az életkort
        return name + " - " + age + " éves";
    }
}