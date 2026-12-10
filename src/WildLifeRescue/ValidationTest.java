package WildLifeRescue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ValidationTest {
    private static int passed = 0;

    public static void main(String[] args) throws IOException {
        expect("Blank equipment", IllegalArgumentException.class,
                () -> new Equipment("   "));
        expect("Missing contact", IllegalArgumentException.class,
                () -> new Reporter(" "));
        expect("Invalid contact line break", IllegalArgumentException.class,
                () -> new Reporter("test\n@example.com"));
        expect("Invalid animal category", IllegalArgumentException.class,
                () -> team("RT001", List.of("Fish"), "Ladder", TeamStatus.Available));
        expect("Duplicate category", IllegalArgumentException.class,
                () -> team("RT001", List.of("Bird", "bird"), "Ladder", TeamStatus.Available));
        expect("Invalid location", IllegalArgumentException.class,
                () -> incident(" ", 2, 3, List.of("Climbing")));
        expect("Zero animals", IllegalArgumentException.class,
                () -> incident("Colombo", 0, 3, List.of("Climbing")));
        expect("Invalid risk", IllegalArgumentException.class,
                () -> incident("Colombo", 2, 4, List.of("Climbing")));
        expect("Invalid list delimiter", IllegalArgumentException.class,
                () -> incident("Colombo", 2, 3, List.of("Climbing|First Aid")));
        expect("Invalid priority", IllegalArgumentException.class,
                () -> new PriorityCalculator().classifyPriority(22));
        expect("Inconsistent priority", IllegalArgumentException.class,
                () -> incident("Colombo", 2, 3, List.of("Climbing")).setPriority(18, PriorityLevel.Low));

        IncidentManager manager = new IncidentManager();
        manager.registerRescueTeam(team("RT001", List.of("bird"), "Ladder", TeamStatus.Available));
        manager.registerRescueTeam(team("RT002", List.of("Bird"), "Net", TeamStatus.Available));
        manager.registerRescueTeam(team("RT003", List.of("Bird"), "Ladder", TeamStatus.Unavailable));
        expect("Duplicate team ID", IllegalArgumentException.class,
                () -> manager.registerRescueTeam(team("rt001", List.of("Bird"), "Ladder", TeamStatus.Available)));
        String id = manager.reportIncident(incident("Colombo", 2, 3, List.of("Climbing")));
        expect("Missing incident", IllegalArgumentException.class,
                () -> manager.viewIncident("INC999"));
        expect("Missing equipment", IllegalStateException.class,
                () -> manager.assignRescueTeam(id, "RT002"));
        expect("Unavailable team", IllegalStateException.class,
                () -> manager.assignRescueTeam(id, "RT003"));
        expect("Invalid status transition", IllegalStateException.class,
                () -> manager.updateIncidentStatus(id, IncidentStatus.Resolved));
        check(manager.viewIncident(id).getStatus() == IncidentStatus.Pending, "Rejected updates changed status");
        check(manager.findRescueTeam("RT002").getCurrentWorkLoad() == 0, "Rejected assignment changed workload");
        manager.assignRescueTeam(id, "RT001");
        check(manager.findRescueTeam("RT001").getCurrentWorkLoad() == 1, "Valid assignment failed");
        System.out.println("PASS: Valid assignment and unchanged rejected records");
        passed++;

        Path folder = Files.createTempDirectory("wildlife-validation-");
        FileManager files = new FileManager(folder.resolve("teams.csv").toString());
        files.saveTeams(manager.viewRescueTeams());
        files.saveIncidents(manager.viewIncidents());
        Path teamPath = folder.resolve("teams.csv");
        String csv = Files.readString(teamPath);
        Files.writeString(teamPath, csv.replace("\"Ladder\"", "\"Net\""));
        List<RescueTeam> freshTeams = files.loadTeams();
        expect("Invalid saved assignment", IOException.class,
                () -> files.loadIncidents(freshTeams));
        check(freshTeams.get(0).getCurrentWorkLoad() == 0, "Invalid file changed workload");
        System.out.println("PASS: Invalid CSV left workload unchanged");
        passed++;
        System.out.println("Passed: " + passed);
    }

    private static RescueTeam team(String id, List<String> categories,
                                   String equipment, TeamStatus status) {
        return new RescueTeam(id, List.of("Test Member"), categories,
                List.of(new Equipment(equipment)), "Colombo", status, 2,
                List.of("Climbing"));
    }

    private static RescueIncident incident(String location, int count,
                                           int risk, List<String> skills) {
        return new RescueIncident(new Bird(AnimalCondition.INJURED),
                new Reporter("reporter@example.com"), location, count,
                true, risk, skills, List.of("Ladder"));
    }

    @FunctionalInterface
    private interface TestAction {
        void run() throws IOException;
    }

    private static void expect(String name, Class<? extends Exception> type,
                               TestAction action) {
        try {
            action.run();
        } catch (Exception e) {
            if (!type.isInstance(e)) {
                throw new AssertionError("Unexpected exception: " + name, e);
            }
            System.out.println("PASS: " + name + " - " + e.getMessage());
            passed++;
            return;
        }
        throw new AssertionError("Expected exception: " + name);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
