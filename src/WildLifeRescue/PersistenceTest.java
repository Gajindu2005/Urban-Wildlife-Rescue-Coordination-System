package WildLifeRescue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class PersistenceTest {
    public static void main(String[] args) throws IOException {
        Path folder = Files.createTempDirectory("wildlife-persistence-");
        FileManager files = new FileManager(folder.resolve("teams.csv").toString(),
                folder.resolve("incidents.csv").toString());

        IncidentManager first = new IncidentManager(files);
        first.registerRescueTeam(new RescueTeam("RT001", List.of("Test Member"),
                List.of("Bird"), List.of(new Equipment("Ladder")), "Colombo",
                TeamStatus.Available, 2, List.of("Climbing")));
        String id = first.reportIncident(createIncident());
        first.assignRescueTeam(id, "RT001");
        first.updateTeamIncidentStatus("RT001", id, IncidentStatus.InProgress);
        System.out.println("Before restart: " + id + " | " + first.viewIncident(id).getStatus());

        // Simulate restarting by creating a fresh manager.
        // Stop using the old manager after this point.
        IncidentManager second = new IncidentManager(files);
        RescueTeam restored = second.findRescueTeam("RT001");
        check(second.viewRescueTeams().size() == 1, "Team not restored");
        check(second.viewIncidents().size() == 1, "Incident not restored");
        check(second.viewIncident(id).getAssignedTeam() == restored, "Wrong team reference");
        check(second.viewIncident(id).getStatus() == IncidentStatus.InProgress, "Wrong status");
        check(restored.getCurrentWorkLoad() == 1, "Wrong workload");
        System.out.println("After restart: " + id + " | " + second.viewIncident(id).getStatus());
        System.out.println("Restored workload: " + restored.getCurrentWorkLoad());
        String next = second.reportIncident(createIncident());
        check(next.equals("INC002"), "Wrong next incident ID");
        System.out.println("Next incident ID: " + next);
        second.updateIncidentStatus(id, IncidentStatus.Resolved);

        IncidentManager third = new IncidentManager(files);
        check(third.viewIncident(id).getStatus() == IncidentStatus.Resolved, "Resolution not saved");
        check(third.findRescueTeam("RT001").getCurrentWorkLoad() == 0, "Wrong final workload");
        check(third.viewIncidents().size() == 2, "Missing new incident");
        System.out.println("After second restart: " + third.viewIncident(id).getStatus());
        System.out.println("Final workload: " + third.findRescueTeam("RT001").getCurrentWorkLoad());
        System.out.println("Total incidents: " + third.viewIncidents().size());
        System.out.println("CSV folder: " + folder);
        System.out.println("Persistence test passed.");
        testWriteFailure();
    }

    // Simulate a write failure without touching real data.
    private static void testWriteFailure() throws IOException {
        Path folder = Files.createTempDirectory("wildlife-failure-");
        Path incidentPath = folder.resolve("incidents.csv");
        FileManager files = new FileManager(folder.resolve("teams.csv").toString(),
                incidentPath.toString());
        IncidentManager manager = new IncidentManager(files);

        // Prevent a CSV file from replacing this non-empty directory.
        Files.createDirectory(incidentPath);
        Path blocker = Files.writeString(incidentPath.resolve("blocker.txt"), "test");
        try {
            manager.reportIncident(createIncident());
            throw new AssertionError("Expected a write failure");
        } catch (IllegalStateException expected) {
            check(manager.viewIncidents().size() == 1, "Unsaved record lost");
            System.out.println("Write failure detected; record retained in memory.");
        }
        try {
            manager.reportIncident(createIncident());
            throw new AssertionError("Expected unsaved changes to block another update");
        } catch (IllegalStateException expected) {
            check(manager.viewIncidents().size() == 1, "Unexpected second record");
        }

        // Remove the artificial obstruction and retry the failed save.
        Files.delete(blocker);
        Files.delete(incidentPath);
        manager.saveData();
        IncidentManager restarted = new IncidentManager(files);
        check(restarted.viewIncidents().size() == 1, "Retry did not save record");
        check(restarted.reportIncident(createIncident()).equals("INC002"), "Wrong ID after retry");
        System.out.println("Save retry test passed.");
    }

    private static RescueIncident createIncident() {
        return new RescueIncident(new Bird(AnimalCondition.INJURED),
                new Reporter("reporter@example.com"), "Colombo", 2, true, 3,
                List.of("Climbing"), List.of("Ladder"));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
