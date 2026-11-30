import Exceptions.MissingLocationException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class RescueIncident implements Comparable<RescueIncident> {
    private final String incidentId;
    private final Animal animal;
    private final Condition condition;
    private final String location;
    private final boolean immediateDanger;
    private final List<Equipment> specialRequirements;
    private final String reporterContact;

    private volatile int priorityScore = 0;
    private volatile PriorityLevel priorityLevel = PriorityLevel.LOW;
    private volatile IncidentStatus status = IncidentStatus.PENDING_ASSIGNMENT;
    private volatile String assignedTeamId = "";

    //Constructor
    public RescueIncident(String incidentId, Animal animal, Condition condition, String location,
                          boolean immediateDanger, List<Equipment> specialRequirements,
                          String reporterContact) throws MissingLocationException {
        //Input validation
        if (incidentId == null || incidentId.isBlank()) {
            throw new IllegalArgumentException("Incident ID is required");
        }
        if (animal == null || condition == null) {
            throw new IllegalArgumentException("Animal and condition are required");
        }
        if (location == null || location.isBlank()) {
            throw new MissingLocationException("Location is required for incident " + incidentId);
        }

        //remove white spaces and stores the values
        this.incidentId = incidentId.trim().toUpperCase();
        this.animal = animal;
        this.condition = condition;
        this.location = location.trim();
        this.immediateDanger = immediateDanger;

        //handles optional fields safely
        if (specialRequirements == null) {
            this.specialRequirements = new ArrayList<>();
        } else {
            this.specialRequirements = new ArrayList<>(specialRequirements);
        }
        this.reporterContact = reporterContact == null ? "" : reporterContact.trim();
    }

    // Overloaded constructor (no equipment and no contact)
    public RescueIncident(String incidentId, Animal animal, Condition condition, String location,
                          boolean immediateDanger) throws MissingLocationException {
        this(incidentId, animal, condition, location, immediateDanger, new ArrayList<>(), "");
    }


    //getters
    public String getIncidentId() {
        return incidentId;
    }
    public Animal getAnimal() {
        return animal;
    }
    public Condition getCondition() {
        return condition;
    }
    public String getLocation() {
        return location;
    }
    public boolean isImmediateDanger() {
        return immediateDanger;
    }
    public List<Equipment> getSpecialRequirements() {
        return Collections.unmodifiableList(specialRequirements);
    }
    public String getReporterContact() {
        return reporterContact;
    }
    public int getPriorityScore() {
        return priorityScore;
    }
    public PriorityLevel getPriorityLevel() {
        return priorityLevel;
    }
    public IncidentStatus getStatus() {
        return status;
    }
    public String getAssignedTeamId() {
        return assignedTeamId;
    }
    //polymorphism in action
    public List<String> getRequiredSkills() {
        List<String> skills = new ArrayList<>();
        skills.add(animal.getRequiredSkill());
        if (condition == Condition.INJURED) skills.add("first-aid");
        if (condition == Condition.TRAPPED) skills.add("trapped-rescue");
        return skills;
    }

    public synchronized void setPriority(int score, PriorityLevel level) {
        this.priorityScore = score;
        this.priorityLevel = level;
    }

    public void assignTo(String teamId) {
        this.assignedTeamId = teamId.trim().toUpperCase();
        this.status = IncidentStatus.ASSIGNED;
    }

    public void markCompleted() {
        this.status = IncidentStatus.COMPLETED;
    }

    //Used by fileManager
    public void restoreState(int score, PriorityLevel level, IncidentStatus status, String teamId) {
        setPriority(score, level);
        this.status = status;
        this.assignedTeamId = teamId == null ? "" : teamId.trim().toUpperCase();
    }


    @Override
    public int compareTo(RescueIncident other) {
        int byLevel = this.priorityLevel.compareTo(other.priorityLevel);
        if (byLevel != 0) return byLevel;
        int byScore = Integer.compare(other.priorityScore, this.priorityScore);
        if (byScore != 0) return byScore;
        return this.incidentId.compareTo(other.incidentId);
    }

    @Override
    public String toString() {
        String team = assignedTeamId.isEmpty() ? "" : " -> " + assignedTeamId;
        return String.format("%s | %s | %s | %s | %s (%d) | %s%s",
                incidentId, animal, condition, location, priorityLevel, priorityScore, status, team);
    }

}