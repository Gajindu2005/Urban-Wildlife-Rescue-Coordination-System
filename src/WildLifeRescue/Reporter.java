package WildLifeRescue;

public class Reporter {

    private String contactDetails;

    public Reporter(String contactDetails) {

        this.contactDetails = InputValidator.requiredText(
                contactDetails, "Contact details"
        );
    }

    public String getContactDetails() {

        return contactDetails;
    }
}