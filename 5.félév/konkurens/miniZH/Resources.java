public class Resources {

    private int[] catFoodStock = {Configuration.CAT_FOOD_STOCK};
    private int[] foodInBowl = {0};
    private int[] caughtMice = {0};

    public boolean tryToFeedCats() {
        synchronized(catFoodStock){
            if (catFoodStock[0] >= Configuration.FOOD_PER_FEEDING) {
                catFoodStock[0] -= Configuration.FOOD_PER_FEEDING;
                synchronized(foodInBowl){
                    foodInBowl[0] += Configuration.FOOD_PER_FEEDING;
                }
                return true;
            }
        }
        return false;
    }

    public int getCaughtMice() {
        synchronized(caughtMice){
            return caughtMice[0];
        }
    }

    public boolean tryToCatchMouse() {
        synchronized(foodInBowl){
            if (foodInBowl[0] >= Configuration.FOOD_PER_MOUSE) {
                foodInBowl[0] -= Configuration.FOOD_PER_MOUSE;
                synchronized(caughtMice){
                    ++caughtMice[0];
                }
                return true;
            }
        }
        return false;
    }

    public int getFoodInBowl() {
        synchronized(foodInBowl){
            return foodInBowl[0];
        }
    }

    public int getCatFoodStock() {
        synchronized(catFoodStock){
            return catFoodStock[0];
        }
    }
}
