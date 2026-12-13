import Exceptions.InvalidPriorityException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PriorityCalculatorTest {

    private PriorityCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new PriorityCalculator();
    }

    @Test
    void calculatesCriticalScoreWithDangerAndRiskyLocation() throws Exception {
        // INJURED(40) + danger(30) + min(2*2,15)=4 + Bird(3) + bridge(10) = 87 -> CRITICAL
        RescueIncident incident = new RescueIncident(
                "INC-0001", Animal.create("bird", 2), Condition.INJURED,
                "Kelani River Bridge", true);

        int score = calculator.calculate(incident);
        assertEquals(87, score);

        calculator.assess(incident);
        assertEquals(87, incident.getPriorityScore());
        assertEquals(PriorityLevel.CRITICAL, incident.getPriorityLevel());
    }

    @Test
    void capsCountBonusAt15AndTotalScoreAt100() throws Exception {
        // INJURED(40) + danger(30) + min(20*2,15)=15 + Mammal(8) + highway(10) = 103 -> capped at 100
        RescueIncident incident = new RescueIncident(
                "INC-0002", Animal.create("mammal", 20), Condition.INJURED,
                "Southern Highway", true);

        assertEquals(100, calculator.calculate(incident));
    }

    @Test
    void classifiesAllPriorityThresholdsCorrectly() {
        assertEquals(PriorityLevel.CRITICAL, calculator.classify(75));
        assertEquals(PriorityLevel.HIGH, calculator.classify(55));
        assertEquals(PriorityLevel.MEDIUM, calculator.classify(35));
        assertEquals(PriorityLevel.LOW, calculator.classify(34));
    }

    @Test
    void throwsInvalidPriorityExceptionWhenAnimalCountIsZeroOrNegative() throws Exception {
        RescueIncident zeroAnimals = new RescueIncident(
                "INC-0003", Animal.create("reptile", 0), Condition.DISPLACED,
                "Mount Lavinia Park", false);

        assertThrows(InvalidPriorityException.class, () -> calculator.calculate(zeroAnimals));
    }
}