package WildLifeRescue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

public class Menu {
    private final Scanner scanner;
    private final IncidentManager manager;
    private final RescueCoordinator coordinator;
    private final ConcurrentRescueProcessor processor;
    private boolean saveRetryNeeded;

    public Menu(Scanner scanner, IncidentManager manager,
                ConcurrentRescueProcessor processor) {
        this.scanner = scanner;
        this.manager = manager;
        this.processor = processor;
        this.coordinator = new RescueCoordinator("RC001", "Coordinator", manager);
    }

    public void run() throws InterruptedException {
        try {
            while (true) {
                System.out.println("\n---------------- MENU ----------------");
                System.out.println("1. Report an incident");
                System.out.println("2. View incident(s)");
                System.out.println("3. List pending incidents (most urgent first)");
                System.out.println("4. Register a rescue team");
                System.out.println("5. Search available teams for an incident");
                System.out.println("6. Assign a rescue team");
                System.out.println("7. Update incident status");
                System.out.println("8. Generate rescue report");
                System.out.println("9. Concurrency demo");
                System.out.println("0. Exit");
                System.out.println("--------------------------------------");

                int choice = readInt("Enter your choice: ", 0, 9);
                try {
                    switch (choice) {
                        case 1: reportOne(); break;
                        case 2: viewRecords(); break;
                        case 3: listPendingIncidents(); break;
                        case 4: registerTeam(); break;
                        case 5: searchTeams(); break;
                        case 6: assignTeam(); break;
                        case 7: chooseStatusUpdate(); break;
                        case 8: generateReport(); break;
                        case 9: concurrencyDemo(); break;
                        case 0:
                            manager.saveData();
                            System.out.println("Goodbye.");
                            return;
                    }
                } catch (IllegalArgumentException | IllegalStateException | IOException e) {
                    printError(e);
                }

                if (saveRetryNeeded) {
                    saveRetryNeeded = false;
                    if (readYesNo("Retry saving data now (y/n): ")) {
                        try {
                            retrySave();
                        } catch (IllegalStateException e) {
                            printError(e);
                            System.out.println("Fix the storage problem before retrying or exiting.");
                        }
                    }
                }
            }
        } catch (EndOfInput e) {
            System.out.println("\nInput closed. Attempting to save before exit.");
            try {
                manager.saveData();
            } catch (IllegalStateException failure) {
                System.err.println("WARNING: Unsaved data may be lost. " + failure.getMessage());
            }
        }
    }

    private void viewRecords() {
        System.out.println("1. All incidents");
        System.out.println("2. Specific incident");
        System.out.println("3. Incidents assigned to a rescue team");
        System.out.println("4. Registered rescue teams");
        System.out.println("0. Back");
        switch (readInt("Choice: ", 0, 4)) {
            case 1: displayIncidents(coordinator.viewIncidents()); break;
            case 2:
                displayIncidents(List.of(coordinator.viewIncident(readText("Incident ID: "))));
                break;
            case 3:
                displayIncidents(manager.viewTeamIncidents(readText("Team ID: ")));
                break;
            case 4: displayTeams(); break;
            case 0: break;
        }
    }

    private void listPendingIncidents() {
        List<RescueIncident> pending = new ArrayList<>();
        // viewIncidents() already returns incidents in descending priority order.
        for (RescueIncident incident : coordinator.viewIncidents()) {
            if (incident.getStatus() == IncidentStatus.Pending) {
                pending.add(incident);
            }
        }
        displayIncidents(pending);
    }

    private void chooseStatusUpdate() {
        System.out.println("1. Rescue coordinator");
        System.out.println("2. Rescue team");
        System.out.println("0. Back");
        int choice = readInt("Update as: ", 0, 2);
        if (choice == 1) {
            updateStatus(null);
        } else if (choice == 2) {
            String teamId = manager.findRescueTeam(readText("Team ID: ")).getTeamID();
            updateStatus(teamId);
        }
    }

    private void concurrencyDemo() throws InterruptedException {
        System.out.println("1. Submit multiple incident reports");
        System.out.println("2. Search teams for all pending incidents");
        System.out.println("0. Back");
        switch (readInt("Choice: ", 0, 2)) {
            case 1: reportBatch(); break;
            case 2: searchBatch(); break;
            case 0: break;
        }
    }

