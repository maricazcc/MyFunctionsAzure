package it.marica;

import com.microsoft.azure.functions.*;
import com.microsoft.azure.functions.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobContainerClientBuilder;

import com.azure.storage.queue.*;
import com.azure.storage.queue.models.*;

public class MyHttpQueueTimerBlob {

    //inserisce messaggi nella queue telemetry
    @FunctionName("TelemetryHttp")
    public HttpResponseMessage httpFunction(
        @HttpTrigger(
            name = "req",
            methods = {HttpMethod.POST},
            authLevel = AuthorizationLevel.ANONYMOUS)
        HttpRequestMessage<Optional<String>> request,
        final ExecutionContext context
    ) {

        String conn = System.getenv("AzureWebJobsStorage");

        String body = request.getBody().orElse("");

        if (body.isEmpty()) {
            return request.createResponseBuilder(HttpStatus.BAD_REQUEST)
                    .body("Body vuoto")
                    .build();
        }

        // Queue telemetry
        QueueClient queue = new QueueClientBuilder()
                .connectionString(conn)
                .queueName("telemetry")
                .buildClient();

        queue.createIfNotExists();

        queue.sendMessage(body);

        context.getLogger().warning("Messaggio inserito: " + body);


        return request.createResponseBuilder(HttpStatus.OK)
                .body("Inserito in telemetry")
                .build();
    }


    @FunctionName("TelemetryTimer")
    public void run(
        @TimerTrigger(name = "timer", schedule = "0 */1 * * * *") String timerInfo,
        ExecutionContext context
    ) {

        String conn = System.getenv("AzureWebJobsStorage");

        QueueClient queue = new QueueClientBuilder()
                .connectionString(conn)
                .queueName("telemetry")
                .buildClient();

        context.getLogger().warning("--- Timer eseguito ---");

        String report = "";

        for (PeekedMessageItem m : queue.peekMessages(20, null, null)) {
             String text = m.getBody().toString();
            context.getLogger().warning("Messaggio: " + text);
            report = report + "\n" + text;
        }

        context.getLogger().warning("Report: " + report);

        // Nome file
        String fileName = "report-" + System.currentTimeMillis() + ".txt";

        byte[] bytes = report.getBytes(StandardCharsets.UTF_8);

        // Blob container
        BlobContainerClient container = new BlobContainerClientBuilder()
                .connectionString(conn)
                .containerName("telemetryreports")
                .buildClient();

        container.createIfNotExists();

        container.getBlobClient(fileName)
                .upload(new java.io.ByteArrayInputStream(bytes), bytes.length, true);

        context.getLogger().warning("Blob scritto: " + fileName);
    }
}