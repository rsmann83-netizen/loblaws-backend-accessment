package com.loblaws.authorhistory;

import java.util.ArrayList;
import java.util.List;

import static com.loblaws.authorhistory.Paginator.fetchAll;

/** Builds an author's history from their profile and articles. */
public class AuthorHistoryService {

    private final ArticleSource source;

    public AuthorHistoryService(ArticleSource source) {
        this.source = source;
    }

    public List<String> getAuthorHistory(String author) {
        if (!hasText(author)) {
            throw new IllegalArgumentException("author must not be blank");
        }
        List<String> history = new ArrayList<>();
        addAbout(author, history);
        addTitles(author, history);
        return List.copyOf(history);
    }

    private void addAbout(String author, List<String> history) {
        for (User user : fetchAll(page -> source.fetchUsers(author, page))) {
            if (hasText(user.about())) {
                history.add(user.about());
            }
        }
    }

    private void addTitles(String author, List<String> history) {
        for (Article article : fetchAll(page -> source.fetchArticles(author, page))) {
            if (hasText(article.title())) {
                history.add(article.title());
            } else if (hasText(article.storyTitle())) {
                history.add(article.storyTitle());
            }
        }
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
