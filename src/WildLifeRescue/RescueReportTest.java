package WildLifeRescue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class RescueReportTest {

    public static void main(String[] args) throws IOException {
        IncidentManager manager = new IncidentManager();
        RescueCoordinator coordinator = new RescueCoordinator("RC001", "Kamal", manager);
        check(coordinator.previewRescueReport().contains("Total incidents: 0"), "Empty report");

        RescueTeam team = new RescueTeam(
                "RT001", List.of("Test Member"), List.of("Bird"),
                List.of(new Equipment("Ladder")), "Colombo",
                TeamStatus.Available, 2, List.of("Climbing"));
        coordinator.registerRescueTeam(team);

        String completed = coordinator.reportIncident(createIncident(true));
        coordinator.assignRescueTeam(completed, "RT001");
        coordinator.updateIncidentStatus(completed, IncidentStatus.InProgress);
        coordinator.updateIncidentStatus(completed, IncidentStatus.Resolved);

        String assigned = coordinator.reportIncident(createIncident(true));
        coordinator.assignRescueTeam(assigned, "RT001");

        String active = coordinator.reportIncident(createIncident(true));
        coordinator.assignRescueTeam(active, "RT001");
        coordinator.updateIncidentStatus(active, IncidentStatus.InProgress);

        String low = coordinator.reportIncident(createIncident(false));
        String critical = coordinator.reportIncident(createIncident(true));

        String report = coordinator.previewRescueReport();
        System.out.println(report);
        check(report.contains("Total incidents: 5"), "Total count");
        check(report.contains("Completed: 1"), "Completed count");
        check(report.contains("Pending assignment: 2"), "Pending count");
        check(report.contains("Assigned: 1"), "Assigned count");
        check(report.contains("In progress: 1"), "In-progress count");
        check(report.contains("Active rescues: 2"), "Active count");
        check(report.contains("Outstanding rescues: 4"), "Outstanding count");
        check(report.indexOf(critical) < report.indexOf(low), "Priority order");
        check(report.contains("Resolved | Team: RT001"), "Historical team");
        check(team.getCurrentWorkLoad() == 2, "Unchanged workload");

        Path folder = Files.createTempDirectory("wildlife-report-test-");
        Path saved = coordinator.generateRescueReport(folder);
        check(Files.readString(saved).equals(report), "Report file content");
        Path second = coordinator.generateRescueReport(folder);
        check(!saved.equals(second), "Unique report filename");
        check(Files.exists(saved), "Previous report preserved");

        try {
            coordinator.generateRescueReport(saved);
            throw new AssertionError("Invalid directory accepted");
        } catch (IOException expected) {
            System.out.println("Invalid report directory rejected.");
        }
        System.out.println("Saved report: " + saved.toAbsolutePath());
        System.out.println("All report tests passed.");
    }

    private static RescueIncident createIncident(boolean urgent) {
        return new RescueIncident(
                new Bird(urgent ? AnimalCondition.INJURED : AnimalCondition.ABANDONED),
                new Reporter("reporter@example.com"), "Colombo", urgent ? 2 : 1,
                urgent, urgent ? 3 : 0, List.of("Climbing"), List.of("Ladder"));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
