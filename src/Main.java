import Exceptions.DuplicateIncidentException;
import Exceptions.FileOperationException;
import Exceptions.InvalidTeamException;
import Exceptions.RescueException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;

public class Main {
    private static final String TEAMS_FILE = "data/teams.csv";
    private static final String INCIDENTS_FILE = "data/incidents.csv";
    private static final String REPORT_FILE = "data/report.txt";

    private static final Scanner in = new Scanner(System.in);
    private static final IncidentManager manager = new IncidentManager();
    private static final FileManager files = new FileManager();
    private static final RescueCoordinator coordinator = new RescueCoordinator("C001", "Coordinator");

    public static void main(String[] args) {
        loadData();
        boolean running = true;
        while (running) {
            printMenu();
            String choice = in.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> reportIncident();
                    case "2" -> viewIncidents();
                    case "3" -> registerTeam();
                    case "4" -> assignTeam();
                    case "5" -> completeIncident();
                    case "6" -> generateReport();
                    case "7" -> runConcurrencyDemo();
                    case "0" -> running = false;
                    default -> System.out.println("Invalid option, please choose 0-7.");
                }
            } catch (RescueException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        saveData();
        System.out.println("Data saved. Goodbye.");
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("=== Urban Wildlife Rescue Coordination System ===");
        System.out.println("1. Report incident");
        System.out.println("2. View incidents (by priority)");
        System.out.println("3. Register rescue team");
        System.out.println("4. Search teams and assign");
        System.out.println("5. Update incident status (complete)");
        System.out.println("6. Generate rescue report");
        System.out.println("7. Run concurrency demo");
        System.out.println("0. Save and exit");
        System.out.print("Choose: ");
    }

    // main menu

    private static void reportIncident() throws RescueException {
        String type = ask("Animal type (bird/reptile/mammal): ");
        int count = askInt("Number of animals: ", 1, 1000);
        Condition condition = askCondition();
        String location = ask("Approximate location: ");
        boolean danger = askYesNo("Immediate danger (yes/no): ");
        List<String> requirements = splitInput(ask("Special requirements (comma separated, blank for none): "));
        String contact = ask("contact details of the reporter: ");

        RescueIncident incident = manager.reportIncident(
                new ReportRequest(type, count, condition, location, danger, requirements, contact));
        System.out.println("Incident has been reported: " + incident);
        saveData();
    }

    private static void viewIncidents() {
        List<RescueIncident> list = manager.getIncidentsByPriority();
        if (list.isEmpty()) {
            System.out.println("No incidents recorded.");
            return;
        }
        list.forEach(i -> System.out.println(i));
    }

    private static void registerTeam() throws RescueException {
        String id = ask("Team ID: ");
        List<String> members = splitInput(ask("Members (comma separated): "));
        Set<String> categories = new HashSet<>(splitInput(ask("Animal categories (bird, reptile, mammal): ")));
        Set<String> skills = new HashSet<>(splitInput(ask("Skills (e.g. bird-handling, first-aid): ")));
        Set<Equipment> equipment = new HashSet<>();
        for (String item : splitInput(ask("Equipment (comma separated): "))) {
            equipment.add(new Equipment(item));
        }
        int max = askInt("Maximum simultaneous incidents: ", 1, 20);
        manager.registerTeam(new RescueTeam(id, members, categories, skills, equipment, TeamStatus.AVAILABLE, max));
        System.out.println("Team has been registered.");
        saveData();
    }

    private static void assignTeam() throws RescueException {
        String incidentId = ask("Incident ID: ");
        List<RescueTeam> suitable = coordinator.viewSuitableTeams(manager, incidentId);
        if (suitable.isEmpty()) {
            System.out.println("No suitable team available. Incident remains PENDING_ASSIGNMENT.");
            return;
        }
        System.out.println("Suitable teams (least busy first):");
        suitable.forEach(t -> System.out.println("  " + t));
        String teamId = ask("Team ID to assign: ");
        coordinator.assignTeam(manager, incidentId, teamId);
        System.out.println("Team assigned.");
        saveData();
    }

