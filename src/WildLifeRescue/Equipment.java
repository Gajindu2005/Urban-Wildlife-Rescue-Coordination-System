package WildLifeRescue;

public class Equipment {
    private String EquipmentName;

    public Equipment(String EquipmentName) {
        if(EquipmentName == null || EquipmentName.isEmpty()){
            throw new IllegalArgumentException("Equipment name cannot be empty");
        }
        this.EquipmentName = EquipmentName;
    }

    public String getEquipmentName() {
        return EquipmentName;
    }
}
