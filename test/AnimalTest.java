import Exceptions.InvalidAnimalTypeException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AnimalTest {

    @Test
    void createReturnsCorrectSubclassAndAttributes() throws InvalidAnimalTypeException {
        Animal bird = Animal.create(" bird ", 2);
        Animal reptile = Animal.create("REPTILE", 1);
        Animal mammal = Animal.create("Mammal", 4);

        assertInstanceOf(Bird.class, bird);
        assertEquals("BIRD", bird.getCategory());
        assertEquals(2, bird.getCount());
        assertEquals(3, bird.getRiskWeight());
        assertEquals("bird-handling", bird.getRequiredSkill());

        assertInstanceOf(Reptile.class, reptile);
        assertEquals("REPTILE", reptile.getCategory());
        assertEquals(1, reptile.getCount());
        assertEquals(6, reptile.getRiskWeight());
        assertEquals("reptile-handling", reptile.getRequiredSkill());

        assertInstanceOf(Mammal.class, mammal);
        assertEquals("MAMMAL", mammal.getCategory());
        assertEquals(4, mammal.getCount());
        assertEquals(8, mammal.getRiskWeight());
        assertEquals("mammal-handling", mammal.getRequiredSkill());
    }

    @Test
    void createThrowsInvalidAnimalTypeExceptionForNullOrUnknownType() {
        assertThrows(InvalidAnimalTypeException.class, () -> Animal.create(null, 1));
        assertThrows(InvalidAnimalTypeException.class, () -> Animal.create("", 1));
        assertThrows(InvalidAnimalTypeException.class, () -> Animal.create("amphibian", 2));
    }

    @Test
    void isValidCategoryChecksCaseInsensitively() {
        assertTrue(Animal.isValidCategory("bird"));
        assertTrue(Animal.isValidCategory("  MAMMAL "));
        assertTrue(Animal.isValidCategory("Reptile"));

        assertFalse(Animal.isValidCategory("fish"));
        assertFalse(Animal.isValidCategory(""));
        assertFalse(Animal.isValidCategory(null));
    }

    @Test
    void toStringFormatsCountAndCategory() throws InvalidAnimalTypeException {
        Animal bird = Animal.create("bird", 3);
        assertEquals("3 x BIRD", bird.toString());
    }
}