package se.fredriksandberg;

/**
 * Ett fel som ska visas för användaren som ett vanligt meddelande,
 * utan stack trace. Main fångar dessa och skriver ut texten.
 */
public class AppException extends RuntimeException {

    public AppException(String message) {
        super(message);
    }
}