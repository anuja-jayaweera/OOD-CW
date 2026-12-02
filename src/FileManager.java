import Exceptions.FileOperationException;
import Exceptions.InvalidCsvDataException;
import Exceptions.InvalidTeamException;
import Exceptions.RescueException;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class FileManager {
    private static final Logger LOG = Logger.getLogger(FileManager.class.getName());

    private static final String INCIDENT_HEADER = "incidentId,animalType,count,condition,location,"
            + "immediateDanger,specialRequirements,reporterContact,priorityScore,priorityLevel,status,assignedTeamId";
    private static final String TEAM_HEADER = "teamId,members,categories,skills,equipment,status,maxIncidents";

    private final List<String> loadErrors = new ArrayList<>();

    public List<String> getLoadErrors() {
        return new ArrayList<>(loadErrors); }

    //loading data from csv files

    //loads team data from teams.csv
    public List<RescueTeam> loadTeams(String path) throws FileOperationException {
        loadErrors.clear();
        List<RescueTeam> teams = new ArrayList<>();
        List<String> lines = readLines(path);
        for (int i = 1; i < lines.size(); i++) {          //starts from i = 1 because 0 is the header
            if (lines.get(i).isBlank())
                continue;
            try {
                teams.add(parseTeam(lines.get(i)));
            } catch (RescueException e) {
                recordError(path, i + 1, e);     //skip bad lines
            }
        }
        return teams;
    }

    //loads incident data from incidents.csv
    public List<RescueIncident> loadIncidents(String path) throws FileOperationException {
        loadErrors.clear();
        List<RescueIncident> incidents = new ArrayList<>();
        List<String> lines = readLines(path);
        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) continue;
            try {
                incidents.add(parseIncident(lines.get(i)));
            } catch (RescueException e) {
                recordError(path, i + 1, e);
            }
        }
        return incidents;
    }

    //this method is used to convert a single line in teams.csv into a RescueTeam object
    private RescueTeam parseTeam(String line) throws InvalidCsvDataException, InvalidTeamException {
        String[] f = line.split(",", -1);
        if (f.length != 7) {
            throw new InvalidCsvDataException("Expected 7 fields but found only " + f.length);
        }
        try {
            int max = Integer.parseInt(f[6].trim());
            TeamStatus status = TeamStatus.valueOf(f[5].trim().toUpperCase());
            if (status == TeamStatus.ASSIGNED) status = TeamStatus.AVAILABLE;
            return new RescueTeam(f[0], splitList(f[1]), new HashSet<>(splitList(f[2])),
                    new HashSet<>(splitList(f[3])), toEquipment(f[4]), status, max);
        } catch (IllegalArgumentException e) {
            throw new InvalidCsvDataException("Invalid number or status: " + e.getMessage());
        }
    }

    //this method is used to convert a single line in incidents.csv into a RescueIncident object
    private RescueIncident parseIncident(String line) throws RescueException {
        String[] f = line.split(",", -1);
        if (f.length != 12) {
            throw new InvalidCsvDataException("Expected 12 fields but found only " + f.length);
        }
        try {
            Animal animal = Animal.create(f[1], Integer.parseInt(f[2].trim()));
            Condition condition = Condition.valueOf(f[3].trim().toUpperCase());
            boolean danger = parseYesNo(f[5]);
            RescueIncident incident = new RescueIncident(f[0], animal, condition, f[4], danger,
                    new ArrayList<>(toEquipment(f[6])), f[7]);
            incident.restoreState(Integer.parseInt(f[8].trim()),
                    PriorityLevel.valueOf(f[9].trim().toUpperCase()),
                    IncidentStatus.valueOf(f[10].trim().toUpperCase()),
                    f[11]);
            return incident;
        } catch (IllegalArgumentException e) {
            throw new InvalidCsvDataException("Invalid value: " + e.getMessage());
        }
    }

    private boolean parseYesNo(String text) throws InvalidCsvDataException {
        String v = text.trim().toLowerCase();
        if (v.equals("yes") || v.equals("true")) return true;
        if (v.equals("no") || v.equals("false")) return false;
        throw new InvalidCsvDataException("Expected yes/no but found '" + text + "'");
    }

    // saving

    public void saveIncidents(String path, Collection<RescueIncident> incidents) throws FileOperationException {
        List<String> lines = new ArrayList<>();
        lines.add(INCIDENT_HEADER);
        for (RescueIncident i : incidents) {
            lines.add(String.join(",",
                    i.getIncidentId(),
                    i.getAnimal().getCategory().toLowerCase(),
                    String.valueOf(i.getAnimal().getCount()),
                    i.getCondition().name(),
                    clean(i.getLocation()),
                    i.isImmediateDanger() ? "yes" : "no",
                    joinEquipment(i.getSpecialRequirements()),
                    clean(i.getReporterContact()),
                    String.valueOf(i.getPriorityScore()),
                    i.getPriorityLevel().name(),
                    i.getStatus().name(),
                    i.getAssignedTeamId()));
        }
        writeLines(path, lines);
    }

    public void saveTeams(String path, Collection<RescueTeam> teams) throws FileOperationException {
        List<String> lines = new ArrayList<>();
        lines.add(TEAM_HEADER);
        for (RescueTeam t : teams) {
            lines.add(String.join(",",
                    t.getTeamId(),
                    String.join(";", t.getMembers()),
                    String.join(";", t.getAnimalCategories()),
                    String.join(";", t.getSkills()),
                    joinEquipment(t.getEquipment()),
                    t.getStatus().name(),
                    String.valueOf(t.getMaxIncidents())));
        }
        writeLines(path, lines);
    }

    public void generateReport(String path, Collection<RescueIncident> incidents) throws FileOperationException {
        List<String> lines = new ArrayList<>();
        lines.add("URBAN WILDLIFE RESCUE REPORT");
        lines.add("Generated: " + LocalDateTime.now());
        lines.add("");
        addSection(lines, "COMPLETED INCIDENTS", incidents, IncidentStatus.COMPLETED);
        addSection(lines, "ASSIGNED / IN PROGRESS", incidents, IncidentStatus.ASSIGNED);
        addSection(lines, "PENDING ASSIGNMENT", incidents, IncidentStatus.PENDING_ASSIGNMENT);
        writeLines(path, lines);
    }

    private void addSection(List<String> lines, String title, Collection<RescueIncident> all, IncidentStatus status) {
        List<RescueIncident> matching = all.stream()
                .filter(i -> i.getStatus() == status)
                .sorted()
                .collect(Collectors.toList());
        lines.add(title + " (" + matching.size() + ")");
        lines.add("-".repeat(40));
        if (matching.isEmpty()) lines.add("  none");
        for (RescueIncident i : matching) lines.add("  " + i);
        lines.add("");
    }

    //helper methods

    private List<String> readLines(String path) throws FileOperationException {
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(Paths.get(path))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        } catch (IOException e) {
            throw new FileOperationException("Cannot read file: " + path, e);
        }
        return lines;
    }

    private void writeLines(String path, List<String> lines) throws FileOperationException {
        Path p = Paths.get(path);
        try {
            if (p.getParent() != null) Files.createDirectories(p.getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(p)) {
                for (String line : lines) {
                    writer.write(line);
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            throw new FileOperationException("Cannot write file: " + path, e);
        }
    }

    private void recordError(String path, int lineNo, Exception e) {
        String message = path + " line " + lineNo + ": " + e.getMessage();
        loadErrors.add(message);
        LOG.warning("Skipped invalid CSV line - " + message);
    }

    private List<String> splitList(String field) {
        List<String> out = new ArrayList<>();
        for (String s : field.split(";")) {
            if (!s.isBlank()) out.add(s.trim());
        }
        return out;
    }

    private Set<Equipment> toEquipment(String field) {
        Set<Equipment> out = new HashSet<>();
        for (String s : splitList(field)) out.add(new Equipment(s));
        return out;
    }

    private String joinEquipment(Collection<Equipment> items) {
        return items.stream().map(Equipment::getName).collect(Collectors.joining(";"));
    }

    private String clean(String text) {
        return text.replace(",", " ").replace("\n", " ").trim();
    }
}