package WildLifeRescue;

import java.util.ArrayList;
import java.util.List;

public class RescueTeam {
    private String TeamID;
    private List<String> TeamMembers;
    private List<String> AnimalCategories;
    private List<String> RescueSkills;
    private List<Equipment> Equipments;
    private String Location;
    private TeamStatus Status;
    private int MaxCapacity;
    private int CurrentWorkLoad;

    public RescueTeam(String TeamID,
                      List<String> TeamMembers,
                      List<String> AnimalCategories,
                      List<Equipment> Equipments,
                      String Location,
                      TeamStatus Status,
                      int MaxCapacity,
                      List<String> Skills) {
        if (TeamID == null || TeamID.trim().isEmpty()) {
            throw new IllegalArgumentException("Team ID cannot be empty");
        }
        if (Location == null || Location.trim().isEmpty()) {
            throw new IllegalArgumentException("Location cannot be empty");
        }
        if (Status == null) {
            throw new IllegalArgumentException("Status cannot be empty");
        }
        if (MaxCapacity <= 0) {
            throw new IllegalArgumentException("Max capacity must be greater than zero");
        }
        if (Equipments == null || Equipments.isEmpty()) {
            throw new IllegalArgumentException("Equipments cannot be empty");
        }
        for (Equipment equipment : Equipments) {
            if (equipment == null) {
                throw new IllegalArgumentException("Equipment item cannot be null");
            }
        }

        this.TeamID = InputValidator.requiredText(TeamID, "Team ID");
        this.TeamMembers = validateStringList(TeamMembers, "Team members");
        this.AnimalCategories = new ArrayList<>();

        for (String category : validateStringList(AnimalCategories, "Animal categories")) {

            String normalized = InputValidator.animalCategory(category);

            if (this.AnimalCategories.contains(normalized)) {
                throw new IllegalArgumentException("Duplicate animal category: " + normalized);
            }
            this.AnimalCategories.add(normalized);
        }

        this.RescueSkills = validateStringList(Skills, "Rescue Skills");
        this.Equipments = new ArrayList<>(Equipments);
        this.Location = InputValidator.requiredText(Location, "Location");
        this.Status = Status;
        this.MaxCapacity = MaxCapacity;
        this.CurrentWorkLoad = 0;
    }

    private List<String> validateStringList(List<String> items, String fieldName) {

        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be empty.");
        }

        List<String> validated = new ArrayList<>();

        for (String item : items) {
            validated.add(InputValidator.listItem(item, fieldName));
        }
        return validated;
    }

    public boolean isAvailable() {
        return Status != TeamStatus.Unavailable && CurrentWorkLoad < MaxCapacity;
    }

    public boolean CanHandle(String AnimalType) {
        if (AnimalType == null || AnimalType.trim().isEmpty()) {
            return false;
        }
        for (String category : AnimalCategories) {
            if (category.equalsIgnoreCase(AnimalType.trim())) {
                return true;
            }
        }
        return false;
    }

    public boolean HasSkills(List<String> Skills) {
        if (Skills == null) {
            throw new IllegalArgumentException("Required skills list cannot be null");
        }
        for (String requiredSkill : Skills) {
            if (requiredSkill == null || requiredSkill.trim().isEmpty()) {
                return false;
            }
            boolean hasSkill = false;
            for (String teamSkill : RescueSkills) {
                if (teamSkill.equalsIgnoreCase(requiredSkill.trim())) {
                    hasSkill = true;
                    break;
                }
            }
            if (!hasSkill) {
                return false;
            }
        }
        return true;
    }

    public boolean HasEquipment(List<String> RequiredEquipment) {
        if (RequiredEquipment == null) {
            throw new IllegalArgumentException("Required equipment list cannot be null");
        }
        for (String requiredEquip : RequiredEquipment) {
            if (requiredEquip == null || requiredEquip.trim().isEmpty()) {
                return false;
            }
            boolean hasEquipment = false;
            for (Equipment teamEquipment : Equipments) {
                if (teamEquipment.getEquipmentName().equalsIgnoreCase(requiredEquip.trim())) {
                    hasEquipment = true;
                    break;
                }
            }
            if (!hasEquipment) {
                return false;
            }
        }
        return true;
    }

    void AddAssignment() {
        if (!isAvailable()) {
            throw new IllegalStateException("Team is not available for assignment");
        }
        CurrentWorkLoad++;
        Status = TeamStatus.OnDuty;
    }

    void CompleteAssignment() {
        if (CurrentWorkLoad <= 0) {
            throw new IllegalStateException("No assignments to complete");
        }
        CurrentWorkLoad--;
        if (CurrentWorkLoad == 0 && Status == TeamStatus.OnDuty) {
            Status = TeamStatus.Available;
        }
    }

    public String getTeamID() {
        return TeamID;
    }

    public List<String> getTeamMembers() {
        return new ArrayList<>(TeamMembers);
    }

    public List<String> getAnimalCategories() {
        return new ArrayList<>(AnimalCategories);
    }

    public List<Equipment> getEquipments() {
        return new ArrayList<>(Equipments);
    }

    public List<String> getRescueSkills() {
        return new ArrayList<>(RescueSkills);
    }

    public String getLocation() {
        return Location;
    }

    public TeamStatus getStatus() {
        return Status;
    }

    public int getMaxCapacity() {
        return MaxCapacity;
    }

    public int getCurrentWorkLoad() {
        return CurrentWorkLoad;
    }
}