    private RescueIncident readIncident() {
        System.out.println("\nAnimal type: 1. Bird  2. Reptile  3. Mammal");
        int type = readInt("Animal type: ", 1, 3);
        System.out.println("Condition: 1. Injured  2. Trapped  3. Displaced  4. Abandoned");
        AnimalCondition condition = AnimalCondition.values()[readInt("Condition: ", 1, 4) - 1];
        Animal animal;
        switch (type) {
            case 1: animal = new Bird(condition); break;
            case 2: animal = new Reptile(condition); break;
            default: animal = new Mammal(condition);
        }
        Reporter reporter = new Reporter(readText("Reporter contact: "));
        String location = readText("Approximate location: ");
        int count = readInt("Number of animals: ", 1, Integer.MAX_VALUE);
        boolean danger = readYesNo("Immediate danger (y/n): ");
        int risk = readInt("Environmental risk (0-3): ", 0, 3);
        List<String> skills = readList("Required skills (| separated, blank for none): ", true);
        List<String> equipment = readList("Required equipment (| separated, blank for none): ", true);
        return new RescueIncident(animal, reporter, location, count, danger, risk, skills, equipment);
    }

    private void reportOne() throws InterruptedException {
        RescueIncident incident = readIncident();
        showReportResult(processor.submitIncident(incident), incident);
    }

    private void showReportResult(Future<String> job, RescueIncident incident)
            throws InterruptedException {
        try {
            String id = job.get();
            RescueIncident registered = manager.viewIncident(id);
            System.out.println("Incident registered: " + id + " | Priority: "
                    + registered.getPriorityLevel() + " (" + registered.getPriorityScore() + ")");
        } catch (ExecutionException e) {
            printError(e.getCause());
            if (incident.getIncidentId() != null) {
                System.out.println("Record ID: " + incident.getIncidentId()
                        + ". Do not resubmit; retry saving data.");
            }
        }
    }

    private void reportBatch() throws InterruptedException {
        int count = readInt("Number of reports (2-20): ", 2, 20);
        List<RescueIncident> requests = new ArrayList<>();
        List<Future<String>> jobs = new ArrayList<>();
        // Read all input on the main thread; workers never read Scanner.
        for (int i = 0; i < count; i++) {
            System.out.println("\nReport " + (i + 1) + " of " + count);
            requests.add(readIncident());
        }
        // Submit all tasks before waiting for any result.
        for (RescueIncident incident : requests) {
            jobs.add(processor.submitIncident(incident));
        }
        for (int i = 0; i < jobs.size(); i++) {
            System.out.println("Report " + (i + 1) + ":");
            showReportResult(jobs.get(i), requests.get(i));
        }
    }

    private void registerTeam() {
        String id = readText("Team ID: ");
        List<String> members = readList("Member names (| separated): ", false);
        List<String> categories = readList("Animal categories (Bird|Reptile|Mammal): ", false);
        List<Equipment> equipment = new ArrayList<>();
        for (String name : readList("Equipment (| separated): ", false)) {
            equipment.add(new Equipment(name));
        }
        String location = readText("Team location: ");
        int capacity = readInt("Maximum simultaneous incidents: ", 1, Integer.MAX_VALUE);
        List<String> skills = readList("Rescue skills (| separated): ", false);
        TeamStatus status = readYesNo("Team operational (y/n): ")
                ? TeamStatus.Available : TeamStatus.Unavailable;
        coordinator.registerRescueTeam(new RescueTeam(id, members, categories,
                equipment, location, status, capacity, skills));
        System.out.println("Team registered: " + id);
    }

    private void displayIncidents(List<RescueIncident> incidents) {
        if (incidents.isEmpty()) {
            System.out.println("No incidents found.");
            return;
        }
        for (RescueIncident incident : incidents) {
            RescueTeam team = incident.getAssignedTeam();
            System.out.println("\n" + incident.getIncidentId() + " | "
                    + incident.getAnimal().getAnimalType() + " | "
                    + incident.getPriorityLevel() + " (" + incident.getPriorityScore() + ") | "
                    + incident.getStatus());
            System.out.println("Condition: " + incident.getAnimal().getCondition()
                    + " | Location: " + incident.getLocation()
                    + " | Animals: " + incident.getNumberOfAnimals());
            System.out.println("Immediate danger: " + incident.isImmediateDanger()
                    + " | Environmental risk: " + incident.getEnvironmentalRisk());
            System.out.println("Skills: " + incident.getRequiredSkills()
                    + " | Equipment: " + incident.getRequiredEquipment());
            System.out.println("Reporter contact: " + incident.getReporter().getContactDetails());
            System.out.println("Assigned team: " + (team == null ? "None" : team.getTeamID()));
        }
    }

