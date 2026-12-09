package WildLifeRescue;

import java.util.List;
import java.io.IOException;
import java.nio.file.Path;

public class RescueCoordinator {

    private final String coordinatorId;
    private final String name;
    private final IncidentManager manager;

    public RescueCoordinator(String coordinatorId, String name, IncidentManager manager) {

        if (coordinatorId == null || coordinatorId.trim().isEmpty()) {
            throw new IllegalArgumentException("Coordinator ID is required.");
        }

        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Coordinator name is required.");
        }

        if (manager == null) {
            throw new IllegalArgumentException("Incident manager is required.");
        }

        this.coordinatorId = coordinatorId.trim();
        this.name = name.trim();
        this.manager = manager;
    }

    public String reportIncident(RescueIncident incident) {
        return manager.reportIncident(incident);
    }

    public RescueIncident viewIncident(String incidentId) {
        return manager.viewIncident(incidentId);
    }

    public List<RescueIncident> viewIncidents() {
        return manager.viewIncidents();
    }

    public void registerRescueTeam(RescueTeam team) {
        manager.registerRescueTeam(team);
    }

    public List<RescueTeam> viewRescueTeams() {
        return manager.viewRescueTeams();
    }

    public List<RescueTeam> searchAvailableTeams(String incidentId) {
        return manager.searchAvailableTeams(incidentId);
    }

    public void assignRescueTeam(String incidentId, String teamId) {
        manager.assignRescueTeam(incidentId, teamId);
    }

    public void updateIncidentStatus(String incidentId, IncidentStatus newStatus) {
        manager.updateIncidentStatus(incidentId, newStatus);
    }

    public String getCoordinatorId() {
        return coordinatorId;
    }

    public String getName() {
        return name;
    }

    public String previewRescueReport() {

        return manager.generateRescueReport();
    }

    public Path generateRescueReport(Path directory) throws IOException {

        RescueReportGenerator generator = new RescueReportGenerator();

        return generator.saveReport(manager.generateRescueReport(), directory);
    }
}
