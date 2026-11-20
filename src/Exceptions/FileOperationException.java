package Exceptions;
public class FileOperationException extends RescueException {
    public FileOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}