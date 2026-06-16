package it.marica.EXE_Function_LLM;

import com.microsoft.azure.functions.annotation.*;
import com.microsoft.azure.functions.*;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

public class MyFunction_DB {

    //Metodo per inserire nel DB
    public void inserisciReport(String prompt, String answer, int tokens, ExecutionContext context) {

        String dbUrl = "jdbc:mysql://localhost:3306/mydb_llm";
        String dbUser = "root";
        String dbPassword = "0_mysql_1";

        try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
             PreparedStatement stmt = conn.prepareStatement(
                     "INSERT INTO llm_history (prompt, response, tokens) VALUES (?, ?, ?)")
        ) {

            stmt.setString(1, prompt);
            stmt.setString(2, answer);
            stmt.setInt(3, tokens);

            stmt.executeUpdate();

            context.getLogger().info("Salvato su MySQL");

        } catch (Exception dbEx) {
            context.getLogger().warning("Errore DB: " + dbEx.getMessage());
        }
    }

    //FUNCTION: somma tokens
    @FunctionName("GetTotalTokens")
    public HttpResponseMessage getTotalTokens(
            @HttpTrigger(
                    name = "req",
                    methods = {HttpMethod.GET},
                    authLevel = AuthorizationLevel.ANONYMOUS)
            HttpRequestMessage<String> request,
            final ExecutionContext context
    ) {

        try {
            String dbUrl = "jdbc:mysql://localhost:3306/mydb_llm";
            String dbUser = "root";
            String dbPassword = "0_mysql_1";

            int total = 0;

            try (Connection conn = DriverManager.getConnection(dbUrl, dbUser, dbPassword);
                 PreparedStatement stmt = conn.prepareStatement(
                         "SELECT SUM(tokens) AS total_tokens FROM llm_history");
                 ResultSet rs = stmt.executeQuery()
            ) {

                if (rs.next()) {
                    total = rs.getInt("total_tokens");
                }
            }

            return request.createResponseBuilder(HttpStatus.OK)
                    .header("Content-Type", "application/json")
                    .body("{ \"total_tokens\": " + total + " }")
                    .build();

        } catch (Exception e) {
            context.getLogger().severe("ERROR: " + e.getMessage());

            return request.createResponseBuilder(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(e.getMessage())
                    .build();
        }
    }
}