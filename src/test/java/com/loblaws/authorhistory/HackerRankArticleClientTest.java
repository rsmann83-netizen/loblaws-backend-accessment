package com.loblaws.authorhistory;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HackerRankArticleClientTest {

    private final StubServer server = new StubServer();
    private final HackerRankArticleClient client = new HackerRankArticleClient(server.baseUri());

    @AfterEach
    void stopServer() {
        server.close();
    }

    @Test
    @DisplayName("FR-2: GETs article_users for the username and page, and maps the response")
    void fetchesUsers() {
        server.respond(200, """
                {"page":2,"per_page":10,"total":11,"total_pages":2,
                 "data":[{"id":1,"username":"epaga","about":"Java developer"}]}""");

        Page<User> page = client.fetchUsers("epaga", 2);

        assertEquals(new Page<>(2, List.of(new User("Java developer"))), page);
        assertEquals("/api/article_users", server.lastRequest().getPath());
        assertEquals("username=epaga&page=2", server.lastRequest().getRawQuery());
    }

    @Test
    @DisplayName("FR-4: GETs articles for the author and page, and maps the response")
    void fetchesArticles() {
        server.respond(200, """
                {"page":1,"per_page":10,"total":2,"total_pages":1,
                 "data":[{"title":"A","story_title":null,"author":"epaga"},
                         {"title":null,"story_title":"B","num_comments":3}]}""");

        Page<Article> page = client.fetchArticles("epaga", 1);

        assertEquals(new Page<>(1, List.of(new Article("A", null), new Article(null, "B"))), page);
        assertEquals("/api/articles", server.lastRequest().getPath());
        assertEquals("author=epaga&page=1", server.lastRequest().getRawQuery());
    }

    @Test
    @DisplayName("Edge 10/11: missing fields map to null or empty, unknown fields are ignored")
    void toleratesMissingAndUnknownFields() {
        server.respond(200, """
                {"total_pages":1,"extra":true,"data":[{"id":7}]}""");
        assertEquals(new Page<>(1, List.of(new Article(null, null))), client.fetchArticles("epaga", 1));

        server.respond(200, "{}");
        assertEquals(new Page<>(0, List.of()), client.fetchUsers("epaga", 1));
    }

    @ParameterizedTest(name = "status {0}")
    @ValueSource(ints = {301, 400, 404, 500, 503})
    @DisplayName("Edge 14: a non-2xx status throws ApiException with the status and URL")
    void rejectsNon2xxStatus(int status) {
        server.respond(status, "{}");

        var e = assertThrows(ApiException.class, () -> client.fetchArticles("epaga", 1));

        assertTrue(e.getMessage().contains(String.valueOf(status)), e.getMessage());
        assertTrue(e.getMessage().contains(server.baseUri() + "articles?author=epaga&page=1"), e.getMessage());
    }

    @ParameterizedTest(name = "body = [{0}]")
    @ValueSource(strings = {"not json", "{\"total_pages\":", "[]", "{\"data\":\"oops\"}"})
    @DisplayName("Edge 15: malformed or unexpected JSON throws ApiException wrapping the cause")
    void rejectsMalformedJson(String body) {
        server.respond(200, body);

        var e = assertThrows(ApiException.class, () -> client.fetchUsers("epaga", 1));

        assertInstanceOf(IOException.class, e.getCause());
    }

    @Test
    @DisplayName("Edge 16: a network failure throws ApiException wrapping the cause")
    void wrapsNetworkFailure() {
        StubServer stopped = new StubServer();
        stopped.close();
        var unreachable = new HackerRankArticleClient(stopped.baseUri());

        var e = assertThrows(ApiException.class, () -> unreachable.fetchArticles("epaga", 1));

        assertInstanceOf(IOException.class, e.getCause());
    }

    @Test
    @DisplayName("Edge 17: an interrupted request restores the interrupt flag and throws ApiException")
    void restoresInterruptFlag() {
        server.respond(200, "{}");
        Thread.currentThread().interrupt();

        var e = assertThrows(ApiException.class, () -> client.fetchArticles("epaga", 1));

        assertTrue(Thread.interrupted(), "interrupt flag should be restored"); // also clears it
        assertInstanceOf(InterruptedException.class, e.getCause());
    }

    @ParameterizedTest(name = "[{0}] -> [{1}]")
    @CsvSource(delimiter = '|', value = {
            "john doe     | john+doe",
            "a&page=9     | a%26page%3D9",
            "José         | Jos%C3%A9"
    })
    @DisplayName("FR-10 / Edge 12: URL-encodes the author in both endpoints")
    void encodesAuthor(String author, String encoded) {
        server.respond(200, "{}");

        client.fetchUsers(author, 1);
        assertEquals("username=" + encoded + "&page=1", server.lastRequest().getRawQuery());

        client.fetchArticles(author, 1);
        assertEquals("author=" + encoded + "&page=1", server.lastRequest().getRawQuery());
    }
}
