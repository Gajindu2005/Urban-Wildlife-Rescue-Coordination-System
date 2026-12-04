package WildLifeRescue;

public class Reporter {
    private String contactDetails;

    public Reporter(String contactDetails) {
        if (contactDetails == null || contactDetails.trim().isEmpty()) {
            throw new IllegalArgumentException("Contact details cannot be empty");
        }
        this.contactDetails = contactDetails.trim();
    }

    public String getContactDetails() {
        return contactDetails;
    }
}