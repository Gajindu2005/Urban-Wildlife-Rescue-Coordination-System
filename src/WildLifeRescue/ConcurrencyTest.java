package WildLifeRescue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public class ConcurrencyTest {

    public static void main(String[] args) throws Exception {
        Path folder = Files.createTempDirectory("wildlife-concurrent-");
        FileManager files = new FileManager(
                folder.resolve("teams.csv").toString(),
                folder.resolve("incidents.csv").toString());
        IncidentManager manager = new IncidentManager(files);
        manager.registerRescueTeam(new RescueTeam(
                "RT001", List.of("Test Member"), List.of("Bird"),
                List.of(new Equipment("Ladder")), "Colombo",
                TeamStatus.Available, 1, List.of("Climbing")));

        List<String> ids = new ArrayList<>();
        try (ConcurrentRescueProcessor processor = new ConcurrentRescueProcessor(manager, 3)) {
            // Submit all jobs before waiting for the results.
            List<Future<String>> jobs = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                jobs.add(processor.submitIncident(createIncident(i % 2 == 0)));
            }
            Set<String> unique = new HashSet<>();
            for (int i = 0; i < jobs.size(); i++) {
                String id = jobs.get(i).get(15, TimeUnit.SECONDS);
                ids.add(id);
                check(unique.add(id), "Duplicate ID: " + id);
                int expectedScore = i % 2 == 0 ? 18 : 2;
                check(manager.viewIncident(id).getPriorityScore() == expectedScore,
                        "Incorrect priority for " + id);
            }
            check(manager.viewIncidents().size() == 12, "Missing incidents");
            System.out.println("Reports registered: " + ids.size());
            System.out.println("Unique IDs: " + unique.size());
            System.out.println("Priority calculations passed.");

            List<Future<List<String>>> searches = new ArrayList<>();
            for (String id : ids) {
                searches.add(processor.searchTeams(id));
            }
            for (Future<List<String>> search : searches) {
                check(search.get(15, TimeUnit.SECONDS).equals(List.of("RT001")),
                        "Unexpected matching result");
            }
            System.out.println("Team searches passed: " + searches.size());

            // Two competing requests for a team with only one free slot.
            Future<Void> first = processor.assignTeam(ids.get(0), "RT001");
            Future<Void> second = processor.assignTeam(ids.get(1), "RT001");
            int successful = 0;
            int rejected = 0;
            for (Future<Void> attempt : List.of(first, second)) {
                try {
                    attempt.get(15, TimeUnit.SECONDS);
                    successful++;
                } catch (ExecutionException e) {
                    if (!(e.getCause() instanceof IllegalStateException)
                            || !"Selected team is not suitable or available.".equals(e.getCause().getMessage())) {
                        throw e;
                    }
                    rejected++;
                }
            }
            check(successful == 1 && rejected == 1, "Capacity race failed");
            check(manager.findRescueTeam("RT001").getCurrentWorkLoad() == 1, "Wrong workload");
            long assigned = manager.viewIncidents().stream()
                    .filter(i -> i.getStatus() == IncidentStatus.Assigned).count();
            check(assigned == 1, "Wrong number of assigned incidents");
            String waitingId = manager.viewIncident(ids.get(0)).getStatus() == IncidentStatus.Pending
                    ? ids.get(0) : ids.get(1);
            check(processor.searchTeams(waitingId).get(15, TimeUnit.SECONDS).isEmpty(),
                    "Full team returned by search");
            System.out.println("Successful assignments: " + successful);
            System.out.println("Rejected assignments: " + rejected);
            System.out.println("Final team workload: 1");
        }

        // Reload only after all submitted operations are finished.
        IncidentManager restored = new IncidentManager(files);
        check(restored.viewIncidents().size() == 12, "Records lost after restart");
        check(restored.findRescueTeam("RT001").getCurrentWorkLoad() == 1, "Wrong restored workload");
        check(restored.reportIncident(createIncident(false)).equals("INC013"), "Incorrect next ID");
        System.out.println("Restored incidents: 12");
        System.out.println("Next incident ID: INC013");
        System.out.println("All concurrency tests passed.");
        System.out.println("Test CSV folder: " + folder);
    }

    private static RescueIncident createIncident(boolean urgent) {
        return new RescueIncident(
                new Bird(urgent ? AnimalCondition.INJURED : AnimalCondition.ABANDONED),
                new Reporter("reporter@example.com"), "Colombo",
                urgent ? 2 : 1, urgent, urgent ? 3 : 0,
                List.of("Climbing"), List.of("Ladder"));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
