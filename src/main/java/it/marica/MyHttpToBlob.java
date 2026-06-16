package it.marica;

import java.util.*;
import com.microsoft.azure.functions.annotation.*;
import com.microsoft.azure.functions.*;

/**
 * Azure Functions with HTTP Trigger.
 */
public class MyHttpToBlob {
    /**
     * This function listens at endpoint "/api/MyHttpToBlob". Two ways to invoke it using "curl" command in bash:
     * 1. curl -d "HTTP Body" {your host}/api/MyHttpToBlob
     * 2. curl {your host}/api/MyHttpToBlob?name=HTTP%20Query
     */
    @FunctionName("MyHttpToBlob")
    public HttpResponseMessage run(
            @HttpTrigger(name = "req", methods = {HttpMethod.POST}, authLevel = AuthorizationLevel.ANONYMOUS) HttpRequestMessage<Optional<String>> request,
            @BlobOutput(
             name = "outputBlob",
             // Nome della queue su cui scrivere
            path = "mycontainer/myoutput.txt",
             connection = "AzureWebJobsStorage"
         )

         OutputBinding<String> outputBlob,
            final ExecutionContext context) {
        context.getLogger().info("HttpToBlob invocata.");

        // Parse query parameter
        
        String file = request.getBody().orElse(null);

        if (file == null) {
            return request.createResponseBuilder(HttpStatus.BAD_REQUEST)
            .body("File mancante.")
            .build();
        } 
        outputBlob.setValue(file);
        
            return request.createResponseBuilder(HttpStatus.OK)
            .body("Ricevuto il file: " + file)
            .build();
        
    }
}
