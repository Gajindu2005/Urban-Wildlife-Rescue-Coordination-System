package WildLifeRescue;

public class Equipment {

    private String EquipmentName;

    public Equipment(String EquipmentName) {

        this.EquipmentName = InputValidator.listItem(
                EquipmentName, "Equipment name"
        );
    }

    public String getEquipmentName() {

        return EquipmentName;
    }
}