    private void displayTeams() {
        List<RescueTeam> teams = coordinator.viewRescueTeams();
        if (teams.isEmpty()) System.out.println("No rescue teams registered.");
        for (RescueTeam team : teams) {
            List<String> equipment = new ArrayList<>();
            for (Equipment item : team.getEquipments()) equipment.add(item.getEquipmentName());
            System.out.println("\n" + team.getTeamID() + " | " + team.getLocation()
                    + " | " + team.getStatus() + " | Workload: "
                    + team.getCurrentWorkLoad() + "/" + team.getMaxCapacity());
            System.out.println("Members: " + team.getTeamMembers()
                    + " | Categories: " + team.getAnimalCategories());
            System.out.println("Skills: " + team.getRescueSkills() + " | Equipment: " + equipment);
        }
    }

    private void searchTeams() throws InterruptedException {
        String id = readText("Incident ID: ");
        showSearchResult(id, processor.searchTeams(id));
    }

    private void showSearchResult(String id, Future<List<String>> job)
            throws InterruptedException {
        try {
            List<String> ids = job.get();
            System.out.println(id + " - Suitable teams: " + (ids.isEmpty() ? "None" : ids));
        } catch (ExecutionException e) {
            printError(e.getCause());
        }
    }

    private void searchBatch() throws InterruptedException {
        List<String> ids = new ArrayList<>();
        List<Future<List<String>>> jobs = new ArrayList<>();
        for (RescueIncident incident : coordinator.viewIncidents()) {
            if (incident.getStatus() == IncidentStatus.Pending) {
                ids.add(incident.getIncidentId());
                jobs.add(processor.searchTeams(incident.getIncidentId()));
            }
        }
        if (ids.isEmpty()) System.out.println("No pending incidents.");
        for (int i = 0; i < ids.size(); i++) showSearchResult(ids.get(i), jobs.get(i));
    }

    private void assignTeam() throws InterruptedException {
        String id = readText("Incident ID: ");
        String team = readText("Team ID: ");
        try {
            processor.assignTeam(id, team).get();
            System.out.println("Team assigned to " + id);
        } catch (ExecutionException e) {
            printError(e.getCause());
        }
    }

    private void updateStatus(String teamId) {
        String id = readText("Incident ID: ");
        System.out.println("1. InProgress\n2. Resolved");
        IncidentStatus status = readInt("New status: ", 1, 2) == 1
                ? IncidentStatus.InProgress : IncidentStatus.Resolved;
        if (teamId == null) coordinator.updateIncidentStatus(id, status);
        else manager.updateTeamIncidentStatus(teamId, id, status);
        System.out.println("Incident status updated: " + status);
    }

    private void generateReport() throws IOException {
        Path saved = coordinator.generateRescueReport(Path.of("reports"));
        System.out.println("Report saved to: " + saved.toAbsolutePath());
        System.out.println(java.nio.file.Files.readString(saved));
    }

    private void retrySave() {
        manager.saveData();
        System.out.println("All pending changes saved.");
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        if (!scanner.hasNextLine()) throw new EndOfInput();
        return scanner.nextLine().trim();
    }

    private String readText(String prompt) {
        while (true) {
            String text = readLine(prompt);
            if (!text.isBlank()) return text;
            System.out.println("Please enter a value.");
        }
    }

    private int readInt(String prompt, int min, int max) {
        while (true) {
            try {
                int value = Integer.parseInt(readLine(prompt));
                if (value >= min && value <= max) return value;
            } catch (NumberFormatException e) {
                // Print the same useful message and retry below.
            }
            System.out.println("Enter a whole number between " + min + " and " + max + ".");
        }
    }

    private boolean readYesNo(String prompt) {
        while (true) {
            String value = readLine(prompt);
            if (value.equalsIgnoreCase("y") || value.equalsIgnoreCase("yes")) return true;
            if (value.equalsIgnoreCase("n") || value.equalsIgnoreCase("no")) return false;
            System.out.println("Please enter y or n.");
        }
    }

    private List<String> readList(String prompt, boolean allowEmpty) {
        while (true) {
            String value = readLine(prompt);
            if (value.isEmpty() && allowEmpty) return new ArrayList<>();
            List<String> items = new ArrayList<>();
            boolean valid = true;
            for (String item : value.split("\\|", -1)) {
                if (item.isBlank()) { valid = false; break; }
                items.add(item.trim());
            }
            if (valid) return items;
            System.out.println("Enter non-empty items separated by |.");
        }
    }

    private void printError(Throwable e) {
        System.out.println("Error: " + e.getMessage());
        if (e instanceof IllegalStateException && e.getMessage() != null
                && e.getMessage().contains("saveData()")) {
            saveRetryNeeded = true;
        }
    }

    private static class EndOfInput extends RuntimeException { }
}
