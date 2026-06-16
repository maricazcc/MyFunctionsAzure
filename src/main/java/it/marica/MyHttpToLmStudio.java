package it.marica;

import com.microsoft.azure.functions.*;
import com.microsoft.azure.functions.annotation.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class MyHttpToLmStudio {
    // Client HTTP per eseguire Request verso Server (qui LM Studio)
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @FunctionName("HttpToLmStudio")
    public HttpResponseMessage run(
            @HttpTrigger(
                name = "req", 
                methods = { HttpMethod.POST }, 
                authLevel = AuthorizationLevel.ANONYMOUS
            ) 
            HttpRequestMessage<String> request,
            final ExecutionContext context
        ) {
        try {
            // Ottiene Request Body
            String userPrompt = request.getBody();
            if (userPrompt == null || userPrompt.isBlank()) {
                return request.createResponseBuilder(HttpStatus.BAD_REQUEST)
                        .body("Prompt mancante")
                        .build();
            }
            // Confeziona Request Body JSON che verrà inviato al server di LM Studio
            String jsonPayload = """
                    {
                      "model": "google/gemma-3-4b",
                      "messages": [
                        {
                          "role": "user",
                          "content": "%s"
                        }
                      ],
                      "temperature": 0.7
                    }
                    """
                    // formatted(): inserisce il valore del prompt nel segnaposto %s
                    // replace(): evita che il JSON sia malformato in caso di virgolette nel prompt utente
                    .formatted(userPrompt.replace("\"", "\\\""));
            
            // Endpoint LM Studio
            String url = "http://localhost:1234/v1/chat/completions";

            // Confeziona Request
            HttpRequest lmRequest = HttpRequest.newBuilder()                   
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                .timeout(Duration.ofSeconds(30))
                .version(HttpClient.Version.HTTP_1_1)                 
                .build();

            // Ottiene Response da LM Studio a seguito dell'invio della Request
            HttpResponse<String> lmResponse = client.send(lmRequest, HttpResponse.BodyHandlers.ofString());
            // Confeziona e ritorna response HTTP al client web (es. Postman)
            return request.createResponseBuilder(HttpStatus.OK)
                .header("Content-Type", "application/json")
                .body(lmResponse.body())
                .build();
        } catch (Exception e) {
            context.getLogger().severe("ERROR: " + e.getMessage());
            // Confeziona Response con errore
            return request.createResponseBuilder(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(e.getMessage())
                    .build();
        }
    }
}