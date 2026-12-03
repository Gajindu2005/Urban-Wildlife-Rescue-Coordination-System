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

    public RescueTeam(String TeamID, List<String> TeamMembers, List<String> AnimalCategories, List<Equipment> Equipments, String Location, TeamStatus Status, int MaxCapacity, List<RescueSkills> Skills) {
        if(TeamID == null || TeamID.isEmpty()){
            throw new IllegalArgumentException("Team ID cannot be empty");
        }
        if(TeamMembers == null || TeamMembers.isEmpty()){
            throw new IllegalArgumentException("Team members cannot be empty");
        }
        if(AnimalCategories == null || AnimalCategories.isEmpty()){
            throw new IllegalArgumentException("Animal categories cannot be empty");
        }
        if(Equipments == null || Equipments.isEmpty()){
            throw new IllegalArgumentException("Equipments cannot be empty");
        }
        if(Location == null || Location.isEmpty()){
            throw new IllegalArgumentException("Location cannot be empty");
        }
        if(Status == null){
            throw new IllegalArgumentException("Status cannot be empty");
        }
        if(MaxCapacity <= 0){
            throw new IllegalArgumentException("Max capacity must be greater than zero");
        }
        if(RescueSkills == null || RescueSkills.isEmpty()){
            throw new IllegalArgumentException("Rescue Skills cannot be empty");
        }


        this.TeamID = TeamID;
        this.TeamMembers = new ArrayList<>(TeamMembers);
        this.AnimalCategories = new ArrayList<>(AnimalCategories);
        this.Equipments = new ArrayList<>(Equipments);
        this.Location = Location;
        this.Status = Status;
        this.MaxCapacity = MaxCapacity;
        this.CurrentWorkLoad = 0;
        this.RescueSkills = new ArrayList<>(Skills);
    }

    public boolean Avaliability(){
        return status != TeamStatus.UNAVAILABLE && CurrentWorkLoad < MaxCapacity;
    }

    public boolean CanHandle(String AnimalType){
        for(String category : AnimalCategories){
            if(category.equalsIgnoreCase(AnimalType)){
                return true;
            }
        }
        return false;
    }

    public boolean HasSkills(List<String>Skills){
        for(String requiredSkill : Skills){
            boolean HasSkill = false;
            for(String teamSkill : RescueSkills){
                if(teamSkill.equalsIgnoreCase(requiredSkill)){
                    HasSkill = true;
                    break;
                }
            }
            if(!HasSkill){
                return false;
            }
        }
        return true;
    }

    public boolean HasEquipment(List<String>RequiredEquipment){
        for(String requiredEquip : RequiredEquipment){
            boolean HasEquipment = false;
            for(Equipment TeamEquipment : Equipments){
                if(TeamEquipment.getEquipmentName().equalsIgnoreCase(requiredEquip)){
                    HasEquipment = true;
                    break;
                }
            }
            if(!HasEquipment){
                return false;
            }
        }
        return true;
    }

    void AddAssignment(){
        if (!IsAvailable()) {
            throw new IllegalStateException("Team is not available for assignment");
        }
        CurrentWorkLoad++;
        Status = TeamStatus.OnDuty;
    }

    void CompleteAssignment(){
        if (CurrentWorkLoad <= 0) {
            throw new IllegalStateException("No assignments to complete");
        }
        CurrentWorkLoad--;
        if (CurrentWorkLoad == 0 && Status != TeamStatus.OnDuty) {
            Status = TeamStatus.Available;
        }
    }

    public String getTeamID(){
        return TeamID;
    }

    public List<String> getTeamMembers(){
        return new ArrayList<>(TeamMembers);
    }

    public List<String> getAnimalCategories(){
        return new ArrayList<>(AnimalCategories);
    }

    public List<Equipment> getEquipments(){
        return new ArrayList<>(Equipments);
    }

    public String getRescueSkills(){
        return new ArrayList<>(RescueSkills);
    }

    public String getLocation(){
        return Location;
    }

    public TeamStatus getStatus(){
        return Status;
    }

    public int getMaxCapacity(){
        return MaxCapacity;
    }

    public int getCurrentWorkLoad(){
        return CurrentWorkLoad;
    }
}
