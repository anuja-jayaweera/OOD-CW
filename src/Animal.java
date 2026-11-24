import Exceptions.InvalidAnimalTypeException;

import java.util.Set;

public abstract class Animal {
    private static final Set<String> VALID_CATEGORIES = Set.of("BIRD", "REPTILE", "MAMMAL");

    private final int count;

    protected Animal(int count) {
        this.count = count;
    }

    public int getCount() {
        return count;
    }

    public abstract String getCategory();
    public abstract int getRiskWeight();
    public abstract String getRequiredSkill();

    public static boolean isValidCategory(String category) {
        return category != null && VALID_CATEGORIES.contains(category.trim().toUpperCase());
    }


    public static Animal create(String type, int count) throws InvalidAnimalTypeException {
        if (type == null) {
            throw new InvalidAnimalTypeException("Animal type is missing");
        }
        switch (type.trim().toUpperCase()) {
            case "BIRD":    return new Bird(count);
            case "REPTILE": return new Reptile(count);
            case "MAMMAL":  return new Mammal(count);
            default:
                throw new InvalidAnimalTypeException("Invalid animal type: '" + type + "' (use bird, reptile or mammal)");
        }
    }

    @Override
    public String toString() { return count + " x " + getCategory(); }
}
