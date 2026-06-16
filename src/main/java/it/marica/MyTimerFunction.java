package it.marica;

import com.microsoft.azure.functions.ExecutionContext;
import com.microsoft.azure.functions.annotation.FunctionName;
import com.microsoft.azure.functions.annotation.TimerTrigger;

public class MyTimerFunction {
    //Definizione nome
    @FunctionName("MyTimerFunction")

    public void run (
        //schedule: espressione CRON - ogni 1 minuto
        @TimerTrigger(name="timerInfo", schedule ="0 */1 * * * *") String timerInfo,
        //Azure Functions passa alla funzione: logger già configurato, info sull'esecuzione, invocation ID, nome della function
        final ExecutionContext context
    ) {
        // Usa il logger di ExecutionContext
        context.getLogger().info("--- Timer trigger eseguito con ID: " + context.getInvocationId() + ",  alle: " + java.time.LocalDateTime.now());
        // Log del payload del trigger (opzionale)
        context.getLogger().info("--- Timer info: " + timerInfo);
    }

}