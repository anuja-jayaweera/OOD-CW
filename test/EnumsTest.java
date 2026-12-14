import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EnumsTest {

    //Condition

    @Test
    void conditionScoresReflectUrgency() {
        assertEquals(40, Condition.INJURED.getScore());
        assertEquals(30, Condition.TRAPPED.getScore());
        assertEquals(20, Condition.ABANDONED.getScore());
        assertEquals(15, Condition.DISPLACED.getScore());
    }

    @Test
    void injuredIsTheMostUrgentConditionAndDisplacedTheLeast() {
        for (Condition c : Condition.values()) {
            assertTrue(Condition.INJURED.getScore() >= c.getScore());
            assertTrue(Condition.DISPLACED.getScore() <= c.getScore());
        }
    }

    @Test
    void conditionValueOfParsesNamesAndRejectsUnknownOnes() {
        assertEquals(Condition.TRAPPED, Condition.valueOf("TRAPPED"));
        assertThrows(IllegalArgumentException.class, () -> Condition.valueOf("SICK"));
        assertEquals(4, Condition.values().length);
    }

    // PriorityLevel

    @Test
    void priorityLevelsAreDeclaredFromMostToLeastUrgent() {
        // RescueIncident.compareTo relies on this ordering
        assertTrue(PriorityLevel.CRITICAL.compareTo(PriorityLevel.HIGH) < 0);
        assertTrue(PriorityLevel.HIGH.compareTo(PriorityLevel.MEDIUM) < 0);
        assertTrue(PriorityLevel.MEDIUM.compareTo(PriorityLevel.LOW) < 0);
        assertEquals(4, PriorityLevel.values().length);
    }

    //IncidentStatus / TeamStatus

    @Test
    void incidentStatusHasTheThreeLifecycleStates() {
        assertEquals(3, IncidentStatus.values().length);
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, IncidentStatus.valueOf("PENDING_ASSIGNMENT"));
        assertEquals(IncidentStatus.ASSIGNED, IncidentStatus.valueOf("ASSIGNED"));
        assertEquals(IncidentStatus.COMPLETED, IncidentStatus.valueOf("COMPLETED"));
        assertThrows(IllegalArgumentException.class, () -> IncidentStatus.valueOf("DONE"));
    }

    @Test
    void teamStatusHasTheThreeAvailabilityStates() {
        assertEquals(3, TeamStatus.values().length);
        assertEquals(TeamStatus.AVAILABLE, TeamStatus.valueOf("AVAILABLE"));
        assertEquals(TeamStatus.ASSIGNED, TeamStatus.valueOf("ASSIGNED"));
        assertEquals(TeamStatus.UNAVAILABLE, TeamStatus.valueOf("UNAVAILABLE"));
        assertThrows(IllegalArgumentException.class, () -> TeamStatus.valueOf("BUSY"));
    }
}
