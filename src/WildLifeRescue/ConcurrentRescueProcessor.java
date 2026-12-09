package WildLifeRescue;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class ConcurrentRescueProcessor implements AutoCloseable {

    private final IncidentManager manager;

    private final ExecutorService executor;

    public ConcurrentRescueProcessor(IncidentManager manager, int workers) {

        if (manager == null || workers <= 0) {
            throw new IllegalArgumentException("Manager and positive worker count required.");
        }

        this.manager = manager;

        this.executor = Executors.newFixedThreadPool(workers);
    }

    // Process incoming rescue reports
    public Future<String> submitIncident(RescueIncident incident) {

        return executor.submit(() -> manager.reportIncident(incident));
    }

    // Search for suitable rescue teams
    public Future<List<String>> searchTeams(String incidentId) {

        return executor.submit(() -> manager.searchAvailableTeamIds(incidentId));
    }

    // Process team assignment requests
    public Future<Void> assignTeam(String incidentId, String teamId) {

        return executor.submit(() -> {

            manager.assignRescueTeam(incidentId, teamId);

            return null;
        });
    }

    // Shut down the thread pool
    @Override
    public void close() {

        executor.shutdown();
    }
}
