package com.loblaws.authorhistory;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** {@link ArticleSource} backed by the HackerRank jsonmock API, using the JDK HttpClient and Jackson. */
public class HackerRankArticleClient implements ArticleSource {

    public static final URI DEFAULT_BASE_URI = URI.create("https://jsonmock.hackerrank.com/api/");

    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private static final TypeReference<Page<User>> USER_PAGE = new TypeReference<>() { };
    private static final TypeReference<Page<Article>> ARTICLE_PAGE = new TypeReference<>() { };

    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private final ObjectMapper mapper = new ObjectMapper();
    private final URI baseUri;

    /** @param baseUri API root ending in {@code /}, e.g. {@link #DEFAULT_BASE_URI}. */
    public HackerRankArticleClient(URI baseUri) {
        this.baseUri = baseUri;
    }

    @Override
    public Page<User> fetchUsers(String username, int page) {
        return get("article_users?username=" + encode(username) + "&page=" + page, USER_PAGE);
    }

    @Override
    public Page<Article> fetchArticles(String author, int page) {
        return get("articles?author=" + encode(author) + "&page=" + page, ARTICLE_PAGE);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private <T> Page<T> get(String pathAndQuery, TypeReference<Page<T>> type) {
        URI uri = baseUri.resolve(pathAndQuery);
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                throw new ApiException("Unexpected HTTP status " + response.statusCode() + " from " + uri);
            }
            return mapper.readValue(response.body(), type);
        } catch (IOException e) { // includes timeouts and Jackson parse/mapping errors
            throw new ApiException("Request to " + uri + " failed", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException("Request to " + uri + " was interrupted", e);
        }
    }
}
