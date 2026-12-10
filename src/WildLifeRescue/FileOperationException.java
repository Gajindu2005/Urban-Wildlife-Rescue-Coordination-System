package WildLifeRescue;

import java.io.IOException;

public class FileOperationException extends IOException {
    private static final long serialVersionUID = 1L;

    public FileOperationException(String message) {
        super(message);
    }

    public FileOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}
