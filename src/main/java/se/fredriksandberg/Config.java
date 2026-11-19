package se.fredriksandberg;

import io.github.cdimascio.dotenv.Dotenv;

import java.util.ArrayList;
import java.util.List;

/**
 * De tre inställningarna som appen behöver. Läses från .env.
 */
public record Config(String apiUrl, String apiKey, String model) {

    public static Config load() {
        // ignoreIfMissing: krascha inte om .env saknas helt,
        // då blir alla värden null och vi ger ett eget, tydligt fel nedan.
        Dotenv dotenv = Dotenv.configure()
                .ignoreIfMissing()
                .load();

        String apiUrl = dotenv.get("API_URL");
        String apiKey = dotenv.get("API_KEY");
        String model = dotenv.get("MODEL");

        // Samla alla värden som saknas, så att användaren ser allt på en gång.
        List<String> missing = new ArrayList<>();
        if (isBlank(apiUrl)) missing.add("API_URL");
        if (isBlank(apiKey)) missing.add("API_KEY");
        if (isBlank(model)) missing.add("MODEL");

        if (!missing.isEmpty()) {
            throw new AppException("Följande värden saknas i .env: " + String.join(", ", missing) + ".\n"
                    + "Kopiera .env.example till .env i projektmappen och fyll i värdena.");
        }

        return new Config(apiUrl.strip(), apiKey.strip(), model.strip());
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /**
     * En record skriver annars ut alla fält i toString(), även nyckeln.
     * Vi döljer den så att den inte råkar hamna i en utskrift eller logg.
     */
    @Override
    public String toString() {
        return "Config[apiUrl=" + apiUrl + ", apiKey=***, model=" + model + "]";
    }
}