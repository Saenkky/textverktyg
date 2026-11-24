package se.fredriksandberg;

import java.util.regex.Pattern;

/**
 * Maskerar personuppgifter i en text innan den skickas till modellen.
 * Mejladresser blir [MEJL] och svenska personnummer blir [PERSONNUMMER].
 */
public final class Masker {

    /** Den maskerade texten och hur många uppgifter som byttes ut. */
    public record Result(String text, int count) {}

    // Mejladress: något@domän.toppdomän
    // \p{L} betyder "vilken bokstav som helst", så att även å, ä och ö räknas.
    private static final Pattern EMAIL = Pattern.compile(
            "[\\p{L}\\p{N}._%+-]+@[\\p{L}\\p{N}.-]+\\.\\p{L}{2,}");

    // Personnummer i formaten ÅÅMMDD-XXXX, ÅÅMMDDXXXX, ÅÅÅÅMMDD-XXXX och ÅÅÅÅMMDDXXXX.
    //   (?<!\d)                       ingen siffra precis före
    //   (?:19|20)?                    århundrade, valfritt
    //   \d{2}                         år
    //   (?:0[1-9]|1[0-2])             månad 01–12
    //   (?:0[1-9]|[12]\d|3[01])       dag 01–31
    //   -?                            bindestreck, valfritt
    //   \d{4}                         de fyra sista siffrorna
    //   (?!\d)                        ingen siffra precis efter
    private static final Pattern PERSONNUMMER = Pattern.compile(
            "(?<!\\d)(?:19|20)?\\d{2}(?:0[1-9]|1[0-2])(?:0[1-9]|[12]\\d|3[01])-?\\d{4}(?!\\d)");

    private Masker() {
        // Bara statiska metoder, ingen ska skapa objekt av klassen.
    }

    public static Result mask(String text) {
        // Mejladresser först. Då maskeras en adress som innehåller siffror,
        // till exempel 199001011234@exempel.se, som en enda mejladress.
        int emails = (int) EMAIL.matcher(text).results().count();
        String masked = EMAIL.matcher(text).replaceAll("[MEJL]");

        int personnummer = (int) PERSONNUMMER.matcher(masked).results().count();
        masked = PERSONNUMMER.matcher(masked).replaceAll("[PERSONNUMMER]");

        return new Result(masked, emails + personnummer);
    }
}