
package WildLifeRescue;

public final class InputValidator {

    private InputValidator() {
    }

    public static String requiredText(String value, String field) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " cannot be empty.");
        }

        if (value.contains("\n") || value.contains("\r")) {
            throw new IllegalArgumentException(field + " cannot contain line breaks.");
        }

        return value.trim();
    }

    public static String listItem(String value, String field) {

        String cleaned = requiredText(value, field);

        if (cleaned.contains("|")) {
            throw new IllegalArgumentException(field + " cannot contain |.");
        }
        return cleaned;
    }

    public static String animalCategory(String value) {

        String category = requiredText(value, "Animal category"
        );

        if (category.equalsIgnoreCase("Bird")) {return "Bird";
        }

        if (category.equalsIgnoreCase("Reptile")) {
            return "Reptile";
        }

        if (category.equalsIgnoreCase("Mammal")) {
            return "Mammal";
        }

        throw new IllegalArgumentException("Invalid animal category: " + category);
    }
}
