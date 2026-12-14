import Exceptions.DuplicateIncidentException;
import Exceptions.InvalidAnimalTypeException;
import Exceptions.InvalidPriorityException;
import Exceptions.InvalidTeamException;
import Exceptions.MissingEquipmentException;
import Exceptions.MissingLocationException;
import Exceptions.RescueException;
import Exceptions.TeamUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class IncidentManagerTest {

    private IncidentManager manager;

    @BeforeEach
    void setUp() {
        manager = new IncidentManager();
    }

    //ID generation

    @Test
    void nextIncidentIdGeneratesSequentialPaddedIds() {
        assertEquals("INC-0001", manager.nextIncidentId());
        assertEquals("INC-0002", manager.nextIncidentId());
        assertEquals("INC-0003", manager.nextIncidentId());
    }

    //reporting

    @Test
    void reportIncidentCreatesAssessedAndStoredIncident() throws Exception {
        ReportRequest request = TestFixtures.report(
                "bird", 2, Condition.INJURED, "Kelani River Bridge", true, "net");

        RescueIncident incident = manager.reportIncident(request);

        assertEquals("INC-0001", incident.getIncidentId());
        assertEquals(87, incident.getPriorityScore());
        assertEquals(PriorityLevel.CRITICAL, incident.getPriorityLevel());
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, incident.getStatus());
        assertEquals(1, incident.getSpecialRequirements().size());
        assertSame(incident, manager.getIncident("INC-0001"));
    }

    @Test
    void reportIncidentIgnoresBlankAndNullEquipmentEntries() throws Exception {
        ReportRequest request = new ReportRequest("bird", 1, Condition.DISPLACED, "Park", false,
                Arrays.asList("net", "  ", null, ""), "0771234567");

        RescueIncident incident = manager.reportIncident(request);

        assertEquals(List.of(new Equipment("net")), incident.getSpecialRequirements());
    }

    @Test
    void reportIncidentWithNullRequirementsHasNoEquipment() throws Exception {
        ReportRequest request = new ReportRequest("bird", 1, Condition.DISPLACED, "Park", false, null, "");

        RescueIncident incident = manager.reportIncident(request);

        assertTrue(incident.getSpecialRequirements().isEmpty());
    }

    @Test
    void reportIncidentRejectsInvalidAnimalType() {
        ReportRequest request = TestFixtures.report("dragon", 1, Condition.INJURED, "Park", false);

        assertThrows(InvalidAnimalTypeException.class, () -> manager.reportIncident(request));
        assertTrue(manager.getAllIncidents().isEmpty());
    }

    @Test
    void reportIncidentRejectsMissingLocation() {
        ReportRequest blank = TestFixtures.report("bird", 1, Condition.INJURED, "  ", false);
        ReportRequest missing = TestFixtures.report("bird", 1, Condition.INJURED, null, false);

        assertThrows(MissingLocationException.class, () -> manager.reportIncident(blank));
        assertThrows(MissingLocationException.class, () -> manager.reportIncident(missing));
        assertTrue(manager.getAllIncidents().isEmpty());
    }

    @Test
    void reportIncidentRejectsZeroAnimalCountAndDoesNotStoreIt() {
        ReportRequest request = TestFixtures.report("bird", 0, Condition.INJURED, "Park", false);

        assertThrows(InvalidPriorityException.class, () -> manager.reportIncident(request));
        assertTrue(manager.getAllIncidents().isEmpty());
    }

    @Test
    void reportIncidentRejectsMissingCondition() {
        ReportRequest request = TestFixtures.report("bird", 1, null, "Park", false);

        assertThrows(IllegalArgumentException.class, () -> manager.reportIncident(request));
    }

    //addIncident / registerTeam

    @Test
    void addIncidentRejectsDuplicateIds() throws Exception {
        manager.addIncident(TestFixtures.incident("INC-0001", "bird", 1, Condition.INJURED, "Park", false));

        RescueIncident duplicate = TestFixtures.incident("inc-0001", "mammal", 1, Condition.TRAPPED, "Canal", false);

        assertThrows(DuplicateIncidentException.class, () -> manager.addIncident(duplicate));
        assertEquals(1, manager.getAllIncidents().size());
    }

    @Test
    void addIncidentKeepsIdCounterAheadOfLoadedIds() throws Exception {
        manager.addIncident(TestFixtures.incident("INC-0010", "bird", 1, Condition.INJURED, "Park", false));

        assertEquals("INC-0011", manager.nextIncidentId());
    }

    @Test
    void addIncidentWithNonNumericIdDoesNotBreakTheCounter() throws Exception {
        manager.addIncident(TestFixtures.incident("ABC", "bird", 1, Condition.INJURED, "Park", false));

        assertEquals("INC-0001", manager.nextIncidentId());
    }

    @Test
    void addingAnAlreadyAssignedIncidentRestoresTheTeamsWorkload() throws Exception {
        RescueTeam team = TestFixtures.birdTeam("T001", 2);
        manager.registerTeam(team);
        RescueIncident assigned = TestFixtures.incident("INC-0001", "bird", 1, Condition.INJURED, "Park", false);
        assigned.restoreState(60, PriorityLevel.HIGH, IncidentStatus.ASSIGNED, "T001");

        manager.addIncident(assigned);

        assertEquals(1, team.getCurrentIncidents());
    }

    @Test
    void registerTeamRejectsDuplicateTeamIds() throws Exception {
        manager.registerTeam(TestFixtures.birdTeam("T001", 1));

        assertThrows(InvalidTeamException.class, () -> manager.registerTeam(TestFixtures.birdTeam("t001", 2)));
        assertEquals(1, manager.getTeams().size());
    }

    //lookups

    @Test
    void getIncidentAndGetTeamIgnoreCaseAndWhitespace() throws Exception {
        RescueIncident incident = manager.reportIncident(
                TestFixtures.report("bird", 1, Condition.INJURED, "Park", false));
        RescueTeam team = TestFixtures.birdTeam("T001", 1);
        manager.registerTeam(team);

        assertSame(incident, manager.getIncident("  inc-0001 "));
        assertSame(team, manager.getTeam(" t001 "));
    }

    @Test
    void lookupsThrowRescueExceptionForUnknownOrNullIds() {
        RescueException incidentEx = assertThrows(RescueException.class, () -> manager.getIncident("INC-9999"));
        RescueException teamEx = assertThrows(RescueException.class, () -> manager.getTeam("T999"));

        assertTrue(incidentEx.getMessage().contains("INC-9999"));
        assertTrue(teamEx.getMessage().contains("T999"));
        assertThrows(RescueException.class, () -> manager.getIncident(null));
        assertThrows(RescueException.class, () -> manager.getTeam(null));
    }

    //finding teams

    @Test
    void findSuitableTeamsByIdReturnsOnlyMatchingAvailableTeams() throws Exception {
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.INJURED, "Park", false, "net"));
        RescueTeam good = TestFixtures.birdTeam("T001", 2);
        RescueTeam mammalTeam = TestFixtures.team("T002", TeamStatus.AVAILABLE, 2,
                "MAMMAL", "mammal-handling;first-aid", "net");
        manager.registerTeam(good);
        manager.registerTeam(mammalTeam);

        List<RescueTeam> result = manager.findSuitableTeams("INC-0001");

        assertEquals(List.of(good), result);
    }

    @Test
    void findSuitableTeamsByIdRejectsIncidentsThatAreNotPending() throws Exception {
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.INJURED, "Park", false));
        manager.registerTeam(TestFixtures.birdTeam("T001", 2));
        manager.assignTeam("INC-0001", "T001");

        assertThrows(RescueException.class, () -> manager.findSuitableTeams("INC-0001"));
    }

    @Test
    void findSuitableTeamsReturnsEmptyListWhenNoTeamFits() throws Exception {
        RescueIncident incident = manager.reportIncident(
                TestFixtures.report("reptile", 1, Condition.DISPLACED, "Park", false));

        assertTrue(manager.findSuitableTeams(incident).isEmpty());
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, incident.getStatus());   // stays pending
    }

    //assigning

    @Test
    void assignTeamLinksIncidentAndTeam() throws Exception {
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.INJURED, "Park", false, "net"));
        RescueTeam team = TestFixtures.birdTeam("T001", 2);
        manager.registerTeam(team);

        manager.assignTeam("inc-0001", "t001");

        RescueIncident incident = manager.getIncident("INC-0001");
        assertEquals(IncidentStatus.ASSIGNED, incident.getStatus());
        assertEquals("T001", incident.getAssignedTeamId());
        assertEquals(1, team.getCurrentIncidents());
    }

    @Test
    void assignTeamThrowsForUnknownIncidentOrTeam() throws Exception {
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.INJURED, "Park", false));
        manager.registerTeam(TestFixtures.birdTeam("T001", 1));

        assertThrows(RescueException.class, () -> manager.assignTeam("INC-0099", "T001"));
        assertThrows(RescueException.class, () -> manager.assignTeam("INC-0001", "T099"));
    }

    @Test
    void assignTeamRejectsIncidentThatIsAlreadyAssigned() throws Exception {
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.INJURED, "Park", false));
        manager.registerTeam(TestFixtures.birdTeam("T001", 2));
        manager.registerTeam(TestFixtures.birdTeam("T002", 2));
        manager.assignTeam("INC-0001", "T001");

        assertThrows(RescueException.class, () -> manager.assignTeam("INC-0001", "T002"));
        assertEquals("T001", manager.getIncident("INC-0001").getAssignedTeamId());
    }

    @Test
    void assignTeamRejectsUnavailableTeam() throws Exception {
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.INJURED, "Park", false));
        RescueTeam unavailable = TestFixtures.team("T001", TeamStatus.UNAVAILABLE, 2,
                "BIRD", "bird-handling;first-aid", "net");
        manager.registerTeam(unavailable);

        assertThrows(TeamUnavailableException.class, () -> manager.assignTeam("INC-0001", "T001"));
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, manager.getIncident("INC-0001").getStatus());
        assertEquals(0, unavailable.getCurrentIncidents());
    }

    @Test
    void assignTeamRejectsTeamWithoutRequiredEquipment() throws Exception {
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.INJURED, "Park", false, "ladder"));
        RescueTeam team = TestFixtures.birdTeam("T001", 2);       // has net + animal carrier only
        manager.registerTeam(team);

        assertThrows(MissingEquipmentException.class, () -> manager.assignTeam("INC-0001", "T001"));
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, manager.getIncident("INC-0001").getStatus());
        assertEquals(0, team.getCurrentIncidents());
    }

    @Test
    void assignTeamRejectsTeamThatCannotHandleTheAnimal() throws Exception {
        manager.reportIncident(TestFixtures.report("mammal", 1, Condition.DISPLACED, "Park", false));
        manager.registerTeam(TestFixtures.birdTeam("T001", 2));

        assertThrows(TeamUnavailableException.class, () -> manager.assignTeam("INC-0001", "T001"));
    }

    @Test
    void teamCannotBeAssignedBeyondItsMaximumWorkload() throws Exception {
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.DISPLACED, "Park", false));
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.DISPLACED, "Garden", false));
        manager.registerTeam(TestFixtures.birdTeam("T001", 1));

        manager.assignTeam("INC-0001", "T001");

        assertThrows(TeamUnavailableException.class, () -> manager.assignTeam("INC-0002", "T001"));
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, manager.getIncident("INC-0002").getStatus());
    }

    //completing

    @Test
    void completeIncidentMarksCompletedAndReleasesTheTeam() throws Exception {
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.INJURED, "Park", false));
        RescueTeam team = TestFixtures.birdTeam("T001", 1);
        manager.registerTeam(team);
        manager.assignTeam("INC-0001", "T001");
        assertEquals(TeamStatus.ASSIGNED, team.getStatus());

        manager.completeIncident("INC-0001");

        assertEquals(IncidentStatus.COMPLETED, manager.getIncident("INC-0001").getStatus());
        assertEquals(0, team.getCurrentIncidents());
        assertEquals(TeamStatus.AVAILABLE, team.getStatus());
    }

    @Test
    void completeIncidentOnlyWorksForAssignedIncidents() throws Exception {
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.INJURED, "Park", false));
        manager.registerTeam(TestFixtures.birdTeam("T001", 1));

        // still pending
        assertThrows(RescueException.class, () -> manager.completeIncident("INC-0001"));

        manager.assignTeam("INC-0001", "T001");
        manager.completeIncident("INC-0001");

        // already completed
        assertThrows(RescueException.class, () -> manager.completeIncident("INC-0001"));
        assertThrows(RescueException.class, () -> manager.completeIncident("INC-0404"));
    }

    // listing

    @Test
    void getAllIncidentsIsSortedById() throws Exception {
        manager.addIncident(TestFixtures.incident("INC-0003", "bird", 1, Condition.INJURED, "Park", false));
        manager.addIncident(TestFixtures.incident("INC-0001", "bird", 1, Condition.INJURED, "Park", false));
        manager.addIncident(TestFixtures.incident("INC-0002", "bird", 1, Condition.INJURED, "Park", false));

        List<String> ids = manager.getAllIncidents().stream().map(RescueIncident::getIncidentId).toList();

        assertEquals(List.of("INC-0001", "INC-0002", "INC-0003"), ids);
    }

    @Test
    void getIncidentsByPriorityPutsCriticalFirst() throws Exception {
        // INC-0001: DISPLACED bird, park              -> 15+2+3     = 20  LOW
        // INC-0002: INJURED mammal, highway, danger   -> 40+30+2+8+10 = 90 CRITICAL
        // INC-0003: TRAPPED reptile, canal            -> 30+2+6+10  = 48  MEDIUM
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.DISPLACED, "Park", false));
        manager.reportIncident(TestFixtures.report("mammal", 1, Condition.INJURED, "Southern Highway", true));
        manager.reportIncident(TestFixtures.report("reptile", 1, Condition.TRAPPED, "Dehiwala Canal", false));

        List<String> ids = manager.getIncidentsByPriority().stream().map(RescueIncident::getIncidentId).toList();

        assertEquals(List.of("INC-0002", "INC-0003", "INC-0001"), ids);
    }

    @Test
    void getPendingIncidentsExcludesAssignedAndCompleted() throws Exception {
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.INJURED, "Park", false));
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.DISPLACED, "Garden", false));
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.ABANDONED, "School", false));
        manager.registerTeam(TestFixtures.birdTeam("T001", 3));
        manager.assignTeam("INC-0001", "T001");
        manager.assignTeam("INC-0002", "T001");
        manager.completeIncident("INC-0002");

        List<String> ids = manager.getPendingIncidents().stream().map(RescueIncident::getIncidentId).toList();

        assertEquals(List.of("INC-0003"), ids);
    }

    @Test
    void getTeamsIsSortedById() throws Exception {
        manager.registerTeam(TestFixtures.birdTeam("T003", 1));
        manager.registerTeam(TestFixtures.birdTeam("T001", 1));
        manager.registerTeam(TestFixtures.birdTeam("T002", 1));

        List<String> ids = manager.getTeams().stream().map(RescueTeam::getTeamId).toList();

        assertEquals(List.of("T001", "T002", "T003"), ids);
    }

    @Test
    void getCalculatorReturnsAUsablePriorityCalculator() {
        assertNotNull(manager.getCalculator());
        assertEquals(PriorityLevel.CRITICAL, manager.getCalculator().classify(80));
    }
}
