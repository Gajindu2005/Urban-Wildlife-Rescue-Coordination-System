package WildLifeRescue;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class IncidentManager {

    private final List<RescueIncident> incidents;
    private final PriorityCalculator calculator;
    private int nextIncidentNumber;

    public IncidentManager() {
        incidents = new ArrayList<>();calculator = new PriorityCalculator();nextIncidentNumber = 1;
    }

    public String reportIncident(RescueIncident incident) {
        return commitIncident(incident);
    }

    private synchronized String commitIncident(RescueIncident incident) {
        validateIncident(incident);
        int score = calculator.calculateScore(incident);
        PriorityLevel level = calculator.classifyPriority(score);
        String id = generateIncidentId();
        incident.setIncidentId(id);
        incident.setPriority(score, level);
        incidents.add(incident);
        return id;
    }

    private void validateIncident(RescueIncident incident) {
        if (incident == null) {
            throw new IllegalArgumentException("Incident cannot be null.");
        }

        if (incident.getIncidentId() != null) {
            throw new IllegalStateException("Incident has already been registered or has an ID.");
        }

        if (incident.getStatus() != IncidentStatus.Pending) {
            throw new IllegalStateException("New incidents must be pending assignment.");
        }
    }

    private String generateIncidentId() {
        String id = String.format(Locale.ROOT, "INC%03d", nextIncidentNumber);
        nextIncidentNumber++;
        return id;
    }

    public synchronized RescueIncident viewIncident(String id) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("Incident ID is required.");
        }

        for (RescueIncident incident : incidents) {
            if (incident.getIncidentId().equalsIgnoreCase(id.trim())) {
                return incident;
            }
        }

        throw new IllegalArgumentException("Incident not found: " + id);
    }

    public synchronized List<RescueIncident> viewIncidents() {

        List<RescueIncident> sorted = new ArrayList<>(incidents);
        sorted.sort((first, second) -> Integer.compare(second.getPriorityScore(), first.getPriorityScore()));
        return sorted;
    }
}
