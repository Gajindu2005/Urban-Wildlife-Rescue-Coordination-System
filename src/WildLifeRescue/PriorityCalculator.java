package WildLifeRescue;

public class PriorityCalculator {

//Priority= Condition + Whether in immediate danger + No. of animals + (Environmental riskx2)
    public int calculateScore(RescueIncident incident) {

        if (incident == null) {
            throw new IllegalArgumentException(
                    "Incident cannot be null."
            );
        }

        int Score = 0;

        switch (incident.getAnimal().getCondition()) {

            case INJURED:
                Score += 5;
                break;

            case TRAPPED:
                Score += 4;
                break;

            case DISPLACED:
                Score += 2;
                break;

            case ABANDONED:
                Score += 1;
                break;
        }

        if (incident.isImmediateDanger()) {
            Score += 5;
        }

        Score += Math.min(incident.getNumberOfAnimals(), 5);

        Score += incident.getEnvironmentalRisk() * 2;

        return Score;
    }

    public PriorityLevel classifyPriority(int score) {

        if (score < 2 || score > 21) {
            throw new IllegalArgumentException(
                    "Priority score must be between 2 and 21."
            );
        }

        if (score >= 16) {
            return PriorityLevel.Critical;
        } else if (score >= 11) {
            return PriorityLevel.High;
        } else if (score >= 6) {
            return PriorityLevel.Medium;
        } else {
            return PriorityLevel.Low;
        }
    }
}