    private static void completeIncident() throws RescueException {
        coordinator.completeIncident(manager, ask("Incident ID to mark completed: "));
        System.out.println("Incident marked COMPLETED.");
        saveData();
    }

    private static void generateReport() throws RescueException {
        files.generateReport(REPORT_FILE, manager.getAllIncidents());
        System.out.println("Report written to " + REPORT_FILE);
    }

    private static void runConcurrencyDemo() throws InterruptedException {
        ConcurrentProcessor processor = new ConcurrentProcessor(manager);
        List<ReportRequest> batch = List.of(
                new ReportRequest("bird", 2, Condition.INJURED, "Main Street roof", true, List.of("climbing equipment"), "0771234567"),
                new ReportRequest("mammal", 1, Condition.TRAPPED, "Canal Road drain", false, List.of("animal carrier"), "0779876543"),
                new ReportRequest("reptile", 1, Condition.DISPLACED, "Park Lane", false, List.of(), "0711112222"),
                new ReportRequest("dragon", 1, Condition.INJURED, "Castle Hill", true, List.of(), "0700000000"));

        System.out.println("--- 1. Processing " + batch.size() + " reports concurrently ---");
        for (RescueIncident incident : processor.processReports(batch)) {
            System.out.println("  created " + incident);
        }
        System.out.println("--- 2. Recalculating all priorities concurrently ---");
        processor.recalculatePriorities();
        System.out.println("--- 3. Searching teams for pending incidents concurrently ---");
        Map<String, List<RescueTeam>> matches = processor.searchTeamsForPending();
        matches.forEach((id, teams) -> System.out.println("  " + id + " -> "
                + (teams.isEmpty() ? "no suitable team" : teams.size() + " suitable team(s)")));
    }

    // file loading / saving

    private static void loadData() {
        try {
            for (RescueTeam team : files.loadTeams(TEAMS_FILE)) {
                try {
                    manager.registerTeam(team);
                } catch (InvalidTeamException e) {
                    System.out.println("Skipped team: " + e.getMessage());
                }
            }
            files.getLoadErrors().forEach(msg -> System.out.println("Warning: " + msg));
        } catch (FileOperationException e) {
            System.out.println("Teams not loaded: " + e.getMessage());
        }
        // teams must be loaded first so ASSIGNED incidents can restore team workload
        try {
            for (RescueIncident incident : files.loadIncidents(INCIDENTS_FILE)) {
                try {
                    manager.addIncident(incident);
                } catch (DuplicateIncidentException e) {
                    System.out.println("Skipped incident: " + e.getMessage());
                }
            }
            files.getLoadErrors().forEach(msg -> System.out.println("Warning: " + msg));
        } catch (FileOperationException e) {
            System.out.println("Incidents not loaded: " + e.getMessage());
        }
    }

    private static void saveData() {
        try {
            files.saveIncidents(INCIDENTS_FILE, manager.getAllIncidents());
            files.saveTeams(TEAMS_FILE, manager.getTeams());
        } catch (FileOperationException e) {
            System.out.println("Could not save data: " + e.getMessage());
        }
    }

    //input helpers

    private static String ask(String prompt) {
        System.out.print(prompt);
        return in.nextLine().trim();
    }

    private static int askInt(String prompt, int min, int max) {
        while (true) {
            try {
                int value = Integer.parseInt(ask(prompt));
                if (value >= min && value <= max) return value;
                System.out.println("Enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("That is not a valid number.");
            }
        }
    }

    private static boolean askYesNo(String prompt) {
        while (true) {
            String text = ask(prompt).toLowerCase();
            if (text.equals("y") || text.equals("yes")) return true;
            if (text.equals("n") || text.equals("no")) return false;
            System.out.println("Please answer y or n.");
        }
    }

    private static Condition askCondition() {
        while (true) {
            String text = ask("Condition (injured/trapped/displaced/abandoned): ").toUpperCase();
            try {
                return Condition.valueOf(text);
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid condition.");
            }
        }
    }

    private static List<String> splitInput(String text) {
        List<String> out = new ArrayList<>();
        for (String part : text.split(",")) {
            if (!part.isBlank()) out.add(part.trim());
        }
        return out;
    }
}