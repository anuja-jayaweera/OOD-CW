import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ConcurrentProcessorTest {

    private IncidentManager manager;
    private ConcurrentProcessor processor;

    @BeforeEach
    void setUp() {
        manager = new IncidentManager();
        processor = new ConcurrentProcessor(manager);
    }

    //processReports

    @Test
    void processReportsCreatesEveryValidIncidentWithUniqueIds() throws Exception {
        List<ReportRequest> requests = new ArrayList<>();
        for (int i = 0; i < 40; i++) {
            requests.add(TestFixtures.report("bird", 1, Condition.INJURED, "Park " + i, false));
        }

        List<RescueIncident> created = processor.processReports(requests);

        assertEquals(40, created.size());
        assertEquals(40, manager.getAllIncidents().size());

        // IDs must be unique even though 4 threads were generating them at once
        Set<String> ids = new HashSet<>();
        for (RescueIncident incident : created) ids.add(incident.getIncidentId());
        assertEquals(40, ids.size());
        assertTrue(ids.contains("INC-0001"));
        assertTrue(ids.contains("INC-0040"));
    }

    @Test
    void processReportsAssessesPriorityForEachIncident() throws Exception {
        List<ReportRequest> requests = List.of(
                TestFixtures.report("bird", 2, Condition.INJURED, "Kelani River Bridge", true),
                TestFixtures.report("bird", 1, Condition.DISPLACED, "Park", false));

        List<RescueIncident> created = processor.processReports(requests);

        assertEquals(2, created.size());
        for (RescueIncident incident : created) {
            assertTrue(incident.getPriorityScore() > 0);
        }
        assertEquals(1, created.stream().filter(i -> i.getPriorityLevel() == PriorityLevel.CRITICAL).count());
        assertEquals(1, created.stream().filter(i -> i.getPriorityLevel() == PriorityLevel.LOW).count());
    }

    @Test
    void processReportsSkipsInvalidReportsAndStillProcessesTheRest() throws Exception {
        List<ReportRequest> requests = List.of(
                TestFixtures.report("bird", 1, Condition.INJURED, "Park", false),
                TestFixtures.report("dragon", 1, Condition.INJURED, "Park", false),   // invalid animal
                TestFixtures.report("bird", 1, Condition.INJURED, "", false),         // missing location
                TestFixtures.report("bird", 0, Condition.INJURED, "Park", false),     // invalid count
                TestFixtures.report("mammal", 1, Condition.TRAPPED, "Canal", false));

        List<RescueIncident> created = processor.processReports(requests);

        assertEquals(2, created.size());
        assertEquals(2, manager.getAllIncidents().size());
    }

    @Test
    void processReportsWithNoRequestsReturnsEmptyList() throws Exception {
        assertTrue(processor.processReports(List.of()).isEmpty());
        assertTrue(manager.getAllIncidents().isEmpty());
    }

    //recalculatePriorities

    @Test
    void recalculatePrioritiesAssessesEveryStoredIncident() throws Exception {
        // incidents added directly have the default (unassessed) priority of 0 / LOW
        manager.addIncident(TestFixtures.incident(
                "INC-0001", "bird", 2, Condition.INJURED, "Kelani River Bridge", true));     // 87
        manager.addIncident(TestFixtures.incident(
                "INC-0002", "mammal", 1, Condition.TRAPPED, "Dehiwala Canal Bank", false));  // 50
        manager.addIncident(TestFixtures.incident(
                "INC-0003", "reptile", 1, Condition.DISPLACED, "Garden", false));            // 23

        processor.recalculatePriorities();

        assertEquals(87, manager.getIncident("INC-0001").getPriorityScore());
        assertEquals(PriorityLevel.CRITICAL, manager.getIncident("INC-0001").getPriorityLevel());
        assertEquals(50, manager.getIncident("INC-0002").getPriorityScore());
        assertEquals(PriorityLevel.MEDIUM, manager.getIncident("INC-0002").getPriorityLevel());
        assertEquals(23, manager.getIncident("INC-0003").getPriorityScore());
        assertEquals(PriorityLevel.LOW, manager.getIncident("INC-0003").getPriorityLevel());
    }

    @Test
    void recalculatePrioritiesSurvivesAnIncidentThatCannotBeScored() throws Exception {
        manager.addIncident(TestFixtures.incident(
                "INC-0001", "bird", 0, Condition.INJURED, "Park", false));                   // count 0 -> fails
        manager.addIncident(TestFixtures.incident(
                "INC-0002", "bird", 2, Condition.INJURED, "Kelani River Bridge", true));     // 87

        assertDoesNotThrow(() -> processor.recalculatePriorities());

        assertEquals(0, manager.getIncident("INC-0001").getPriorityScore());                  // untouched
        assertEquals(87, manager.getIncident("INC-0002").getPriorityScore());                 // still processed
    }

    //searchTeamsForPending

    @Test
    void searchTeamsForPendingReturnsMatchesForEveryPendingIncident() throws Exception {
        manager.registerTeam(TestFixtures.birdTeam("T001", 5));
        manager.registerTeam(TestFixtures.team("T002", TeamStatus.AVAILABLE, 5,
                "MAMMAL", "mammal-handling;first-aid;trapped-rescue", "animal carrier"));

        manager.reportIncident(TestFixtures.report("bird", 1, Condition.INJURED, "Park", false));
        manager.reportIncident(TestFixtures.report("mammal", 1, Condition.TRAPPED, "Canal", false));
        manager.reportIncident(TestFixtures.report("reptile", 1, Condition.DISPLACED, "Garden", false));

        Map<String, List<RescueTeam>> results = processor.searchTeamsForPending();

        assertEquals(3, results.size());
        assertEquals(List.of("T001"), results.get("INC-0001").stream().map(RescueTeam::getTeamId).toList());
        assertEquals(List.of("T002"), results.get("INC-0002").stream().map(RescueTeam::getTeamId).toList());
        assertTrue(results.get("INC-0003").isEmpty());          // no reptile team exists
    }

    @Test
    void searchTeamsForPendingIgnoresIncidentsThatAreAlreadyAssigned() throws Exception {
        manager.registerTeam(TestFixtures.birdTeam("T001", 5));
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.INJURED, "Park", false));
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.DISPLACED, "Garden", false));
        manager.assignTeam("INC-0001", "T001");

        Map<String, List<RescueTeam>> results = processor.searchTeamsForPending();

        assertEquals(Set.of("INC-0002"), results.keySet());
    }

    @Test
    void searchTeamsForPendingWithNothingPendingReturnsEmptyMap() throws Exception {
        assertTrue(processor.searchTeamsForPending().isEmpty());
    }
}
