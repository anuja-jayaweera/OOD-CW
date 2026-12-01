import Exceptions.MissingEquipmentException;
import Exceptions.TeamUnavailableException;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class TeamMatcher {

    public boolean isSuitable(RescueTeam team, RescueIncident incident) {
        return team.canHandle(incident.getAnimal().getCategory())
                && team.hasSkills(incident.getRequiredSkills())
                && team.hasEquipment(incident.getSpecialRequirements())
                && team.isAvailable();
    }

    //returns a list of suitable teams
    public List<RescueTeam> findSuitableTeams(RescueIncident incident, Collection<RescueTeam> teams) {
        return teams.stream()
                .filter(t -> isSuitable(t, incident))
                .sorted(Comparator.comparingDouble(RescueTeam::getWorkload)
                        .thenComparing(RescueTeam::getTeamId))
                .collect(Collectors.toList());
    }

    //checks whether a team can handle the assigned incident
    public void validateAssignment(RescueTeam team, RescueIncident incident)
            throws TeamUnavailableException, MissingEquipmentException {
        if (!team.isAvailable()) {
            throw new TeamUnavailableException(
                    "Team " + team.getTeamId() + " is not available (status " + team.getStatus() + ")");
        }
        String category = incident.getAnimal().getCategory();
        if (!team.canHandle(category)) {
            throw new TeamUnavailableException("Team " + team.getTeamId() + " cannot handle " + category + " incidents");
        }
        List<Equipment> missing = new ArrayList<>(incident.getSpecialRequirements());
        missing.removeAll(team.getEquipment());
        if (!missing.isEmpty()) {
            throw new MissingEquipmentException(
                    "Team " + team.getTeamId() + " is missing required equipment: " + missing);
        }
    }
}