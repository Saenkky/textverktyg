package se.fredriksandberg;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.List;

/**
 * Det enda stället i koden som pratar med språkmodellen.
 */
public class ModelClient {

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Message(String role, String content) {}

    record ChatRequest(String model, List<Message> messages) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Choice(Message message) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ChatResponse(List<Choice> choices) {}

    // Så ser ett felsvar ut: {"error": {"message": "..."}}
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ErrorDetail(String message) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ErrorResponse(ErrorDetail error) {}

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(60);
    private static final int MAX_RETRIES = 3;
    private static final long MAX_WAIT_SECONDS = 30;

    private final Config config;
    private final HttpClient httpClient;
    private final JsonMapper mapper = JsonMapper.builder().build();

    public ModelClient(Config config) {
        this.config = config;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .build();
    }

    /**
     * Skickar en systemprompt och användarens text till modellen och returnerar svaret.
     * Alla fel blir en AppException med ett begripligt meddelande.
     */
    public String askModel(String systemPrompt, String userText) {
        HttpRequest request = buildRequest(systemPrompt, userText);

        for (int retry = 0; ; retry++) {
            HttpResponse<String> response = send(request);

            // 429: vänta och försök igen, högst MAX_RETRIES gånger.
            if (response.statusCode() == 429 && retry < MAX_RETRIES) {
                long seconds = waitSeconds(response, retry);
                System.err.printf("För många frågor just nu. Väntar %d sekunder och försöker igen (%d av %d)...%n",
                        seconds, retry + 1, MAX_RETRIES);
                sleep(seconds);
                continue;
            }

            checkStatus(response);
            return readAnswer(response.body());
        }
    }

    private HttpRequest buildRequest(String systemPrompt, String userText) {
        ChatRequest chatRequest = new ChatRequest(config.model(), List.of(
                new Message("system", systemPrompt),
                new Message("user", userText)
        ));
        String requestBody = mapper.writeValueAsString(chatRequest);

        HttpRequest.Builder builder;
        try {
            builder = HttpRequest.newBuilder(URI.create(config.apiUrl()));
        } catch (IllegalArgumentException e) {
            throw new AppException("API_URL i .env är inte en giltig adress: " + config.apiUrl() + "\n"
                    + "Kontrollera API_URL i .env. Den ska börja med https://");
        }

        return builder
                .timeout(REQUEST_TIMEOUT)
                .header("Authorization", "Bearer " + config.apiKey())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();
    }

    /**
     * Skickar anropet och gör om nätverksfel till begripliga meddelanden.
     * Ordningen spelar roll: de mer specifika undantagen måste fångas först.
     */
    private HttpResponse<String> send(HttpRequest request) {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (HttpConnectTimeoutException | ConnectException | UnknownHostException e) {
            throw new AppException("Kunde inte nå servern på " + config.apiUrl() + ".\n"
                    + "Kontrollera att du är ansluten till internet och att API_URL i .env är rätt.");
        } catch (HttpTimeoutException e) {
            throw new AppException("Modellen svarade inte inom " + REQUEST_TIMEOUT.toSeconds() + " sekunder.\n"
                    + "Försök igen om en stund, eller prova med en kortare text.");
        } catch (IOException e) {
            throw new AppException("Kontakten med servern bröts innan svaret kom fram.\n"
                    + "Kontrollera din internetanslutning och försök igen.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AppException("Anropet avbröts.");
        }
    }

    /**
     * Gör om felkoder från servern till begripliga meddelanden.
     */
    private void checkStatus(HttpResponse<String> response) {
        int status = response.statusCode();
        if (status == 200) {
            return;
        }

        String message = switch (status) {
            case 401 -> "API-nyckeln godtogs inte (401).\n"
                    + "Kontrollera API_KEY i .env.";
            case 429 -> "För många frågor (429), även efter " + MAX_RETRIES + " nya försök.\n"
                    + "Vänta en minut och försök igen. Om det fortsätter kan du ha nått din gräns hos Groq.";
            case 400, 404 -> "Modellen eller adressen finns inte (" + status + ").\n"
                    + "Kontrollera MODEL och API_URL i .env.";
            default -> "Servern svarade med felkod " + status + ".\n"
                    + "Försök igen om en stund.";
        };

        String details = serverMessage(response.body());
        if (details != null) {
            message += "\nServerns meddelande: " + details;
        }
        throw new AppException(message);
    }

    /**
     * Försöker läsa ut serverns egen felbeskrivning. Returnerar null om det inte går.
     */
    private String serverMessage(String body) {
        try {
            ErrorResponse errorResponse = mapper.readValue(body, ErrorResponse.class);
            if (errorResponse != null && errorResponse.error() != null) {
                String message = errorResponse.error().message();
                if (message != null && !message.isBlank()) {
                    return message.strip();
                }
            }
        } catch (JacksonException e) {
            // Felsvaret var inte JSON (till exempel en HTML-sida). Då visar vi inget extra.
        }
        return null;
    }

    private String readAnswer(String body) {
        ChatResponse chatResponse;
        try {
            chatResponse = mapper.readValue(body, ChatResponse.class);
        } catch (JacksonException e) {
            throw new AppException("Svaret från servern gick inte att läsa som JSON.\n"
                    + "Kontrollera att API_URL i .env slutar med /chat/completions och försök igen.");
        }

        String answer = extractAnswer(chatResponse);
        if (answer == null || answer.isBlank()) {
            throw new AppException("Modellen skickade ett tomt svar. Försök igen.");
        }
        return answer.strip();
    }

    private static String extractAnswer(ChatResponse chatResponse) {
        if (chatResponse == null || chatResponse.choices() == null || chatResponse.choices().isEmpty()) {
            return null;
        }
        Message message = chatResponse.choices().getFirst().message();
        return message == null ? null : message.content();
    }

    /**
     * Hur länge vi ska vänta efter 429. Om servern skickar headern Retry-After
     * följer vi den, annars väntar vi 2, 4 och sedan 8 sekunder.
     */
    private static long waitSeconds(HttpResponse<String> response, int retry) {
        String retryAfter = response.headers().firstValue("retry-after").orElse(null);
        if (retryAfter != null) {
            try {
                long seconds = (long) Math.ceil(Double.parseDouble(retryAfter.strip()));
                if (seconds > 0) {
                    return Math.min(seconds, MAX_WAIT_SECONDS);
                }
            } catch (NumberFormatException e) {
                // Inte ett tal. Använd vår egen väntetid nedan.
            }
        }
        return Math.min(2L << retry, MAX_WAIT_SECONDS);
    }

    private static void sleep(long seconds) {
        try {
            Thread.sleep(Duration.ofSeconds(seconds));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AppException("Anropet avbröts.");
        }
    }
}