package it.marica.EXE_Function_LLM;

import java.net.URI;
import java.net.http.*;
import java.time.*;
import com.microsoft.azure.functions.annotation.*;
import com.microsoft.azure.functions.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;

public class MyFunctionLLM {

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .version(HttpClient.Version.HTTP_1_1)
            .build();

    @FunctionName("HttpLLMPipeline")
    public HttpResponseMessage run(
            @HttpTrigger(
                    name = "req",
                    methods = {HttpMethod.POST},
                    authLevel = AuthorizationLevel.ANONYMOUS
            )
            HttpRequestMessage<String> request,

            @QueueOutput(
                    name = "msg",
                    queueName = "llmreport",
                    connection = "AzureWebJobsStorage"
            )
            OutputBinding<String> outputMessage,

            final ExecutionContext context
    ) {

        try {
            context.getLogger().info("Ricevuta richiesta HTTP");

            //Legge prompt
            String userPrompt = request.getBody();

            if (userPrompt == null || userPrompt.isBlank()) {
                return request.createResponseBuilder(HttpStatus.BAD_REQUEST)
                        .body("Prompt mancante")
                        .build();
            }

            //JSON LLM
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
                    """.formatted(userPrompt.replace("\"", "\\\""));

            
            String url = "http://127.0.0.1:1234/v1/chat/completions";

            HttpRequest lmRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                    .timeout(Duration.ofSeconds(180))
                    .build();

            context.getLogger().info("Invio richiesta a LM Studio...");

            //chiamata
            HttpResponse<String> lmResponse =
                    client.send(lmRequest, HttpResponse.BodyHandlers.ofString());

            context.getLogger().info("Risposta ricevuta da LM Studio");

            String llmResult = lmResponse.body();

            //Parsing JSON            
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(llmResult);

            int totalTokens = root.path("usage").path("total_tokens").asInt(0);

            
            String answer = root
                    .path("choices")
                    .get(0)
                    .path("message")
                    .path("content")
                    .asText("");


            //Messaggio Queue
            String queueMessage = """
                    {
                      "model": "gemma-3-4b",
                      "tokens": %d
                    }
                    """.formatted(totalTokens);


            outputMessage.setValue(queueMessage);

           MyFunction_DB db = new MyFunction_DB();
           db.inserisciReport(userPrompt, answer, totalTokens, context);

            //risposta HTTP
            return request.createResponseBuilder(HttpStatus.OK)
                    .header("Content-Type", "application/json")
                    .body(llmResult)
                    .build();

        } catch (Exception e) {
            context.getLogger().severe("ERROR: " + e.getMessage());

            return request.createResponseBuilder(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(e.getMessage())
                    .build();
        }
    }
}