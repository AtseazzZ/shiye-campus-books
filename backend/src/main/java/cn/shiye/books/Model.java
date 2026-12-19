package cn.shiye.books;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

final class Model {
    private Model() {}
    static final List<String> CATEGORIES = List.of("专业教材", "考试考证", "文学小说", "人文社科", "艺术设计", "其他");
    static final List<String> QUALITIES = List.of("全新", "九成新", "八成新", "七成新", "六成及以下");

    record User(long id, String name) {}
    record SessionInfo(long userId, List<User> users, List<String> categories, List<String> qualities) {}
    record SwitchUser(long userId) {}
    record Draft(String title, String author, String course, String category, String quality,
                 String price, String note, String cover) {}
    record Book(long id, User seller, String title, String author, String course, String category,
                String quality, BigDecimal price, String note, String cover, LocalDateTime publishedAt,
                boolean available, boolean reservedByMe) {}
    record Order(long id, Book book, LocalDateTime placedAt, LocalDateTime cancelledAt) {}
    record Page(List<Book> items, long total) {}
}
