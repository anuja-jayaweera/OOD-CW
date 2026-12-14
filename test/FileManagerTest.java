import Exceptions.FileOperationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class FileManagerTest {

    private static final String TEAM_HEADER = "teamId,members,categories,skills,equipment,status,maxIncidents";
    private static final String INCIDENT_HEADER = "incidentId,animalType,count,condition,location,"
            + "immediateDanger,specialRequirements,reporterContact,priorityScore,priorityLevel,status,assignedTeamId";

    @TempDir
    Path tempDir;

    private FileManager files;

    @BeforeEach
    void setUp() {
        files = new FileManager();
    }

    /** Writes the given lines to a file in the temp directory and returns its path as a String. */
    private String write(String fileName, String... lines) throws IOException {
        Path path = tempDir.resolve(fileName);
        Files.write(path, List.of(lines));
        return path.toString();
    }


    //loadTeams

    @Test
    void loadTeamsParsesAValidFile() throws Exception {
        String path = write("teams.csv", TEAM_HEADER,
                "T001,Amal;Nimali,BIRD,first-aid;bird-handling,net;animal carrier,AVAILABLE,2",
                "T002,Kasun,MAMMAL;REPTILE,reptile-handling,catch pole,UNAVAILABLE,3");

        List<RescueTeam> teams = files.loadTeams(path);

        assertEquals(2, teams.size());
        assertTrue(files.getLoadErrors().isEmpty());

        RescueTeam t1 = teams.get(0);
        assertEquals("T001", t1.getTeamId());
        assertEquals(List.of("Amal", "Nimali"), t1.getMembers());
        assertEquals(Set.of("BIRD"), t1.getAnimalCategories());
        assertEquals(Set.of("first-aid", "bird-handling"), t1.getSkills());
        assertEquals(Set.of(new Equipment("net"), new Equipment("animal carrier")), t1.getEquipment());
        assertEquals(TeamStatus.AVAILABLE, t1.getStatus());
        assertEquals(2, t1.getMaxIncidents());

        RescueTeam t2 = teams.get(1);
        assertEquals(Set.of("MAMMAL", "REPTILE"), t2.getAnimalCategories());
        assertEquals(TeamStatus.UNAVAILABLE, t2.getStatus());
    }

    @Test
    void loadTeamsTurnsSavedAssignedStatusBackIntoAvailable() throws Exception {
        String path = write("teams.csv", TEAM_HEADER,
                "T001,Amal,BIRD,first-aid,net,ASSIGNED,1");

        List<RescueTeam> teams = files.loadTeams(path);

        assertEquals(TeamStatus.AVAILABLE, teams.get(0).getStatus());
        assertEquals(0, teams.get(0).getCurrentIncidents());
    }

    @Test
    void loadTeamsSkipsInvalidLinesAndRecordsAnErrorForEach() throws Exception {
        String path = write("teams.csv", TEAM_HEADER,                              // line 1
                "T001,Amal,BIRD,first-aid,net,AVAILABLE,2",                       // line 2 valid
                "T002,OnlyFive,BIRD,first-aid,net",                               // line 3 wrong field count
                "",                                                               // line 4 blank (ignored)
                "T003,Bob,BIRD,first-aid,net,AVAILABLE,abc",                      // line 5 max not a number
                "T004,Bob,BIRD,first-aid,net,BROKEN,2",                           // line 6 invalid status
                "T005,Bob,FISH,first-aid,net,AVAILABLE,2",                        // line 7 invalid category
                "T006,,BIRD,first-aid,net,AVAILABLE,2",                           // line 8 no members
                "T007,Bob,BIRD,first-aid,net,AVAILABLE,0",                        // line 9 max < 1
                "T008,Cara,MAMMAL,first-aid,net,AVAILABLE,1");                    // line 10 valid

        List<RescueTeam> teams = files.loadTeams(path);

        assertEquals(List.of("T001", "T008"), teams.stream().map(RescueTeam::getTeamId).toList());

        List<String> errors = files.getLoadErrors();
        assertEquals(6, errors.size());
        assertTrue(errors.get(0).contains("line 3"));
        assertTrue(errors.get(0).contains("Expected 7 fields"));
        assertTrue(errors.get(1).contains("line 5"));
        assertTrue(errors.get(2).contains("line 6"));
        assertTrue(errors.get(3).contains("line 7"));
        assertTrue(errors.get(4).contains("line 8"));
        assertTrue(errors.get(5).contains("line 9"));
    }

    @Test
    void loadTeamsThrowsFileOperationExceptionWhenFileDoesNotExist() {
        String missing = tempDir.resolve("does-not-exist.csv").toString();

        FileOperationException ex = assertThrows(FileOperationException.class, () -> files.loadTeams(missing));

        assertTrue(ex.getMessage().contains("does-not-exist.csv"));
        assertInstanceOf(IOException.class, ex.getCause());
    }

    @Test
    void loadTeamsFromHeaderOnlyFileReturnsEmptyList() throws Exception {
        String path = write("teams.csv", TEAM_HEADER);

        assertTrue(files.loadTeams(path).isEmpty());
        assertTrue(files.getLoadErrors().isEmpty());
    }


    // loadIncidents

    @Test
    void loadIncidentsParsesAValidFileAndRestoresSavedState() throws Exception {
        String path = write("incidents.csv", INCIDENT_HEADER,
                "INC-0001,bird,2,INJURED,Galle Road,yes,climbing equipment;net,0771234567,87,CRITICAL,ASSIGNED,t001",
                "INC-0002,mammal,1,TRAPPED,Canal Bank,no,,0712345678,50,MEDIUM,PENDING_ASSIGNMENT,");

        List<RescueIncident> incidents = files.loadIncidents(path);

        assertEquals(2, incidents.size());
        assertTrue(files.getLoadErrors().isEmpty());

        RescueIncident first = incidents.get(0);
        assertEquals("INC-0001", first.getIncidentId());
        assertEquals("BIRD", first.getAnimal().getCategory());
        assertEquals(2, first.getAnimal().getCount());
        assertEquals(Condition.INJURED, first.getCondition());
        assertEquals("Galle Road", first.getLocation());
        assertTrue(first.isImmediateDanger());
        assertEquals(2, first.getSpecialRequirements().size());
        assertTrue(first.getSpecialRequirements().contains(new Equipment("climbing equipment")));
        assertTrue(first.getSpecialRequirements().contains(new Equipment("net")));
        assertEquals("0771234567", first.getReporterContact());
        assertEquals(87, first.getPriorityScore());
        assertEquals(PriorityLevel.CRITICAL, first.getPriorityLevel());
        assertEquals(IncidentStatus.ASSIGNED, first.getStatus());
        assertEquals("T001", first.getAssignedTeamId());

        RescueIncident second = incidents.get(1);
        assertFalse(second.isImmediateDanger());
        assertTrue(second.getSpecialRequirements().isEmpty());
        assertEquals(IncidentStatus.PENDING_ASSIGNMENT, second.getStatus());
        assertEquals("", second.getAssignedTeamId());
    }

    @Test
    void loadIncidentsAcceptsTrueAndFalseAsYesNo() throws Exception {
        String path = write("incidents.csv", INCIDENT_HEADER,
                "INC-0001,bird,1,INJURED,Park,TRUE,,0771,50,MEDIUM,PENDING_ASSIGNMENT,",
                "INC-0002,bird,1,INJURED,Park,false,,0771,50,MEDIUM,PENDING_ASSIGNMENT,");

        List<RescueIncident> incidents = files.loadIncidents(path);

        assertTrue(incidents.get(0).isImmediateDanger());
        assertFalse(incidents.get(1).isImmediateDanger());
    }

    @Test
    void loadIncidentsSkipsInvalidLinesAndRecordsAnErrorForEach() throws Exception {
        String path = write("incidents.csv", INCIDENT_HEADER,                                         // line 1
                "INC-0001,bird,1,INJURED,Park,no,,0771,50,MEDIUM,PENDING_ASSIGNMENT,",               // 2 valid
                "INC-0002,fish,1,INJURED,Park,no,,0771,50,MEDIUM,PENDING_ASSIGNMENT,",               // 3 invalid animal
                "INC-0003,bird,1,INJURED,,no,,0771,50,MEDIUM,PENDING_ASSIGNMENT,",                   // 4 missing location
                "INC-0004,bird,1,INJURED,Park,maybe,,0771,50,MEDIUM,PENDING_ASSIGNMENT,",            // 5 bad yes/no
                "INC-0005,bird,1,SICK,Park,no,,0771,50,MEDIUM,PENDING_ASSIGNMENT,",                  // 6 bad condition
                "INC-0006,bird,x,INJURED,Park,no,,0771,50,MEDIUM,PENDING_ASSIGNMENT,",               // 7 count not a number
                "INC-0007,bird,1,INJURED,Park,no,,0771,high,MEDIUM,PENDING_ASSIGNMENT,",             // 8 score not a number
                "INC-0008,bird,1,INJURED,Park,no,,0771,50,URGENT,PENDING_ASSIGNMENT,",               // 9 bad priority level
                "INC-0009,bird,1,INJURED,Park,no,,0771,50,MEDIUM,DONE,",                             // 10 bad status
                "INC-0010,bird,1",                                                                   // 11 too few fields
                "",                                                                                  // 12 blank (ignored)
                "INC-0011,reptile,1,DISPLACED,Garden,no,,0771,20,LOW,PENDING_ASSIGNMENT,");          // 13 valid

        List<RescueIncident> incidents = files.loadIncidents(path);

        assertEquals(List.of("INC-0001", "INC-0011"),
                incidents.stream().map(RescueIncident::getIncidentId).toList());

        List<String> errors = files.getLoadErrors();
        assertEquals(9, errors.size());
        assertTrue(errors.get(0).contains("line 3"));
        assertTrue(errors.get(0).toLowerCase().contains("animal"));
        assertTrue(errors.get(1).contains("line 4"));
        assertTrue(errors.get(1).toLowerCase().contains("location"));
        assertTrue(errors.get(2).contains("line 5"));
        assertTrue(errors.get(8).contains("line 11"));
        assertTrue(errors.get(8).contains("Expected 12 fields"));
    }

    @Test
    void loadIncidentsThrowsFileOperationExceptionWhenFileDoesNotExist() {
        String missing = tempDir.resolve("nope.csv").toString();

        assertThrows(FileOperationException.class, () -> files.loadIncidents(missing));
    }

    @Test
    void loadErrorsAreResetOnEachLoadAndGetterReturnsACopy() throws Exception {
        String bad = write("bad.csv", INCIDENT_HEADER, "INC-0010,bird,1");
        String good = write("good.csv", INCIDENT_HEADER,
                "INC-0001,bird,1,INJURED,Park,no,,0771,50,MEDIUM,PENDING_ASSIGNMENT,");

        files.loadIncidents(bad);
        List<String> errors = files.getLoadErrors();
        assertEquals(1, errors.size());

        errors.clear();                                       // changing the copy...
        assertEquals(1, files.getLoadErrors().size());        // ...does not change the manager's list

        files.loadIncidents(good);
        assertTrue(files.getLoadErrors().isEmpty());          // cleared by the next load
    }


    // saveIncidents

    @Test
    void saveIncidentsWritesHeaderAndOneLinePerIncident() throws Exception {
        RescueIncident incident = TestFixtures.incident(
                "INC-0001", "bird", 2, Condition.INJURED, "Galle Road", true, "net", "ladder");
        incident.restoreState(87, PriorityLevel.CRITICAL, IncidentStatus.ASSIGNED, "T001");
        Path out = tempDir.resolve("out-incidents.csv");

        files.saveIncidents(out.toString(), List.of(incident));

        List<String> lines = Files.readAllLines(out);
        assertEquals(2, lines.size());
        assertEquals(INCIDENT_HEADER, lines.get(0));
        assertEquals("INC-0001,bird,2,INJURED,Galle Road,yes,net;ladder,0771234567,87,CRITICAL,ASSIGNED,T001",
                lines.get(1));
    }

    @Test
    void savedIncidentsCanBeLoadedBackUnchanged() throws Exception {
        RescueIncident a = TestFixtures.incident(
                "INC-0001", "reptile", 3, Condition.TRAPPED, "Kotte Highway Culvert", false, "catch pole");
        a.restoreState(50, PriorityLevel.MEDIUM, IncidentStatus.PENDING_ASSIGNMENT, "");
        RescueIncident b = TestFixtures.incident(
                "INC-0002", "mammal", 1, Condition.INJURED, "Nugegoda Junction", true);
        b.restoreState(82, PriorityLevel.CRITICAL, IncidentStatus.COMPLETED, "T005");
        String path = tempDir.resolve("round-trip.csv").toString();

        files.saveIncidents(path, List.of(a, b));
        List<RescueIncident> loaded = files.loadIncidents(path);

        assertEquals(2, loaded.size());
        assertTrue(files.getLoadErrors().isEmpty());
        for (int i = 0; i < loaded.size(); i++) {
            RescueIncident original = List.of(a, b).get(i);
            RescueIncident copy = loaded.get(i);
            assertEquals(original.getIncidentId(), copy.getIncidentId());
            assertEquals(original.getAnimal().getCategory(), copy.getAnimal().getCategory());
            assertEquals(original.getAnimal().getCount(), copy.getAnimal().getCount());
            assertEquals(original.getCondition(), copy.getCondition());
            assertEquals(original.getLocation(), copy.getLocation());
            assertEquals(original.isImmediateDanger(), copy.isImmediateDanger());
            assertEquals(original.getSpecialRequirements(), copy.getSpecialRequirements());
            assertEquals(original.getReporterContact(), copy.getReporterContact());
            assertEquals(original.getPriorityScore(), copy.getPriorityScore());
            assertEquals(original.getPriorityLevel(), copy.getPriorityLevel());
            assertEquals(original.getStatus(), copy.getStatus());
            assertEquals(original.getAssignedTeamId(), copy.getAssignedTeamId());
        }
    }

    @Test
    void saveIncidentsReplacesCommasInTextFieldsSoTheCsvStaysValid() throws Exception {
        RescueIncident incident = new RescueIncident("INC-0001", Animal.create("bird", 1),
                Condition.INJURED, "Galle Road, Colombo 03", false, new ArrayList<>(), "077,1234567");
        String path = tempDir.resolve("commas.csv").toString();

        files.saveIncidents(path, List.of(incident));
        List<RescueIncident> loaded = files.loadIncidents(path);

        assertEquals(1, loaded.size());
        assertTrue(files.getLoadErrors().isEmpty());
        assertFalse(loaded.get(0).getLocation().contains(","));
        assertTrue(loaded.get(0).getLocation().startsWith("Galle Road"));
        assertFalse(loaded.get(0).getReporterContact().contains(","));
    }

    @Test
    void saveIncidentsCreatesMissingParentDirectories() throws Exception {
        Path out = tempDir.resolve("nested").resolve("deeper").resolve("incidents.csv");

        files.saveIncidents(out.toString(), List.of());

        assertTrue(Files.exists(out));
        assertEquals(List.of(INCIDENT_HEADER), Files.readAllLines(out));
    }

    @Test
    void saveThrowsFileOperationExceptionWhenThePathCannotBeWritten() throws Exception {
        Path blocker = tempDir.resolve("blocker");
        Files.writeString(blocker, "I am a file, not a directory");
        String impossible = blocker.resolve("out.csv").toString();      // parent is a regular file

        FileOperationException ex = assertThrows(FileOperationException.class,
                () -> files.saveIncidents(impossible, List.of()));

        assertTrue(ex.getMessage().contains("Cannot write file"));
        assertNotNull(ex.getCause());
        assertThrows(FileOperationException.class, () -> files.saveTeams(impossible, List.of()));
        assertThrows(FileOperationException.class, () -> files.generateReport(impossible, List.of()));
    }

    // saveTeams

    @Test
    void savedTeamsCanBeLoadedBackUnchanged() throws Exception {
        RescueTeam t1 = TestFixtures.team("T001", TeamStatus.AVAILABLE, 2,
                "BIRD;REPTILE", "bird-handling;first-aid", "net;animal carrier");
        RescueTeam t2 = TestFixtures.team("T002", TeamStatus.UNAVAILABLE, 4,
                "MAMMAL", "mammal-handling", "");
        String path = tempDir.resolve("teams-out.csv").toString();

        files.saveTeams(path, List.of(t1, t2));
        List<RescueTeam> loaded = files.loadTeams(path);

        assertEquals(2, loaded.size());
        assertTrue(files.getLoadErrors().isEmpty());
        List<RescueTeam> originals = List.of(t1, t2);
        for (int i = 0; i < loaded.size(); i++) {
            RescueTeam original = originals.get(i);
            RescueTeam copy = loaded.get(i);
            assertEquals(original.getTeamId(), copy.getTeamId());
            assertEquals(original.getMembers(), copy.getMembers());
            assertEquals(original.getAnimalCategories(), copy.getAnimalCategories());
            assertEquals(original.getSkills(), copy.getSkills());
            assertEquals(original.getEquipment(), copy.getEquipment());
            assertEquals(original.getStatus(), copy.getStatus());
            assertEquals(original.getMaxIncidents(), copy.getMaxIncidents());
        }
    }

    @Test
    void saveTeamsWritesHeaderAndStatusName() throws Exception {
        RescueTeam team = TestFixtures.team("T001", TeamStatus.AVAILABLE, 1, "BIRD", "first-aid", "net");
        team.assignIncident();                                   // becomes ASSIGNED (full)
        Path out = tempDir.resolve("teams-status.csv");

        files.saveTeams(out.toString(), List.of(team));

        List<String> lines = Files.readAllLines(out);
        assertEquals(TEAM_HEADER, lines.get(0));
        assertTrue(lines.get(1).startsWith("T001,Alice;Bob,BIRD,first-aid,net,ASSIGNED,1"));
    }

    // generateReport

    @Test
    void generateReportGroupsIncidentsByStatusAndSortsByPriority() throws Exception {
        RescueIncident completed = TestFixtures.incident(
                "INC-0001", "bird", 1, Condition.INJURED, "Park", false);
        completed.restoreState(40, PriorityLevel.MEDIUM, IncidentStatus.COMPLETED, "T001");

        RescueIncident assigned = TestFixtures.incident(
                "INC-0002", "mammal", 1, Condition.TRAPPED, "Canal", false);
        assigned.restoreState(60, PriorityLevel.HIGH, IncidentStatus.ASSIGNED, "T002");

        RescueIncident pendingLow = TestFixtures.incident(
                "INC-0003", "reptile", 1, Condition.DISPLACED, "Garden", false);
        pendingLow.restoreState(20, PriorityLevel.LOW, IncidentStatus.PENDING_ASSIGNMENT, "");

        RescueIncident pendingCritical = TestFixtures.incident(
                "INC-0004", "mammal", 3, Condition.INJURED, "Highway", true);
        pendingCritical.restoreState(90, PriorityLevel.CRITICAL, IncidentStatus.PENDING_ASSIGNMENT, "");

        Path out = tempDir.resolve("report.txt");
        files.generateReport(out.toString(), List.of(pendingLow, completed, pendingCritical, assigned));

        String report = Files.readString(out);
        assertTrue(report.startsWith("URBAN WILDLIFE RESCUE REPORT"));
        assertTrue(report.contains("Generated: "));
        assertTrue(report.contains("COMPLETED INCIDENTS (1)"));
        assertTrue(report.contains("ASSIGNED / IN PROGRESS (1)"));
        assertTrue(report.contains("PENDING ASSIGNMENT (2)"));

        // sections appear in this order
        int completedPos = report.indexOf("COMPLETED INCIDENTS");
        int assignedPos = report.indexOf("ASSIGNED / IN PROGRESS");
        int pendingPos = report.indexOf("PENDING ASSIGNMENT");
        assertTrue(completedPos < assignedPos && assignedPos < pendingPos);

        // each incident is listed in its own section
        assertTrue(report.indexOf("INC-0001") > completedPos && report.indexOf("INC-0001") < assignedPos);
        assertTrue(report.indexOf("INC-0002") > assignedPos && report.indexOf("INC-0002") < pendingPos);
        assertTrue(report.indexOf("INC-0004") > pendingPos);
        assertTrue(report.indexOf("INC-0003") > pendingPos);

        // inside "pending" critical comes before low
        assertTrue(report.indexOf("INC-0004") < report.indexOf("INC-0003"));
    }

    @Test
    void generateReportShowsNoneForEmptySections() throws Exception {
        Path out = tempDir.resolve("empty-report.txt");

        files.generateReport(out.toString(), List.of());

        String report = Files.readString(out);
        assertTrue(report.contains("COMPLETED INCIDENTS (0)"));
        assertTrue(report.contains("ASSIGNED / IN PROGRESS (0)"));
        assertTrue(report.contains("PENDING ASSIGNMENT (0)"));
        assertEquals(3, report.lines().filter(l -> l.equals("  none")).count());
    }
}
