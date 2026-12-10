package WildLifeRescue;

public class WildLifeRescueException extends IllegalStateException {
    private static final long serialVersionUID = 1L;

    public WildLifeRescueException(String message) {
        super(message);
    }

    public WildLifeRescueException(String message, Throwable cause) {
        super(message, cause);
    }
}
