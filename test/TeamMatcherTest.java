import Exceptions.MissingEquipmentException;
import Exceptions.TeamUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TeamMatcherTest {

    private TeamMatcher matcher;
    private RescueIncident injuredBird;    // needs: bird-handling, first-aid, and a net

    @BeforeEach
    void setUp() throws Exception {
        matcher = new TeamMatcher();
        injuredBird = TestFixtures.incident(
                "INC-0001", "bird", 2, Condition.INJURED, "Galle Road", true, "net");
    }

    private RescueTeam goodTeam(String id) throws Exception {
        return TestFixtures.team(id, TeamStatus.AVAILABLE, 2,
                "BIRD", "bird-handling;first-aid", "net;animal carrier");
    }

    //isSuitable

    @Test
    void isSuitableWhenCategorySkillsEquipmentAndAvailabilityAllMatch() throws Exception {
        assertTrue(matcher.isSuitable(goodTeam("T001"), injuredBird));
    }

    @Test
    void isNotSuitableWhenAnimalCategoryDoesNotMatch() throws Exception {
        RescueTeam mammalTeam = TestFixtures.team("T002", TeamStatus.AVAILABLE, 2,
                "MAMMAL", "bird-handling;first-aid", "net");

        assertFalse(matcher.isSuitable(mammalTeam, injuredBird));
    }

    @Test
    void isNotSuitableWhenASkillIsMissing() throws Exception {
        RescueTeam noFirstAid = TestFixtures.team("T002", TeamStatus.AVAILABLE, 2,
                "BIRD", "bird-handling", "net");

        assertFalse(matcher.isSuitable(noFirstAid, injuredBird));
    }

    @Test
    void isNotSuitableWhenRequiredEquipmentIsMissing() throws Exception {
        RescueTeam noNet = TestFixtures.team("T002", TeamStatus.AVAILABLE, 2,
                "BIRD", "bird-handling;first-aid", "animal carrier");

        assertFalse(matcher.isSuitable(noNet, injuredBird));
    }

    @Test
    void isNotSuitableWhenTeamIsUnavailableOrFull() throws Exception {
        RescueTeam unavailable = TestFixtures.team("T002", TeamStatus.UNAVAILABLE, 2,
                "BIRD", "bird-handling;first-aid", "net");
        RescueTeam full = TestFixtures.team("T003", TeamStatus.AVAILABLE, 1,
                "BIRD", "bird-handling;first-aid", "net");
        full.assignIncident();

        assertFalse(matcher.isSuitable(unavailable, injuredBird));
        assertFalse(matcher.isSuitable(full, injuredBird));
    }

    @Test
    void incidentWithNoSpecialRequirementsOnlyNeedsCategoryAndSkills() throws Exception {
        RescueIncident plain = TestFixtures.incident(
                "INC-0002", "bird", 1, Condition.DISPLACED, "Park", false);
        RescueTeam noEquipment = TestFixtures.team("T001", TeamStatus.AVAILABLE, 1,
                "BIRD", "bird-handling", "");

        assertTrue(matcher.isSuitable(noEquipment, plain));
    }

    //findSuitableTeams

    @Test
    void findSuitableTeamsFiltersOutUnsuitableTeams() throws Exception {
        RescueTeam good = goodTeam("T001");
        RescueTeam wrongCategory = TestFixtures.team("T002", TeamStatus.AVAILABLE, 2,
                "REPTILE", "bird-handling;first-aid", "net");
        RescueTeam unavailable = TestFixtures.team("T003", TeamStatus.UNAVAILABLE, 2,
                "BIRD", "bird-handling;first-aid", "net");

        List<RescueTeam> result = matcher.findSuitableTeams(
                injuredBird, List.of(good, wrongCategory, unavailable));

        assertEquals(List.of(good), result);
    }

    @Test
    void findSuitableTeamsReturnsEmptyListWhenNobodyMatches() throws Exception {
        RescueTeam mammalTeam = TestFixtures.team("T001", TeamStatus.AVAILABLE, 2,
                "MAMMAL", "mammal-handling", "net");

        assertTrue(matcher.findSuitableTeams(injuredBird, List.of(mammalTeam)).isEmpty());
        assertTrue(matcher.findSuitableTeams(injuredBird, List.of()).isEmpty());
    }

    @Test
    void findSuitableTeamsSortsByLowestWorkloadThenTeamId() throws Exception {
        RescueTeam busy = goodTeam("T001");
        busy.assignIncident();                       // workload 1/2 = 0.5
        RescueTeam idleB = goodTeam("T003");         // workload 0
        RescueTeam idleA = goodTeam("T002");         // workload 0

        List<RescueTeam> result = matcher.findSuitableTeams(injuredBird, List.of(busy, idleB, idleA));

        assertEquals(List.of(idleA, idleB, busy), result);
    }

    //validateAssignment

    @Test
    void validateAssignmentAcceptsAnAvailableCapableTeam() throws Exception {
        assertDoesNotThrow(() -> matcher.validateAssignment(goodTeam("T001"), injuredBird));
    }

    @Test
    void validateAssignmentRejectsUnavailableTeam() throws Exception {
        RescueTeam unavailable = TestFixtures.team("T001", TeamStatus.UNAVAILABLE, 2,
                "BIRD", "bird-handling;first-aid", "net");

        TeamUnavailableException ex = assertThrows(TeamUnavailableException.class,
                () -> matcher.validateAssignment(unavailable, injuredBird));

        assertTrue(ex.getMessage().contains("T001"));
    }

    @Test
    void validateAssignmentRejectsTeamThatCannotHandleTheAnimalType() throws Exception {
        RescueTeam reptileTeam = TestFixtures.team("T001", TeamStatus.AVAILABLE, 2,
                "REPTILE", "reptile-handling", "net");

        TeamUnavailableException ex = assertThrows(TeamUnavailableException.class,
                () -> matcher.validateAssignment(reptileTeam, injuredBird));

        assertTrue(ex.getMessage().contains("BIRD"));
    }

    @Test
    void validateAssignmentRejectsTeamMissingRequiredEquipment() throws Exception {
        RescueTeam noNet = TestFixtures.team("T001", TeamStatus.AVAILABLE, 2,
                "BIRD", "bird-handling;first-aid", "animal carrier");

        MissingEquipmentException ex = assertThrows(MissingEquipmentException.class,
                () -> matcher.validateAssignment(noNet, injuredBird));

        assertTrue(ex.getMessage().contains("T001"));
        assertTrue(ex.getMessage().contains("net"));
    }

    @Test
    void validateAssignmentChecksAvailabilityBeforeEquipment() throws Exception {
        RescueTeam unavailableAndNoNet = TestFixtures.team("T001", TeamStatus.UNAVAILABLE, 2,
                "BIRD", "bird-handling;first-aid", "");

        assertThrows(TeamUnavailableException.class,
                () -> matcher.validateAssignment(unavailableAndNoNet, injuredBird));
    }
}
