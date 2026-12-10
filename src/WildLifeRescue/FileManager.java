package WildLifeRescue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.AtomicMoveNotSupportedException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FileManager {

    private final Path TeamFile;
    private final Path IncidentFile;

    private static final String TEAM_HEADER = "teamId,members,animalCategories,equipment,location,operationalStatus,maxCapacity,skills";
    private static final String INCIDENT_HEADER = "incidentId,animalType,condition,reporterContact,location,numberOfAnimals,immediateDanger,environmentalRisk,requiredSkills,requiredEquipment,priorityScore,priorityLevel,status,assignedTeamId";

    public FileManager(String teamFile) {
        this(teamFile, Path.of(teamFile).resolveSibling("incidents.csv").toString());
    }

    public FileManager(String teamFile, String incidentFile) {
        this.TeamFile = Path.of(teamFile);
        this.IncidentFile = Path.of(incidentFile);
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

        writeCsv(TeamFile, lines);
    }

    void validateTeamFields(RescueTeam team) {
        List<String> names = new ArrayList<>();
        for (Equipment item : team.getEquipments()) {
            names.add(item.getEquipmentName());
        }
        csvRow(team.getTeamID(), team.getLocation(),
                joinList(team.getTeamMembers()), joinList(team.getAnimalCategories()),
                joinList(team.getRescueSkills()), joinList(names));
    }

    void validateIncidentFields(RescueIncident incident) {
        csvRow(incident.getLocation(), incident.getReporter().getContactDetails(),
                joinList(incident.getRequiredSkills()), joinList(incident.getRequiredEquipment()));
    }

    private void writeCsv(Path file, List<String> lines) throws IOException {
        Path target = file.toAbsolutePath();
        Files.createDirectories(target.getParent());
        Path temporary = Files.createTempFile(target.getParent(), "wildlife-", ".tmp");
        try {
            Files.write(temporary, lines);
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    public List<RescueTeam> loadTeams() throws IOException {

        List<RescueTeam> teams = new ArrayList<>();

        if (Files.notExists(TeamFile)) {
            return teams;
        }

        List<String> lines = Files.readAllLines(TeamFile);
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
            else if (c == '"' && field.isEmpty() && !closedQuote) {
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

    public void saveIncidents(List<RescueIncident> incidents) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add(INCIDENT_HEADER);

        for (RescueIncident incident : incidents) {
            if (incident.getIncidentId() == null || incident.getPriorityLevel() == null) {
                throw new IllegalArgumentException("Only registered incidents can be saved.");
            }

            String teamId = "";
            if (incident.getAssignedTeam() != null) {
                teamId = incident.getAssignedTeam().getTeamID();
            }

            lines.add(csvRow(
                    incident.getIncidentId(),
                    incident.getAnimal().getAnimalType(),
                    incident.getAnimal().getCondition().name(),
                    incident.getReporter().getContactDetails(),
                    incident.getLocation(),
                    String.valueOf(incident.getNumberOfAnimals()),
                    String.valueOf(incident.isImmediateDanger()),
                    String.valueOf(incident.getEnvironmentalRisk()),
                    joinList(incident.getRequiredSkills()),
                    joinList(incident.getRequiredEquipment()),
                    String.valueOf(incident.getPriorityScore()),
                    incident.getPriorityLevel().name(),
                    incident.getStatus().name(),
                    teamId
            ));
        }

        writeCsv(IncidentFile, lines);
    }

    private Animal createAnimal(String type, AnimalCondition condition) {

        switch (InputValidator.animalCategory(type)) {

            case "Bird":
                return new Bird(condition);

            case "Reptile":
                return new Reptile(condition);

            case "Mammal":
                return new Mammal(condition);

            default:
                throw new IllegalArgumentException("Invalid animal type: " + type);
        }
    }

    // Strictly validate a boolean value stored in the CSV.
    private boolean parseBoolean(String value) {
        if (value.equalsIgnoreCase("true")) {
            return true;
        }
        if (value.equalsIgnoreCase("false")) {
            return false;
        }
        throw new IllegalArgumentException("Invalid boolean value: " + value);
    }

    // Find the existing team object using the saved team ID.
    private RescueTeam findSavedTeam(String id, List<RescueTeam> teams) {
        if (id.isEmpty()) {
            return null;
        }
        for (RescueTeam team : teams) {
            if (team.getTeamID().equalsIgnoreCase(id)) {
                return team;
            }
        }
        throw new IllegalArgumentException("Unknown assigned team: " + id);
    }

    public List<RescueIncident> loadIncidents(List<RescueTeam> teams) throws IOException {

        List<RescueIncident> incidents = new ArrayList<>();
        List<IncidentStatus> savedStatuses = new ArrayList<>();
        List<RescueTeam> savedTeams = new ArrayList<>();
        Map<RescueTeam, Integer> workloads = new HashMap<>();
        PriorityCalculator calculator = new PriorityCalculator();

        for (RescueTeam team : teams) {
            if (team.getCurrentWorkLoad() != 0 || team.getStatus() == TeamStatus.OnDuty) {
                throw new IllegalArgumentException("Load fresh teams before loading incidents.");
            }
        }

        if (Files.notExists(IncidentFile)) {
            return incidents;
        }

        List<String> lines = Files.readAllLines(IncidentFile);

        if (lines.isEmpty() || !lines.get(0).equals(INCIDENT_HEADER)) {
            throw new IOException("Invalid incidents CSV header.");
        }

        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }

            try {
                List<String> f = parseRow(lines.get(i));
                if (f.size() != 14) {
                    throw new IllegalArgumentException("Expected 14 columns.");
                }

                Animal animal = createAnimal(f.get(1), AnimalCondition.valueOf(f.get(2)));

                RescueIncident incident = new RescueIncident(
                        animal,
                        new Reporter(f.get(3)),
                        f.get(4),
                        Integer.parseInt(f.get(5)),
                        parseBoolean(f.get(6)),
                        Integer.parseInt(f.get(7)),
                        splitList(f.get(8)),
                        splitList(f.get(9))
                );

                incident.setIncidentId(f.get(0));

                for (RescueIncident existing : incidents) {
                    if (existing.getIncidentId().equalsIgnoreCase(incident.getIncidentId())) {
                        throw new IllegalArgumentException("Duplicate incident ID: " + incident.getIncidentId());
                    }
                }

                int score = Integer.parseInt(f.get(10));

                PriorityLevel level = PriorityLevel.valueOf(f.get(11));

                if (score != calculator.calculateScore(incident) || level != calculator.classifyPriority(score)) {
                    throw new IllegalArgumentException("Invalid saved priority.");
                }

                incident.setPriority(score, level);

                IncidentStatus status = IncidentStatus.valueOf(f.get(12));

                RescueTeam team = findSavedTeam(f.get(13), teams);

                if ((status == IncidentStatus.Pending && team != null) || (status != IncidentStatus.Pending && team == null)) {
                    throw new IllegalArgumentException("Status and team assignment do not match.");
                }

                if (status == IncidentStatus.Assigned || status == IncidentStatus.InProgress) {

                    if (!team.CanHandle(incident.getAnimal().getAnimalType()) ||
                            !team.HasSkills(incident.getRequiredSkills()) ||
                            !team.HasEquipment(incident.getRequiredEquipment())) {

                        throw new IllegalArgumentException("Saved team does not meet incident requirements: " + team.getTeamID());
                    }

                    int count = workloads.getOrDefault(team, 0) + 1;

                    if (team.getStatus() == TeamStatus.Unavailable || count > team.getMaxCapacity()) {
                        throw new IllegalArgumentException("Invalid active workload for team: " + team.getTeamID());
                    }
                    workloads.put(team, count);
                }
                if (status == IncidentStatus.Assigned || status == IncidentStatus.InProgress) {

                    if (!team.CanHandle(
                            incident.getAnimal().getAnimalType()) ||
                            !team.HasSkills(incident.getRequiredSkills()) ||
                            !team.HasEquipment(incident.getRequiredEquipment())) {

                        throw new IllegalArgumentException("Saved team does not meet incident requirements: " + team.getTeamID());
                    }

                    int count = workloads.getOrDefault(team, 0) + 1;

                    if (team.getStatus() == TeamStatus.Unavailable || count > team.getMaxCapacity()) {

                        throw new IllegalArgumentException("Invalid active workload for team: " + team.getTeamID());
                    }

                    workloads.put(team, count);
                }

                incidents.add(incident);
                savedStatuses.add(status);
                savedTeams.add(team);

                incidents.add(incident);
                savedStatuses.add(status);
                savedTeams.add(team);

            }
            catch (IllegalArgumentException | IllegalStateException e) {
                throw new IOException("Invalid incident data at line " + (i + 1) + ": " + e.getMessage(), e);
            }
        }

        for (int i = 0; i < incidents.size(); i++) {
            incidents.get(i).restoreAssignment(savedTeams.get(i), savedStatuses.get(i));
        }

        return incidents;
    }

}
