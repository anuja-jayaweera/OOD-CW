import Exceptions.MissingEquipmentException;
import Exceptions.RescueException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RescueCoordinatorTest {

    private IncidentManager manager;
    private RescueCoordinator coordinator;

    @BeforeEach
    void setUp() throws Exception {
        manager = new IncidentManager();
        coordinator = new RescueCoordinator("C001", "Nadeesha");

        manager.reportIncident(TestFixtures.report("bird", 1, Condition.INJURED, "Park", false, "net"));
        manager.registerTeam(TestFixtures.birdTeam("T001", 2));
    }

    @Test
    void constructorStoresIdAndName() {
        assertEquals("C001", coordinator.getCoordinatorId());
        assertEquals("Nadeesha", coordinator.getName());
    }

    @Test
    void viewSuitableTeamsReturnsTheManagersMatches() throws Exception {
        List<RescueTeam> teams = coordinator.viewSuitableTeams(manager, "INC-0001");

        assertEquals(1, teams.size());
        assertEquals("T001", teams.get(0).getTeamId());
    }

    @Test
    void viewSuitableTeamsThrowsForUnknownIncident() {
        assertThrows(RescueException.class, () -> coordinator.viewSuitableTeams(manager, "INC-9999"));
    }

    @Test
    void assignTeamAssignsTheIncidentThroughTheManager() throws Exception {
        coordinator.assignTeam(manager, "INC-0001", "T001");

        RescueIncident incident = manager.getIncident("INC-0001");
        assertEquals(IncidentStatus.ASSIGNED, incident.getStatus());
        assertEquals("T001", incident.getAssignedTeamId());
        assertEquals(1, manager.getTeam("T001").getCurrentIncidents());
    }

    @Test
    void assignTeamPropagatesBusinessRuleExceptions() throws Exception {
        manager.reportIncident(TestFixtures.report("bird", 1, Condition.INJURED, "Roof", false, "ladder"));

        // INC-0002 needs a ladder T001 does not have one
        assertThrows(MissingEquipmentException.class,
                () -> coordinator.assignTeam(manager, "INC-0002", "T001"));
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, manager.getIncident("INC-0002").getStatus());
    }

    @Test
    void completeIncidentClosesAnAssignedIncidentAndFreesTheTeam() throws Exception {
        coordinator.assignTeam(manager, "INC-0001", "T001");

        coordinator.completeIncident(manager, "INC-0001");

        assertEquals(IncidentStatus.COMPLETED, manager.getIncident("INC-0001").getStatus());
        assertEquals(0, manager.getTeam("T001").getCurrentIncidents());
    }

    @Test
    void completeIncidentFailsIfIncidentWasNeverAssigned() {
        assertThrows(RescueException.class, () -> coordinator.completeIncident(manager, "INC-0001"));
    }
}
