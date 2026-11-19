package se.fredriksandberg;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

/**
 * Det enda stället i koden som pratar med språkmodellen.
 */
public class ModelClient {

    // --- JSON som skickas och tas emot, beskriven som records ---
    // Jackson gör om records till JSON och tillbaka.
    // ignoreUnknown = true: Groq skickar fler fält än vi bryr oss om, hoppa över dem.

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Message(String role, String content) {}

    record ChatRequest(String model, List<Message> messages) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Choice(Message message) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ChatResponse(List<Choice> choices) {}

    // ------------------------------------------------------------

    private final Config config;
    private final HttpClient httpClient;
    private final JsonMapper mapper = JsonMapper.builder().build();

    public ModelClient(Config config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    /**
     * Skickar en systemprompt och användarens text till modellen och returnerar svaret.
     */
    public String askModel(String systemPrompt, String userText) throws IOException, InterruptedException {
        // 1. Bygg förfrågan: systemprompten med rollen system, texten med rollen user.
        ChatRequest chatRequest = new ChatRequest(config.model(), List.of(
                new Message("system", systemPrompt),
                new Message("user", userText)
        ));
        String requestBody = mapper.writeValueAsString(chatRequest);

        // 2. Bygg HTTP-anropet. Nyckeln skickas i headern Authorization.
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(config.apiUrl()))
                .timeout(Duration.ofSeconds(60))
                .header("Authorization", "Bearer " + config.apiKey())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        // 3. Skicka och vänta på svaret.
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        // 4. Allt annat än 200 betyder att något gick fel.
        //    Egna meddelanden för 401, 429, 400/404 kommer i nästa steg.
        if (response.statusCode() != 200) {
            throw new AppException("Servern svarade med felkod " + response.statusCode() + ".");
        }

        // 5. Plocka ut texten i choices[0].message.content.
        ChatResponse chatResponse = mapper.readValue(response.body(), ChatResponse.class);
        String answer = extractAnswer(chatResponse);

        if (answer == null || answer.isBlank()) {
            throw new AppException("Modellen skickade ett tomt svar. Försök igen.");
        }
        return answer.strip();
    }

    private static String extractAnswer(ChatResponse chatResponse) {
        if (chatResponse.choices() == null || chatResponse.choices().isEmpty()) {
            return null;
        }
        Message message = chatResponse.choices().getFirst().message();
        return message == null ? null : message.content();
    }
}