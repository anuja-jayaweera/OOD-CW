import Exceptions.RescueException;

import java.util.List;
import java.util.logging.Logger;

public class RescueCoordinator {
    private static final Logger LOG = Logger.getLogger(RescueCoordinator.class.getName());

    private final String coordinatorId;
    private final String name;

    //constructor
    public RescueCoordinator(String coordinatorId, String name) {
        this.coordinatorId = coordinatorId;
        this.name = name;
    }

    public String getCoordinatorId() {
        return coordinatorId; }
    public String getName() {
        return name; }

    //lets the coordinator view the suitable teams for an incident
    public List<RescueTeam> viewSuitableTeams(IncidentManager manager, String incidentId) throws RescueException {
        return manager.findSuitableTeams(incidentId);
    }

    //lets the coordinator assign teams for an incident
    public void assignTeam(IncidentManager manager, String incidentId, String teamId) throws RescueException {
        manager.assignTeam(incidentId, teamId);
        LOG.info(name + " (" + coordinatorId + ") assigned team " + teamId + " to " + incidentId);
    }

    //lets the coordinator mark an incident as complete
    public void completeIncident(IncidentManager manager, String incidentId) throws RescueException {
        manager.completeIncident(incidentId);
        LOG.info(name + " (" + coordinatorId + ") closed " + incidentId);
    }
}