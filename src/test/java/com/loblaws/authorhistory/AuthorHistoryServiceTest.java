package com.loblaws.authorhistory;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthorHistoryServiceTest {

    @Test
    @DisplayName("FR-1/FR-9: returns an empty history when the author has no profile and no articles")
    void returnsEmptyHistoryForUnknownAuthor() {
        var service = new AuthorHistoryService(FakeArticleSource.empty());

        assertEquals(List.of(), service.getAuthorHistory("nobody"));
    }

    @Test
    @DisplayName("FR-2/FR-3: adds the author's about text from article_users")
    void addsAboutFromUserProfile() {
        var service = new AuthorHistoryService(sourceWithUsers(new User("Java developer")));

        assertEquals(List.of("Java developer"), service.getAuthorHistory("epaga"));
    }

    @ParameterizedTest(name = "about = [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t\n"})
    @DisplayName("FR-3: skips the about text when it is null, empty or blank")
    void skipsBlankAbout(String about) {
        var service = new AuthorHistoryService(sourceWithUsers(new User(about)));

        assertEquals(List.of(), service.getAuthorHistory("epaga"));
    }

    @Test
    @DisplayName("FR-4/FR-5: adds article titles after the about text")
    void addsArticleTitlesAfterAbout() {
        var source = new FakeArticleSource(
                List.of(new Page<>(1, List.of(new User("about")))),
                List.of(new Page<>(1, List.of(new Article("Title A", null), new Article("Title B", null)))));
        var service = new AuthorHistoryService(source);

        assertEquals(List.of("about", "Title A", "Title B"), service.getAuthorHistory("epaga"));
    }

    @ParameterizedTest(name = "title = [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    @DisplayName("FR-6: falls back to story_title when title is null, empty or blank")
    void fallsBackToStoryTitle(String title) {
        var service = new AuthorHistoryService(sourceWithArticles(new Article(title, "Story")));

        assertEquals(List.of("Story"), service.getAuthorHistory("epaga"));
    }

    @ParameterizedTest(name = "title = [{0}], story_title = [{1}]")
    @CsvSource({
            ",",          // null, null
            "'', ''",     // empty, empty
            "' ', '\t'",  // blank, blank
            ", ''",       // null, empty
            "' ',"        // blank, null
    })
    @DisplayName("FR-7: skips the article when both title and story_title are null, empty or blank")
    void skipsArticleWithoutAnyTitle(String title, String storyTitle) {
        var service = new AuthorHistoryService(sourceWithArticles(new Article(title, storyTitle)));

        assertEquals(List.of(), service.getAuthorHistory("epaga"));
    }

    @Test
    @DisplayName("Edge 7: prefers title over story_title when both are present")
    void prefersTitleOverStoryTitle() {
        var service = new AuthorHistoryService(sourceWithArticles(new Article("Title", "Story")));

        assertEquals(List.of("Title"), service.getAuthorHistory("epaga"));
    }

    @Test
    @DisplayName("FR-8: fetches every article page up to total_pages and keeps page order")
    void fetchesAllArticlePages() {
        var source = new FakeArticleSource(
                List.of(new Page<>(0, List.of())),
                List.of(
                        new Page<>(3, List.of(new Article("A1", null), new Article("A2", null))),
                        new Page<>(3, List.of(new Article("B1", null))),
                        new Page<>(3, List.of(new Article(null, "C1")))));
        var service = new AuthorHistoryService(source);

        assertEquals(List.of("A1", "A2", "B1", "C1"), service.getAuthorHistory("epaga"));
    }

    @Test
    @DisplayName("A3: fetches every article_users page up to total_pages")
    void fetchesAllUserPages() {
        var source = new FakeArticleSource(
                List.of(
                        new Page<>(2, List.of(new User("About 1"))),
                        new Page<>(2, List.of(new User("About 2")))),
                List.of(new Page<>(0, List.of())));
        var service = new AuthorHistoryService(source);

        assertEquals(List.of("About 1", "About 2"), service.getAuthorHistory("epaga"));
    }

    @ParameterizedTest(name = "author = [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    @DisplayName("Edge 13: rejects a null or blank author without calling the source")
    void rejectsBlankAuthor(String author) {
        var source = FakeArticleSource.empty();
        var service = new AuthorHistoryService(source);

        assertThrows(IllegalArgumentException.class, () -> service.getAuthorHistory(author));
        assertEquals(List.of(), source.requests);
    }

    @Test
    @DisplayName("Edge 18: treats a page whose data is null as empty")
    void treatsNullDataAsEmpty() {
        var source = new FakeArticleSource(
                List.of(new Page<>(1, null)),
                List.of(
                        new Page<>(2, null),
                        new Page<>(2, List.of(new Article("B1", null)))));
        var service = new AuthorHistoryService(source);

        assertEquals(List.of("B1"), service.getAuthorHistory("epaga"));
    }

    @ParameterizedTest(name = "total_pages = {0}")
    @ValueSource(ints = {0, 1})
    @DisplayName("P-3: requests only page 1 of each endpoint when total_pages is 0 or 1")
    void requestsOnlyFirstPageWhenSinglePage(int totalPages) {
        var source = new FakeArticleSource(
                List.of(new Page<>(totalPages, List.of())),
                List.of(new Page<>(totalPages, List.of())));

        new AuthorHistoryService(source).getAuthorHistory("epaga");

        assertEquals(List.of("users:epaga:1", "articles:epaga:1"), source.requests);
    }

    @Test
    @DisplayName("P-5: uses total_pages from the first page even if later pages report more")
    void usesTotalPagesFromFirstPageOnly() {
        var source = new FakeArticleSource(
                List.of(new Page<>(0, List.of())),
                List.of(
                        new Page<>(2, List.of(new Article("A1", null))),
                        new Page<>(5, List.of(new Article("B1", null)))));

        var history = new AuthorHistoryService(source).getAuthorHistory("epaga");

        assertEquals(List.of("A1", "B1"), history);
        assertEquals(List.of("users:epaga:1", "articles:epaga:1", "articles:epaga:2"), source.requests);
    }

    @Test
    @DisplayName("Edge 9: an empty page in the middle adds nothing and fetching continues")
    void continuesPastEmptyPage() {
        var source = new FakeArticleSource(
                List.of(new Page<>(0, List.of())),
                List.of(
                        new Page<>(3, List.of(new Article("A1", null))),
                        new Page<>(3, List.of()),
                        new Page<>(3, List.of(new Article("C1", null)))));

        assertEquals(List.of("A1", "C1"), new AuthorHistoryService(source).getAuthorHistory("epaga"));
    }

    @Test
    @DisplayName("BR-5/BR-6: keeps duplicates and adds values unchanged")
    void keepsDuplicatesAndRawValues() {
        var service = new AuthorHistoryService(sourceWithArticles(
                new Article("  Same <p>title</p> ", null),
                new Article("  Same <p>title</p> ", null)));

        assertEquals(List.of("  Same <p>title</p> ", "  Same <p>title</p> "), service.getAuthorHistory("epaga"));
    }

    @Test
    @DisplayName("A7: an upstream failure fails the whole call instead of returning partial history")
    void propagatesSourceFailure() {
        var failure = new ApiException("boom");
        ArticleSource source = new ArticleSource() {
            @Override
            public Page<User> fetchUsers(String username, int page) {
                return new Page<>(0, List.of(new User("about")));
            }

            @Override
            public Page<Article> fetchArticles(String author, int page) {
                throw failure;
            }
        };

        var thrown = assertThrows(ApiException.class, () -> new AuthorHistoryService(source).getAuthorHistory("epaga"));

        assertSame(failure, thrown);
    }

    @Test
    @DisplayName("FR-9: returns an unmodifiable history")
    void returnsUnmodifiableHistory() {
        var history = new AuthorHistoryService(sourceWithUsers(new User("about"))).getAuthorHistory("epaga");

        assertThrows(UnsupportedOperationException.class, () -> history.add("x"));
    }

    private static FakeArticleSource sourceWithUsers(User... users) {
        return new FakeArticleSource(
                List.of(new Page<>(1, List.of(users))),
                List.of(new Page<>(0, List.of())));
    }

    private static FakeArticleSource sourceWithArticles(Article... articles) {
        return new FakeArticleSource(
                List.of(new Page<>(0, List.of())),
                List.of(new Page<>(1, List.of(articles))));
    }
}
