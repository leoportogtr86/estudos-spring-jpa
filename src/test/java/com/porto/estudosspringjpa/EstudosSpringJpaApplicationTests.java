package com.porto.estudosspringjpa;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.datasource.url=jdbc:h2:mem:security_test",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.h2.console.enabled=false",
    "app.cli.enabled=false",
    "server.address=127.0.0.1"
})
class EstudosSpringJpaApplicationTests {
    @LocalServerPort int port;
    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> request(String method, String path, String json) throws Exception {
        var body = json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json);
        return client.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/" + path))
                .header("Content-Type", "application/json").method(method, body).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void clientesProtectsCreation() throws Exception {
        var created = request("POST", "clientes", """
            {"nome":"synthetic-client","email":"test@example.invalid"}
            """);
        assertEquals(200, created.statusCode(), created.body());
        var match = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(created.body());
        assertTrue(match.find(), created.body());
        String id = match.group(1);
        var overwrite = request("POST", "clientes", """
            {"nome":"changed","email":"test@example.invalid"}
            """.strip().replaceFirst("\\{", "{\"id\":" + id + ","));
        assertEquals(400, overwrite.statusCode(), overwrite.body());
        assertTrue(request("GET", "clientes", null).body().contains("synthetic-client"));
        assertFalse(request("GET", "clientes", null).body().contains("changed"));

        assertEquals(2, request("DELETE", "clientes/" + id, null).statusCode() / 100);
        assertEquals("[]", request("GET", "clientes", null).body());
    }

    @Test
    void produtosProtectsCreation() throws Exception {
        var created = request("POST", "produtos", """
            {"nome":"synthetic-product","preco":5}
            """);
        assertEquals(200, created.statusCode(), created.body());
        var match = Pattern.compile("\"id\"\\s*:\\s*(\\d+)").matcher(created.body());
        assertTrue(match.find(), created.body());
        String id = match.group(1);
        var overwrite = request("POST", "produtos", """
            {"nome":"changed","preco":5}
            """.strip().replaceFirst("\\{", "{\"id\":" + id + ","));
        assertEquals(400, overwrite.statusCode(), overwrite.body());
        assertTrue(request("GET", "produtos", null).body().contains("synthetic-product"));
        assertFalse(request("GET", "produtos", null).body().contains("changed"));
    }
}
