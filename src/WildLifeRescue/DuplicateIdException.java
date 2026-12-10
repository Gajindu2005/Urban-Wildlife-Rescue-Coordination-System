package WildLifeRescue;

public class DuplicateIdException extends InvalidInputException {
    private static final long serialVersionUID = 1L;

    public DuplicateIdException(String message) {
        super(message);
    }
}
