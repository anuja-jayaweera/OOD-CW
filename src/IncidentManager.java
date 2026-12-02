import Exceptions.DuplicateIncidentException;
import Exceptions.InvalidTeamException;
import Exceptions.RescueException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class IncidentManager {
    private static final Logger LOG = Logger.getLogger(IncidentManager.class.getName());

    private final Map<String, RescueIncident> incidents = new ConcurrentHashMap<>();
    private final Map<String, RescueTeam> teams = new ConcurrentHashMap<>();
    private final AtomicInteger idCounter = new AtomicInteger(0);
    private final PriorityCalculator calculator = new PriorityCalculator();
    private final TeamMatcher matcher = new TeamMatcher();

    public PriorityCalculator getCalculator() { return calculator; }

    //thread safe method to create unique incident IDs
    public String nextIncidentId() {
        return String.format("INC-%04d", idCounter.incrementAndGet());
    }

    //turns a report into a real incident
    public RescueIncident reportIncident(ReportRequest request) throws RescueException {
        Animal animal = Animal.create(request.animalType(), request.count());
        List<Equipment> requirements = new ArrayList<>();
        for (String item : request.specialRequirements()) {
            if (item != null && !item.isBlank()) requirements.add(new Equipment(item));
        }
        RescueIncident incident = new RescueIncident(nextIncidentId(), animal, request.condition(),
                request.location(), request.immediateDanger(), requirements, request.contact());
        calculator.assess(incident);
        addIncident(incident);
        LOG.info("Reported " + incident);
        return incident;
    }

    //stores the incident in the incidents map
    public void addIncident(RescueIncident incident) throws DuplicateIncidentException {
        if (incidents.putIfAbsent(incident.getIncidentId(), incident) != null) {
            throw new DuplicateIncidentException("Duplicate incident ID: " + incident.getIncidentId());
        }
        syncCounter(incident.getIncidentId());
        if (incident.getStatus() == IncidentStatus.ASSIGNED) {
            RescueTeam team = teams.get(incident.getAssignedTeamId());
            if (team != null) team.restoreAssignment();
        }
    }

    //stores the team in the tems map
    public void registerTeam(RescueTeam team) throws InvalidTeamException {
        if (teams.putIfAbsent(team.getTeamId(), team) != null) {
            throw new InvalidTeamException("Duplicate team ID: " + team.getTeamId());
        }
        LOG.info("Registered team " + team.getTeamId());
    }

    //used to find an incident by ID
    public RescueIncident getIncident(String id) throws RescueException {
        RescueIncident incident = id == null ? null : incidents.get(id.trim().toUpperCase());
        if (incident == null) throw new RescueException("Incident not found: " + id);
        return incident;
    }

    //used to find a team by ID
    public RescueTeam getTeam(String id) throws RescueException {
        RescueTeam team = id == null ? null : teams.get(id.trim().toUpperCase());
        if (team == null) throw new RescueException("Team not found: " + id);
        return team;
    }

    //this method gives the rescue coordinator a short list of teams capable of handling the incident
    //version 1 - give the incident object as the parameter
    public List<RescueTeam> findSuitableTeams(RescueIncident incident) {
        return matcher.findSuitableTeams(incident, teams.values());
    }

    //version 2 - this is the actual method used in the main menu we give the incident id as a parameter
    public List<RescueTeam> findSuitableTeams(String incidentId) throws RescueException {
        RescueIncident incident = getIncident(incidentId);
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new RescueException("Incident " + incident.getIncidentId() + " is not pending assignment");
        }
        return findSuitableTeams(incident); // uses version 1
    }

    // this assigns a team to an incident
    public synchronized void assignTeam(String incidentId, String teamId) throws RescueException {
        RescueIncident incident = getIncident(incidentId);
        RescueTeam team = getTeam(teamId);
        if (incident.getStatus() != IncidentStatus.PENDING_ASSIGNMENT) {
            throw new RescueException("Incident " + incident.getIncidentId() + " is not pending assignment");
        }
        matcher.validateAssignment(team, incident);
        team.assignIncident();
        incident.assignTo(team.getTeamId());
        LOG.info("Assigned " + team.getTeamId() + " to " + incident.getIncidentId());
    }

    //this marks an incident as completed releases the team
    public synchronized void completeIncident(String incidentId) throws RescueException {
        RescueIncident incident = getIncident(incidentId);
        if (incident.getStatus() != IncidentStatus.ASSIGNED) {
            throw new RescueException("Only ASSIGNED incidents can be completed");
        }
        RescueTeam team = teams.get(incident.getAssignedTeamId());
        if (team != null) team.releaseIncident();
        incident.markCompleted();
        LOG.info("Completed " + incident.getIncidentId());
    }

    //this gives every incident sorted by ID
    public List<RescueIncident> getAllIncidents() {
        return incidents.values().stream()
                .sorted(Comparator.comparing(RescueIncident::getIncidentId))
                .collect(Collectors.toList());
    }

    //this gives the incidents sortes by priority
    public List<RescueIncident> getIncidentsByPriority() {
        List<RescueIncident> list = new ArrayList<>(incidents.values());
        Collections.sort(list);
        return list;
    }

    //this gives the incidents pending assignment
    public List<RescueIncident> getPendingIncidents() {
        return getIncidentsByPriority().stream()
                .filter(i -> i.getStatus() == IncidentStatus.PENDING_ASSIGNMENT)
                .collect(Collectors.toList());
    }

    //this gives every team sorted by id
    public List<RescueTeam> getTeams() {
        return teams.values().stream()
                .sorted(Comparator.comparing(RescueTeam::getTeamId))
                .collect(Collectors.toList());
    }

    //this prevents IDs clashing
    private void syncCounter(String id) {
        try {
            int number = Integer.parseInt(id.substring(id.lastIndexOf('-') + 1));
            idCounter.accumulateAndGet(number, Math::max);
        } catch (NumberFormatException e) {
        }
    }
}