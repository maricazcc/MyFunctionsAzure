package it.marica;

import com.microsoft.azure.functions.*;
import com.microsoft.azure.functions.annotation.*;

import java.nio.charset.StandardCharsets;

import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobContainerClientBuilder;
import com.azure.storage.queue.*;
import com.azure.storage.queue.models.*;

public class MyTimerQueueBlob {
    @FunctionName("MyTimerQueueBlob")
    public void run(
        @TimerTrigger(name = "timer", schedule = "0 */1 * * * *") String timerInfo,
        ExecutionContext context
    ) {
        // Usa AzureWebJobsStorage come connection string
        String conn = System.getenv("AzureWebJobsStorage");

        // Client della queue
        QueueClient queue = new QueueClientBuilder()
                .connectionString(conn)
                .queueName("myqueue")
                .buildClient();
        // Log
        context.getLogger().warning("--- TimerQueue trigger eseguito");

        String report = "";
        // peekMessages(): legge fino a n messaggi senza consumarli/cancellarli
        for (PeekedMessageItem m : queue.peekMessages(20, null, null)) {
            String base64 = m.getBody().toString();
            String text = new String(java.util.Base64.getDecoder().decode(base64));
            context.getLogger().warning("Messaggio: " + text);
            report = report + "\n" + text;            
        }
        context.getLogger().warning("Report: " + report);
        
        // Nome file
        String fileName = "report-" + System.currentTimeMillis() + ".txt";
        // Scrive bytes di report nel file
        byte[] bytes = report.getBytes(StandardCharsets.UTF_8);

        // Blob
        BlobContainerClient container = new BlobContainerClientBuilder()
                .connectionString(conn)
                .containerName("reports")
                .buildClient();
        container.createIfNotExists();
        container.getBlobClient(fileName).upload(new java.io.ByteArrayInputStream(bytes), bytes.length, true);

        context.getLogger().warning("Blob scritto: " + fileName);
    }
}