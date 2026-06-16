package it.marica;

import java.util.*;
import com.microsoft.azure.functions.annotation.*;
import com.microsoft.azure.functions.*;

/**
 * Azure Functions with HTTP Trigger.
 */
public class MyHttpToQueue {
    /**
     * This function listens at endpoint "/api/MyHttpToQueue". Two ways to invoke it using "curl" command in bash:
     * 1. curl -d "HTTP Body" {your host}/api/MyHttpToQueue
     * 2. curl {your host}/api/MyHttpToQueue?name=HTTP%20Query
     */
    @FunctionName("MyHttpToQueue")
    public HttpResponseMessage run(
            @HttpTrigger(name = "req", methods = {HttpMethod.POST}, authLevel = AuthorizationLevel.ANONYMOUS) HttpRequestMessage<Optional<String>> request,
            // Binding di output verso la queue
         @QueueOutput(
             name = "msg",
             // Nome della queue su cui scrivere
            queueName = "myqueue",
             connection = "AzureWebJobsStorage"
         )

         OutputBinding<String> outputMessage,
         final ExecutionContext context
         ) {
        context.getLogger().warning("--- HttpToQueue invocata.");
        final String body = request.getBody().orElse(null);
        
        // Se manca il parametro, ritorna errore 400    
        //outputMessage.setValue("Messaggio da HTTP: " + body);
        if (body == null || body.isBlank()) {
            return request
                .createResponseBuilder(HttpStatus.BAD_REQUEST)
                .body("Body JSON mancante")
                .build();
            }
            // Scrive il body nella queue
            outputMessage.setValue(body);
            return request
                .createResponseBuilder(HttpStatus.OK)
                .body("Messaggio JSON inviato alla queue")
                .build();
        }
 
}
