import Exceptions.InvalidTeamException;
import Exceptions.TeamUnavailableException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RescueTeamTest {

    private RescueTeam newTeam(TeamStatus status, int max) throws InvalidTeamException {
        return TestFixtures.team("T001", status, max,
                "BIRD;MAMMAL", "bird-handling;first-aid", "net;animal carrier");
    }

    //construction and validation

    @Test
    void constructorNormalisesIdCategoriesAndSkills() throws Exception {
        RescueTeam team = new RescueTeam(
                "  t001 ", List.of("Alice"), Set.of(" bird ", "Mammal"),
                Set.of("  Bird-Handling ", "FIRST-AID"),
                TestFixtures.equipmentSet("net"), TeamStatus.AVAILABLE, 2);

        assertEquals("T001", team.getTeamId());
        assertEquals(Set.of("BIRD", "MAMMAL"), team.getAnimalCategories());
        assertEquals(Set.of("bird-handling", "first-aid"), team.getSkills());
        assertEquals(Set.of(new Equipment("net")), team.getEquipment());
        assertEquals(2, team.getMaxIncidents());
        assertEquals(0, team.getCurrentIncidents());
        assertEquals(TeamStatus.AVAILABLE, team.getStatus());
    }

    @Test
    void constructorRejectsBlankTeamId() {
        assertThrows(InvalidTeamException.class, () -> new RescueTeam(
                null, List.of("Alice"), Set.of("BIRD"), Set.of(), Set.of(), TeamStatus.AVAILABLE, 1));
        assertThrows(InvalidTeamException.class, () -> new RescueTeam(
                "  ", List.of("Alice"), Set.of("BIRD"), Set.of(), Set.of(), TeamStatus.AVAILABLE, 1));
    }

    @Test
    void constructorRejectsMissingMembers() {
        assertThrows(InvalidTeamException.class, () -> new RescueTeam(
                "T001", null, Set.of("BIRD"), Set.of(), Set.of(), TeamStatus.AVAILABLE, 1));
        assertThrows(InvalidTeamException.class, () -> new RescueTeam(
                "T001", List.of(), Set.of("BIRD"), Set.of(), Set.of(), TeamStatus.AVAILABLE, 1));
    }

    @Test
    void constructorRejectsMissingOrInvalidCategories() {
        assertThrows(InvalidTeamException.class, () -> new RescueTeam(
                "T001", List.of("Alice"), null, Set.of(), Set.of(), TeamStatus.AVAILABLE, 1));
        assertThrows(InvalidTeamException.class, () -> new RescueTeam(
                "T001", List.of("Alice"), Set.of(), Set.of(), Set.of(), TeamStatus.AVAILABLE, 1));
        assertThrows(InvalidTeamException.class, () -> new RescueTeam(
                "T001", List.of("Alice"), Set.of("FISH"), Set.of(), Set.of(), TeamStatus.AVAILABLE, 1));
    }

    @Test
    void constructorRejectsMaxIncidentsBelowOneAndNullStatus() {
        assertThrows(InvalidTeamException.class, () -> new RescueTeam(
                "T001", List.of("Alice"), Set.of("BIRD"), Set.of(), Set.of(), TeamStatus.AVAILABLE, 0));
        assertThrows(InvalidTeamException.class, () -> new RescueTeam(
                "T001", List.of("Alice"), Set.of("BIRD"), Set.of(), Set.of(), TeamStatus.AVAILABLE, -3));
        assertThrows(InvalidTeamException.class, () -> new RescueTeam(
                "T001", List.of("Alice"), Set.of("BIRD"), Set.of(), Set.of(), null, 1));
    }

    @Test
    void nullSkillsAndEquipmentAreTreatedAsEmpty() throws Exception {
        RescueTeam team = new RescueTeam(
                "T001", List.of("Alice"), Set.of("BIRD"), null, null, TeamStatus.AVAILABLE, 1);

        assertTrue(team.getSkills().isEmpty());
        assertTrue(team.getEquipment().isEmpty());
    }

    @Test
    void gettersReturnUnmodifiableViewsAndMembersAreCopied() throws Exception {
        List<String> members = new ArrayList<>(List.of("Alice"));
        RescueTeam team = new RescueTeam(
                "T001", members, Set.of("BIRD"), Set.of("first-aid"),
                TestFixtures.equipmentSet("net"), TeamStatus.AVAILABLE, 1);

        members.add("Mallory");                       // caller's list changes later
        assertEquals(List.of("Alice"), team.getMembers());

        assertThrows(UnsupportedOperationException.class, () -> team.getMembers().add("X"));
        assertThrows(UnsupportedOperationException.class, () -> team.getAnimalCategories().add("BIRD"));
        assertThrows(UnsupportedOperationException.class, () -> team.getSkills().add("x"));
        assertThrows(UnsupportedOperationException.class, () -> team.getEquipment().add(new Equipment("x")));
    }

    //capability checks

    @Test
    void canHandleChecksAnimalCategory() throws Exception {
        RescueTeam team = newTeam(TeamStatus.AVAILABLE, 2);

        assertTrue(team.canHandle("BIRD"));
        assertTrue(team.canHandle("MAMMAL"));
        assertFalse(team.canHandle("REPTILE"));
    }

    @Test
    void hasSkillsRequiresEverySkillInTheList() throws Exception {
        RescueTeam team = newTeam(TeamStatus.AVAILABLE, 2);

        assertTrue(team.hasSkills(List.of("bird-handling")));
        assertTrue(team.hasSkills(List.of("bird-handling", "first-aid")));
        assertTrue(team.hasSkills(List.of()));
        assertFalse(team.hasSkills(List.of("bird-handling", "trapped-rescue")));
    }

    @Test
    void hasEquipmentRequiresEveryItemInTheList() throws Exception {
        RescueTeam team = newTeam(TeamStatus.AVAILABLE, 2);

        assertTrue(team.hasEquipment(List.of(new Equipment("NET"))));
        assertTrue(team.hasEquipment(List.of()));
        assertFalse(team.hasEquipment(List.of(new Equipment("net"), new Equipment("ladder"))));
    }

    //availability and workload

    @Test
    void isAvailableDependsOnStatusAndCapacity() throws Exception {
        assertTrue(newTeam(TeamStatus.AVAILABLE, 1).isAvailable());
        assertFalse(newTeam(TeamStatus.UNAVAILABLE, 1).isAvailable());

        RescueTeam team = newTeam(TeamStatus.AVAILABLE, 1);
        team.assignIncident();
        assertFalse(team.isAvailable());
    }

    @Test
    void setStatusChangesStatus() throws Exception {
        RescueTeam team = newTeam(TeamStatus.AVAILABLE, 1);

        team.setStatus(TeamStatus.UNAVAILABLE);

        assertEquals(TeamStatus.UNAVAILABLE, team.getStatus());
        assertFalse(team.isAvailable());
    }

    @Test
    void workloadIsCurrentIncidentsDividedByMax() throws Exception {
        RescueTeam team = newTeam(TeamStatus.AVAILABLE, 4);
        assertEquals(0.0, team.getWorkload(), 0.0001);

        team.assignIncident();
        assertEquals(0.25, team.getWorkload(), 0.0001);

        team.assignIncident();
        assertEquals(0.5, team.getWorkload(), 0.0001);
    }

    //assigning / releasing

    @Test
    void assignIncidentIncrementsCountAndBecomesAssignedWhenFull() throws Exception {
        RescueTeam team = newTeam(TeamStatus.AVAILABLE, 2);

        team.assignIncident();
        assertEquals(1, team.getCurrentIncidents());
        assertEquals(TeamStatus.AVAILABLE, team.getStatus());      // still has spare capacity

        team.assignIncident();
        assertEquals(2, team.getCurrentIncidents());
        assertEquals(TeamStatus.ASSIGNED, team.getStatus());       // now full
    }

    @Test
    void assignIncidentThrowsWhenTeamIsFull() throws Exception {
        RescueTeam team = newTeam(TeamStatus.AVAILABLE, 1);
        team.assignIncident();

        assertThrows(TeamUnavailableException.class, team::assignIncident);
        assertEquals(1, team.getCurrentIncidents());               // unchanged
    }

    @Test
    void assignIncidentThrowsWhenTeamIsUnavailable() throws Exception {
        RescueTeam team = newTeam(TeamStatus.UNAVAILABLE, 3);

        TeamUnavailableException ex = assertThrows(TeamUnavailableException.class, team::assignIncident);

        assertTrue(ex.getMessage().contains("T001"));
        assertEquals(0, team.getCurrentIncidents());
    }

    @Test
    void releaseIncidentDecrementsCountAndRestoresAvailability() throws Exception {
        RescueTeam team = newTeam(TeamStatus.AVAILABLE, 1);
        team.assignIncident();
        assertEquals(TeamStatus.ASSIGNED, team.getStatus());

        team.releaseIncident();

        assertEquals(0, team.getCurrentIncidents());
        assertEquals(TeamStatus.AVAILABLE, team.getStatus());
        assertTrue(team.isAvailable());
    }

    @Test
    void releaseIncidentNeverGoesBelowZero() throws Exception {
        RescueTeam team = newTeam(TeamStatus.AVAILABLE, 2);

        team.releaseIncident();
        team.releaseIncident();

        assertEquals(0, team.getCurrentIncidents());
    }

    @Test
    void releaseIncidentDoesNotMakeAnUnavailableTeamAvailable() throws Exception {
        RescueTeam team = newTeam(TeamStatus.UNAVAILABLE, 2);
        team.restoreAssignment();

        team.releaseIncident();

        assertEquals(TeamStatus.UNAVAILABLE, team.getStatus());
    }

    @Test
    void restoreAssignmentCountsIncidentAndMarksFullTeamAssigned() throws Exception {
        RescueTeam team = newTeam(TeamStatus.AVAILABLE, 2);

        team.restoreAssignment();
        assertEquals(1, team.getCurrentIncidents());
        assertEquals(TeamStatus.AVAILABLE, team.getStatus());

        team.restoreAssignment();
        assertEquals(2, team.getCurrentIncidents());
        assertEquals(TeamStatus.ASSIGNED, team.getStatus());
    }

    @Test
    void restoreAssignmentKeepsUnavailableStatus() throws Exception {
        RescueTeam team = newTeam(TeamStatus.UNAVAILABLE, 1);

        team.restoreAssignment();

        assertEquals(1, team.getCurrentIncidents());
        assertEquals(TeamStatus.UNAVAILABLE, team.getStatus());
    }

    @Test
    void toStringContainsIdStatusAndLoad() throws Exception {
        RescueTeam team = newTeam(TeamStatus.AVAILABLE, 2);
        team.assignIncident();

        String text = team.toString();

        assertTrue(text.startsWith("T001 |"));
        assertTrue(text.contains("AVAILABLE (1/2)"));
    }
}
