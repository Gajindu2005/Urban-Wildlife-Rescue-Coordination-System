package WildLifeRescue;

import java.util.ArrayList;
import java.util.List;

public class TeamMatcher {

    public boolean isSuitable(RescueIncident incident, RescueTeam team) {

        if (incident == null || team == null) {
            throw new IllegalArgumentException("Incident and rescue team are required.");
        }

        return team.isAvailable() && team.CanHandle(incident.getAnimal().getAnimalType()) && team.HasSkills(incident.getRequiredSkills()) && team.HasEquipment(incident.getRequiredEquipment());
    }

    public List<RescueTeam> findSuitableTeams(
            RescueIncident incident,
            List<RescueTeam> teams) {

        if (incident == null || teams == null) {
            throw new IllegalArgumentException("Incident and team list are required.");
        }

        List<RescueTeam> suitableTeams = new ArrayList<>();
        for (RescueTeam team : teams) {
            if (isSuitable(incident, team)) {
                suitableTeams.add(team);
            }
        }

        suitableTeams.sort((first, second) -> Integer.compare(calculateMatchScore(incident, second), calculateMatchScore(incident, first)));
        return suitableTeams;
    }

    private int calculateMatchScore(RescueIncident incident, RescueTeam team) {
        int score = 0;
        if (team.getLocation().equalsIgnoreCase(incident.getLocation())) {
            score += 5;
        }

        score += team.getMaxCapacity() - team.getCurrentWorkLoad();

        return score;
    }
}
