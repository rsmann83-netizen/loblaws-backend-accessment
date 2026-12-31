package com.loblaws.authorhistory;

import java.util.ArrayList;
import java.util.List;

/** In-memory {@link ArticleSource} that serves pre-built pages and records each request. */
final class FakeArticleSource implements ArticleSource {

    private final List<Page<User>> userPages;
    private final List<Page<Article>> articlePages;
    final List<String> requests = new ArrayList<>();

    FakeArticleSource(List<Page<User>> userPages, List<Page<Article>> articlePages) {
        this.userPages = userPages;
        this.articlePages = articlePages;
    }

    static FakeArticleSource empty() {
        return new FakeArticleSource(List.of(new Page<>(0, List.of())), List.of(new Page<>(0, List.of())));
    }

    @Override
    public Page<User> fetchUsers(String username, int page) {
        requests.add("users:" + username + ":" + page);
        return userPages.get(page - 1);
    }

    @Override
    public Page<Article> fetchArticles(String author, int page) {
        requests.add("articles:" + author + ":" + page);
        return articlePages.get(page - 1);
    }
}
