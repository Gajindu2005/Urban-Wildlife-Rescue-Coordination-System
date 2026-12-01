package WildLifeRescue;

public class Reporter {
    private String contactDetails;

    public Reporter(String contactDetails) {
        if(contactDetails == null || contactDetails.isEmpty()){
            throw new IllegalArgumentException("Contact details cannot be empty");
        }
        this.contactDetails = contactDetails;
    }

    public String getContactDetails() {
        return contactDetails;
    }
}
