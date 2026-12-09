package WildLifeRescue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class RescueReportGenerator {

    public String generate(List<RescueIncident> incidents) {

        List<RescueIncident> completed = new ArrayList<>();
        List<RescueIncident> pending = new ArrayList<>();
        List<RescueIncident> assigned = new ArrayList<>();
        List<RescueIncident> inProgress = new ArrayList<>();

        for (RescueIncident incident : incidents) {

            switch (incident.getStatus()) {

                case Resolved:
                    completed.add(incident);
                    break;

                case Pending:
                    pending.add(incident);
                    break;

                case Assigned:
                    assigned.add(incident);
                    break;

                case InProgress:
                    inProgress.add(incident);
                    break;
            }
        }

        StringBuilder report = new StringBuilder();

        report.append("=== WILDLIFE RESCUE REPORT ===\n");

        report.append("Total incidents: ").append(incidents.size()).append("\n");

        report.append("Completed: ").append(completed.size()).append("\n");

        report.append("Pending assignment: ").append(pending.size()).append("\n");

        report.append("Assigned: ").append(assigned.size()).append("\n");

        report.append("In progress: ").append(inProgress.size()).append("\n");

        report.append("Active rescues: ").append(assigned.size() + inProgress.size()).append("\n");

        report.append("Outstanding rescues: ").append(incidents.size() - completed.size()).append("\n");

        appendSection(report, "COMPLETED RESCUES", completed);

        appendSection(report, "PENDING ASSIGNMENT", pending);

        appendSection(report, "ASSIGNED RESCUES", assigned);

        appendSection(report, "RESCUES IN PROGRESS", inProgress);

        return report.toString();
    }

    private void appendSection(StringBuilder report, String heading, List<RescueIncident> incidents) {

        report.append("\n--- ").append(heading).append(" ---\n");

        if (incidents.isEmpty()) {
            report.append("No incidents.\n");
            return;
        }

        for (RescueIncident incident : incidents) {

            String teamId = incident.getAssignedTeam() == null ? "None" : incident.getAssignedTeam().getTeamID();

            report.append(incident.getIncidentId())
                    .append(" | ")
                    .append(incident.getAnimal().getAnimalType())
                    .append(" | ")
                    .append(incident.getLocation())
                    .append(" | ")
                    .append(incident.getPriorityLevel())
                    .append(" (")
                    .append(incident.getPriorityScore())
                    .append(") | ")
                    .append(incident.getStatus())
                    .append(" | Team: ")
                    .append(teamId)
                    .append("\n");
        }
    }

    public Path saveReport(String report, Path directory) throws IOException {

        Files.createDirectories(directory);
        Path file = Files.createTempFile(directory, "rescue-report-", ".txt");

        try {
            Files.writeString(file, report);

        } catch (IOException e) {

            try {
                Files.deleteIfExists(file);

            } catch (IOException cleanup) {
                e.addSuppressed(cleanup);
            }
            throw e;
        }

        return file;
    }
}
