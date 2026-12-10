
package WildLifeRescue;

import java.io.IOException;
import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        try {

            FileManager files = new FileManager(
                    "data/teams.csv",
                    "data/incidents.csv"
            );

            IncidentManager manager =
                    new IncidentManager(files);

            System.out.println(
                    "=== URBAN WILDLIFE RESCUE COORDINATION SYSTEM ==="
            );

            System.out.println("Loaded teams: "
                    + manager.viewRescueTeams().size());

            System.out.println("Loaded incidents: "
                    + manager.viewIncidents().size());

            try (
                    Scanner scanner = new Scanner(System.in);

                    ConcurrentRescueProcessor processor =
                            new ConcurrentRescueProcessor(
                                    manager, 3)
            ) {

                new Menu(
                        scanner,
                        manager,
                        processor
                ).run();
            }

        } catch (IOException e) {

            System.err.println("File error: "
                    + e.getMessage());

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            System.err.println(
                    "Application interrupted."
            );

        } catch (IllegalArgumentException |
                 IllegalStateException e) {

            System.err.println("System error: "
                    + e.getMessage());
        }
    }
}
