package com.atelier.community;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"server.address=127.0.0.1", "atelier.frontend-origins=http://localhost:5173"})
class CommunityHttpTest {
    @Value("${local.server.port}") int port;

    @Test
    void servesPublicPagesAndRejectsAnonymousWrites() throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            String base = "http://127.0.0.1:" + port;
            for (String path : new String[]{"/posts", "/faqs", "/notices?page=0&size=10",
                    "/home/feed", "/home/artists", "/home/highlights", "/contests", "/studios", "/exhibitions"}) {
                var request = HttpRequest.newBuilder(URI.create(base + path))
                        .header("Origin", "http://localhost:5173").GET().build();
                var response = client.send(request, HttpResponse.BodyHandlers.ofString());
                assertThat(response.statusCode()).isEqualTo(200);
                assertThat(response.headers().firstValue("Access-Control-Allow-Origin"))
                        .contains("http://localhost:5173");
            }
            var request = HttpRequest.newBuilder(URI.create(base + "/posts"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"title\":\"test\",\"description\":\"test\"}"))
                    .build();
            assertThat(client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(401);
        }
    }
}
