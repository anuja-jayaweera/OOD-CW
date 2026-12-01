import Exceptions.InvalidTeamException;
import Exceptions.TeamUnavailableException;

import java.util.*;

public class RescueTeam {
    private final String teamId;
    private final List<String> members;
    private final Set<String> animalCategories = new HashSet<>();
    private final Set<String> skills = new HashSet<>();
    private final Set<Equipment> equipment;
    private final int maxIncidents;
    private TeamStatus status;
    private int currentIncidents = 0;

    //Constructor
    public RescueTeam(String teamId, List<String> members, Set<String> categories, Set<String> skills,
                      Set<Equipment> equipment, TeamStatus status, int maxIncidents) throws InvalidTeamException {
        if (teamId == null || teamId.isBlank()) {
            throw new InvalidTeamException("Team ID is required");
        }
        if (members == null || members.isEmpty()) {
            throw new InvalidTeamException("Team " + teamId + " must have at least one member");
        }
        if (categories == null || categories.isEmpty()) {
            throw new InvalidTeamException("Team " + teamId + " must handle at least one animal category");
        }
        if (maxIncidents < 1) {
            throw new InvalidTeamException("Team " + teamId + ": maximum incidents must be at least 1");
        }
        if (status == null) {
            throw new InvalidTeamException("Team " + teamId + ": status is required");
        }
        for (String c : categories) {
            if (!Animal.isValidCategory(c)) {
                throw new InvalidTeamException("Team " + teamId + ": invalid animal category '" + c + "'");
            }
            this.animalCategories.add(c.trim().toUpperCase());
        }
        if (skills != null) {
            for (String s : skills) this.skills.add(s.trim().toLowerCase());
        }
        this.teamId = teamId.trim().toUpperCase();
        this.members = new ArrayList<>(members);
        this.equipment = equipment == null ? new HashSet<>() : new HashSet<>(equipment);
        this.status = status;
        this.maxIncidents = maxIncidents;
    }

    public String getTeamId() {
        return teamId;
    }

    public List<String> getMembers() {
        return Collections.unmodifiableList(members);
    }

    public Set<String> getAnimalCategories() {
        return Collections.unmodifiableSet(animalCategories);
    }

    public Set<String> getSkills() {
        return Collections.unmodifiableSet(skills);
    }

    public Set<Equipment> getEquipment() {
        return Collections.unmodifiableSet(equipment);
    }

    public int getMaxIncidents() {
        return maxIncidents;
    }

    public TeamStatus getStatus() {
        return status;
    }

    public int getCurrentIncidents() {
        return currentIncidents;
    }

    public synchronized void setStatus(TeamStatus status) {
        this.status = status;
    }

    public synchronized boolean isAvailable() {
        return status != TeamStatus.UNAVAILABLE && currentIncidents < maxIncidents;
    }

    public synchronized double getWorkload() {
        return (double) currentIncidents / maxIncidents;
    }

    public boolean canHandle(String category) {
        return animalCategories.contains(category);
    }

    public boolean hasSkills(List<String> required) {
        return skills.containsAll(required);
    }

    public boolean hasEquipment(List<Equipment> required) {
        return equipment.containsAll(required);
    }

    //assigns a team to an incident
    public synchronized void assignIncident() throws TeamUnavailableException {
        if (!isAvailable()) {
            throw new TeamUnavailableException("Team " + teamId + " is not available (status: " + status + ")");
        }
        currentIncidents++;
        if (currentIncidents >= maxIncidents) status = TeamStatus.ASSIGNED;
    }

    //opposite of assignIncident this releases a team from a job once its done
    public synchronized void releaseIncident() {
        if (currentIncidents > 0) currentIncidents--;
        if (status == TeamStatus.ASSIGNED && currentIncidents < maxIncidents) status = TeamStatus.AVAILABLE;
    }

    //used when reloading saved assignments
    public synchronized void restoreAssignment() {
        currentIncidents++;
        if (currentIncidents >= maxIncidents && status == TeamStatus.AVAILABLE)
            status = TeamStatus.ASSIGNED;
    }

    @Override
    public String toString() {
        return String.format("%s | members=%s | categories=%s | skills=%s | equipment=%s | %s (%d/%d)",
                teamId, members, animalCategories, skills, equipment, getStatus(), getCurrentIncidents(), maxIncidents);
    }
}
