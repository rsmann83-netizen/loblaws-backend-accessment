package com.loblaws.authorhistory;

/** Source of paginated author data. Pages are 1-based. */
public interface ArticleSource {

    Page<User> fetchUsers(String username, int page);

    Page<Article> fetchArticles(String author, int page);
}
