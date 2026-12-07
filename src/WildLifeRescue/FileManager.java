package WildLifeRescue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class FileManager {

    private final Path teamFile;

    private static final String TEAM_HEADER = "teamId,members,animalCategories,equipment,location,operationalStatus,maxCapacity,skills";

    public FileManager(String teamFile) {
        this.teamFile = Path.of(teamFile);
    }

    public void saveTeams(List<RescueTeam> teams) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(TEAM_HEADER);
        for (RescueTeam team : teams) {
            List<String> equipmentNames = new ArrayList<>();

            for (Equipment item : team.getEquipments()) {
                equipmentNames.add(item.getEquipmentName());
            }

            TeamStatus operationalStatus = team.getStatus() == TeamStatus.Unavailable ? TeamStatus.Unavailable : TeamStatus.Available;
            lines.add(csvRow(team.getTeamID(), joinList(team.getTeamMembers()), joinList(team.getAnimalCategories()), joinList(equipmentNames), team.getLocation(), operationalStatus.name(), String.valueOf(team.getMaxCapacity()), joinList(team.getRescueSkills())));
        }

        Files.createDirectories(teamFile.toAbsolutePath().getParent());
        Files.write(teamFile, lines);
    }

    public List<RescueTeam> loadTeams() throws IOException {

        List<RescueTeam> teams = new ArrayList<>();

        if (Files.notExists(teamFile)) {
            return teams;
        }

        List<String> lines = Files.readAllLines(teamFile);
        if (lines.isEmpty() || !lines.get(0).equals(TEAM_HEADER)) {
            throw new IOException("Invalid teams CSV header.");
        }

        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }

            try {
                List<String> f = parseRow(lines.get(i));
                if (f.size() != 8) {
                    throw new IllegalArgumentException("Expected 8 columns.");
                }

                List<Equipment> equipment = new ArrayList<>();
                for (String name : splitList(f.get(3))) {
                    equipment.add(new Equipment(name));
                }

                TeamStatus status = TeamStatus.valueOf(f.get(5));

                if (status == TeamStatus.OnDuty) {
                    throw new IllegalArgumentException("Invalid operational status.");
                }

                RescueTeam team = new RescueTeam(f.get(0), splitList(f.get(1)), splitList(f.get(2)), equipment, f.get(4), status, Integer.parseInt(f.get(6)), splitList(f.get(7)));

                for (RescueTeam existing : teams) {
                    if (existing.getTeamID().equalsIgnoreCase(team.getTeamID())) {
                        throw new IllegalArgumentException("Duplicate team ID: " + team.getTeamID());
                    }
                }
                teams.add(team);

            }
            catch (IllegalArgumentException e) {
                throw new IOException("Invalid team data at line " + (i + 1) + ": " + e.getMessage(), e);
            }
        }

        return teams;
    }

    private String joinList(List<String> values) {
        for (String value : values) {
            if (value == null || value.isBlank() || value.contains("|")) {
                throw new IllegalArgumentException("List items must be non-empty and cannot contain |.");
            }
        }
        return String.join("|", values);
    }

    private List<String> splitList(String value) {
        if (value.isEmpty()) {
            return new ArrayList<>();
        }

        List<String> items = new ArrayList<>(List.of(value.split("\\|", -1)));

        for (String item : items) {

            if (item.isBlank()) {
                throw new IllegalArgumentException("Empty list item.");
            }
        }
        return items;
    }

    private String csvRow(String... fields) {

        List<String> escaped = new ArrayList<>();
        for (String field : fields) {
            if (field.contains("\n") || field.contains("\r")) {
                throw new IllegalArgumentException("CSV fields cannot contain line breaks.");
            }

            escaped.add("\"" + field.replace("\"", "\"\"") + "\"");
        }
        return String.join(",", escaped);
    }

    private List<String> parseRow(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();

        boolean quoted = false;
        boolean closedQuote = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (quoted) {
                if (c == '"') {
                    if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;

                    }
                    else {
                        quoted = false;
                        closedQuote = true;
                    }

                }
                else {
                    field.append(c);
                }

            }
            else if (c == ',') {
                fields.add(field.toString());
                field.setLength(0);
                closedQuote = false;

            }
            else if (c == '"' && field.length() == 0 && !closedQuote) {
                quoted = true;

            }
            else if (c == '"' || closedQuote) {
                throw new IllegalArgumentException("Invalid CSV quotation.");

            }
            else {
                field.append(c);
            }
        }

        if (quoted) {
            throw new IllegalArgumentException("Unclosed CSV quote.");
        }
        fields.add(field.toString());
        return fields;
    }
}
