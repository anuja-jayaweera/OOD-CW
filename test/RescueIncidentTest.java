import Exceptions.MissingLocationException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RescueIncidentTest {

    @Test
    void constructorNormalisesIdLocationAndContact() throws Exception {
        RescueIncident incident = new RescueIncident(
                "  inc-0001 ", Animal.create("bird", 2), Condition.INJURED,
                "  Galle Road  ", true, List.of(new Equipment("net")), "  0771234567 ");

        assertEquals("INC-0001", incident.getIncidentId());
        assertEquals("Galle Road", incident.getLocation());
        assertEquals("0771234567", incident.getReporterContact());
        assertEquals(Condition.INJURED, incident.getCondition());
        assertTrue(incident.isImmediateDanger());
        assertEquals(2, incident.getAnimal().getCount());
        assertEquals(1, incident.getSpecialRequirements().size());
    }

    @Test
    void newIncidentStartsPendingWithDefaultPriority() throws Exception {
        RescueIncident incident = TestFixtures.incident(
                "INC-0001", "bird", 1, Condition.INJURED, "Park", false);

        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, incident.getStatus());
        assertEquals(PriorityLevel.LOW, incident.getPriorityLevel());
        assertEquals(0, incident.getPriorityScore());
        assertEquals("", incident.getAssignedTeamId());
    }

    @Test
    void constructorRejectsBlankIdNullAnimalOrNullCondition() throws Exception {
        Animal bird = Animal.create("bird", 1);

        assertThrows(IllegalArgumentException.class,
                () -> new RescueIncident(null, bird, Condition.INJURED, "Park", false));
        assertThrows(IllegalArgumentException.class,
                () -> new RescueIncident("   ", bird, Condition.INJURED, "Park", false));
        assertThrows(IllegalArgumentException.class,
                () -> new RescueIncident("INC-0001", null, Condition.INJURED, "Park", false));
        assertThrows(IllegalArgumentException.class,
                () -> new RescueIncident("INC-0001", bird, null, "Park", false));
    }

    @Test
    void constructorThrowsMissingLocationExceptionForNullOrBlankLocation() throws Exception {
        Animal bird = Animal.create("bird", 1);

        assertThrows(MissingLocationException.class,
                () -> new RescueIncident("INC-0001", bird, Condition.INJURED, null, false));
        assertThrows(MissingLocationException.class,
                () -> new RescueIncident("INC-0001", bird, Condition.INJURED, "", false));
        assertThrows(MissingLocationException.class,
                () -> new RescueIncident("INC-0001", bird, Condition.INJURED, "   ", false));
    }

    @Test
    void overloadedConstructorDefaultsToNoEquipmentAndNoContact() throws Exception {
        RescueIncident incident = new RescueIncident(
                "INC-0002", Animal.create("mammal", 1), Condition.TRAPPED, "Canal", false);

        assertTrue(incident.getSpecialRequirements().isEmpty());
        assertEquals("", incident.getReporterContact());
    }

    @Test
    void nullEquipmentAndContactAreHandledSafely() throws Exception {
        RescueIncident incident = new RescueIncident(
                "INC-0003", Animal.create("reptile", 1), Condition.ABANDONED, "Park",
                false, null, null);

        assertNotNull(incident.getSpecialRequirements());
        assertTrue(incident.getSpecialRequirements().isEmpty());
        assertEquals("", incident.getReporterContact());
    }

    @Test
    void equipmentListIsDefensivelyCopiedAndUnmodifiable() throws Exception {
        List<Equipment> original = new ArrayList<>();
        original.add(new Equipment("net"));
        RescueIncident incident = new RescueIncident(
                "INC-0004", Animal.create("bird", 1), Condition.INJURED, "Park",
                false, original, "");

        original.add(new Equipment("ladder"));          // changing the caller's list...
        assertEquals(1, incident.getSpecialRequirements().size());   // ...must not affect the incident

        assertThrows(UnsupportedOperationException.class,
                () -> incident.getSpecialRequirements().add(new Equipment("rope")));
    }

    @Test
    void requiredSkillsDependOnAnimalTypeAndCondition() throws Exception {
        RescueIncident injuredBird = TestFixtures.incident(
                "INC-1", "bird", 1, Condition.INJURED, "Park", false);
        RescueIncident trappedMammal = TestFixtures.incident(
                "INC-2", "mammal", 1, Condition.TRAPPED, "Park", false);
        RescueIncident abandonedReptile = TestFixtures.incident(
                "INC-3", "reptile", 1, Condition.ABANDONED, "Park", false);
        RescueIncident displacedBird = TestFixtures.incident(
                "INC-4", "bird", 1, Condition.DISPLACED, "Park", false);

        assertEquals(List.of("bird-handling", "first-aid"), injuredBird.getRequiredSkills());
        assertEquals(List.of("mammal-handling", "trapped-rescue"), trappedMammal.getRequiredSkills());
        assertEquals(List.of("reptile-handling"), abandonedReptile.getRequiredSkills());
        assertEquals(List.of("bird-handling"), displacedBird.getRequiredSkills());
    }

    @Test
    void setPriorityUpdatesScoreAndLevel() throws Exception {
        RescueIncident incident = TestFixtures.incident(
                "INC-0001", "bird", 1, Condition.INJURED, "Park", false);

        incident.setPriority(82, PriorityLevel.CRITICAL);

        assertEquals(82, incident.getPriorityScore());
        assertEquals(PriorityLevel.CRITICAL, incident.getPriorityLevel());
    }

    @Test
    void assignToNormalisesTeamIdAndMarksAssigned() throws Exception {
        RescueIncident incident = TestFixtures.incident(
                "INC-0001", "bird", 1, Condition.INJURED, "Park", false);

        incident.assignTo("  t001 ");

        assertEquals("T001", incident.getAssignedTeamId());
        assertEquals(IncidentStatus.ASSIGNED, incident.getStatus());
    }

    @Test
    void markCompletedChangesStatusButKeepsTeamId() throws Exception {
        RescueIncident incident = TestFixtures.incident(
                "INC-0001", "bird", 1, Condition.INJURED, "Park", false);
        incident.assignTo("T001");

        incident.markCompleted();

        assertEquals(IncidentStatus.COMPLETED, incident.getStatus());
        assertEquals("T001", incident.getAssignedTeamId());
    }

    @Test
    void restoreStateSetsAllSavedFieldsAndHandlesNullTeam() throws Exception {
        RescueIncident incident = TestFixtures.incident(
                "INC-0001", "bird", 1, Condition.INJURED, "Park", false);

        incident.restoreState(55, PriorityLevel.HIGH, IncidentStatus.ASSIGNED, " t009 ");
        assertEquals(55, incident.getPriorityScore());
        assertEquals(PriorityLevel.HIGH, incident.getPriorityLevel());
        assertEquals(IncidentStatus.ASSIGNED, incident.getStatus());
        assertEquals("T009", incident.getAssignedTeamId());

        incident.restoreState(20, PriorityLevel.LOW, IncidentStatus.PENDING_ASSIGNMENT, null);
        assertEquals("", incident.getAssignedTeamId());
    }

    @Test
    void compareToOrdersByLevelThenScoreThenId() throws Exception {
        RescueIncident critical = TestFixtures.incident(
                "INC-0005", "bird", 1, Condition.INJURED, "Park", false);
        RescueIncident highHighScore = TestFixtures.incident(
                "INC-0004", "bird", 1, Condition.INJURED, "Park", false);
        RescueIncident highLowScore = TestFixtures.incident(
                "INC-0003", "bird", 1, Condition.INJURED, "Park", false);
        RescueIncident lowA = TestFixtures.incident(
                "INC-0001", "bird", 1, Condition.INJURED, "Park", false);
        RescueIncident lowB = TestFixtures.incident(
                "INC-0002", "bird", 1, Condition.INJURED, "Park", false);

        critical.setPriority(80, PriorityLevel.CRITICAL);
        highHighScore.setPriority(70, PriorityLevel.HIGH);
        highLowScore.setPriority(60, PriorityLevel.HIGH);
        lowA.setPriority(20, PriorityLevel.LOW);
        lowB.setPriority(20, PriorityLevel.LOW);

        // critical beats high regardless of score or id
        assertTrue(critical.compareTo(highHighScore) < 0);
        // same level: higher score comes first
        assertTrue(highHighScore.compareTo(highLowScore) < 0);
        // same level and score: lower id comes first
        assertTrue(lowA.compareTo(lowB) < 0);
        assertEquals(0, lowA.compareTo(lowA));

        List<RescueIncident> list = new ArrayList<>(List.of(lowB, highLowScore, lowA, critical, highHighScore));
        Collections.sort(list);
        assertEquals(List.of(critical, highHighScore, highLowScore, lowA, lowB), list);
    }

    @Test
    void toStringShowsTeamOnlyWhenAssigned() throws Exception {
        RescueIncident incident = TestFixtures.incident(
                "INC-0001", "bird", 2, Condition.INJURED, "Galle Road", true);

        assertEquals("INC-0001 | 2 x BIRD | INJURED | Galle Road | LOW (0) | PENDING_ASSIGNMENT",
                incident.toString());

        incident.setPriority(87, PriorityLevel.CRITICAL);
        incident.assignTo("T001");

        assertEquals("INC-0001 | 2 x BIRD | INJURED | Galle Road | CRITICAL (87) | ASSIGNED -> T001",
                incident.toString());
    }
}
