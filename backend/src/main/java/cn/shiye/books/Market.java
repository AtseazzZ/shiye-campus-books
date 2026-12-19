package cn.shiye.books;

import static cn.shiye.books.Model.*;

import java.math.BigDecimal;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class Market {
    private final JdbcTemplate db;
    Market(JdbcTemplate db) { this.db = db; }

    List<User> users() {
        return db.query("SELECT id, nickname FROM campus_user ORDER BY id",
                (r, i) -> new User(r.getLong(1), r.getString(2)));
    }

    // Active reservations are the single source of truth for availability.
    private static final String BOOK_FIELDS = """
            b.id, b.seller_id, u.nickname, b.title, b.author, b.course, b.category,
            b.quality, b.price, b.note, b.published_at, b.artwork, b.cover IS NOT NULL has_cover,
            a.buyer_id active_buyer
            """;
    private static final String BOOK_FROM = """
             FROM book b JOIN campus_user u ON u.id=b.seller_id
             LEFT JOIN reservation a ON a.active_book_id=b.id
            """;
    private RowMapper<Book> mapper(long userId) {
        return (r, row) -> {
            long id = r.getLong("id");
            String art = r.getString("artwork");
            String cover = r.getBoolean("has_cover") ? "/api/books/" + id + "/cover"
                    : (art == null ? null : "/covers/" + art + ".webp");
            Long buyer = r.getObject("active_buyer", Long.class);
            return new Book(id, new User(r.getLong("seller_id"), r.getString("nickname")),
                    r.getString("title"), r.getString("author"), r.getString("course"),
                    r.getString("category"), r.getString("quality"), r.getBigDecimal("price"),
                    r.getString("note"), cover, r.getTimestamp("published_at").toLocalDateTime(),
                    buyer == null, buyer != null && buyer == userId);
        };
    }

    @Transactional(readOnly = true)
    public Page browse(long userId, String q, String category, String status, String sort, boolean mine, int page) {
        StringBuilder where = new StringBuilder(" WHERE 1=1");
        var values = new ArrayList<Object>();
        q = q.strip();
        if (q.length() > 80 || page < 1 || page > 1000000) throw new Problem(400, "请检查搜索词长度和页码。");
        if (!q.isEmpty()) {
            where.append(" AND (LOCATE(?, b.title)>0 OR LOCATE(?, b.author)>0 OR LOCATE(?, b.course)>0)");
            values.addAll(List.of(q, q, q));
        }
        if (!category.isBlank()) {
            if (!CATEGORIES.contains(category)) throw new Problem(400, "请选择有效分类。");
            where.append(" AND b.category=?");
            values.add(category);
        }
        if (mine) { where.append(" AND b.seller_id=?"); values.add(userId); }
        where.append(switch (status) {
            case "available" -> " AND a.id IS NULL";
            case "reserved" -> " AND a.id IS NOT NULL";
            case "all" -> "";
            default -> throw new Problem(400, "无效的书籍状态。");
        });
        String sorting = switch (sort) {
            case "low" -> "b.price ASC,";
            case "high" -> "b.price DESC,";
            case "new" -> "";
            default -> throw new Problem(400, "无效的排序方式。");
        };
        long total = db.queryForObject("SELECT COUNT(*)" + BOOK_FROM + where, Long.class, values.toArray());
        values.add((page - 1) * 15);
        var books = db.query("SELECT " + BOOK_FIELDS + BOOK_FROM + where + " ORDER BY " + sorting
                + "b.published_at DESC, b.id DESC LIMIT 15 OFFSET ?", mapper(userId), values.toArray());
        return new Page(books, total);
    }

    Book get(long user, long id) {
        return db.query("SELECT " + BOOK_FIELDS + BOOK_FROM + " WHERE b.id=?", mapper(user), id)
                .stream().findFirst().orElseThrow(() -> new Problem(404, "未找到这本书。"));
    }

    byte[] cover(long id) {
        return db.query("SELECT cover FROM book WHERE id=? AND cover IS NOT NULL", (r, i) -> r.getBytes(1), id)
                .stream().findFirst().orElseThrow(() -> new Problem(404, "封面不存在。"));
    }

    private String text(String value, String name, int max, boolean required) {
        String s = value == null ? "" : value.strip();
        if (required && s.isBlank()) throw new Problem(400, "请填写" + name + "。");
        if (s.length() > max) throw new Problem(400, name + "不能超过 " + max + " 个字符。");
        return s;
    }

    private long insert(String sql, Object... args) {
        var key = new GeneratedKeyHolder();
        db.update(c -> {
            var st = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) st.setObject(i + 1, args[i]);
            return st;
        }, key);
        return key.getKey().longValue();
    }

    @Transactional
    public Book publish(long user, Draft draft) {
        String title = text(draft.title(), "书名", 80, true);
        String author = text(draft.author(), "作者", 50, true);
        String category = text(draft.category(), "分类", 16, true);
        String quality = text(draft.quality(), "成色", 12, true);
        if (!CATEGORIES.contains(category)) throw new Problem(400, "请选择有效分类。");
        if (!QUALITIES.contains(quality)) throw new Problem(400, "请选择有效成色。");
        String price = text(draft.price(), "价格", 16, true);
        if (!price.matches("[0-9]{1,4}(\\.[0-9]{1,2})?") || new BigDecimal(price).signum() <= 0)
            throw new Problem(400, "价格应在 0.01 到 9999.99 元之间，最多两位小数。");
        long id = insert("""
                INSERT INTO book(seller_id,title,author,course,category,quality,price,note,cover)
                VALUES (?,?,?,?,?,?,?,?,?)
                """, user, title, author, text(draft.course(), "课程", 50, false), category, quality,
                new BigDecimal(price), text(draft.note(), "书籍描述", 500, false), Cover.read(draft.cover()));
        return get(user, id);
    }

    private List<Order> orders(long user, Long orderId) {
        String sql = "SELECT r.id order_id, r.placed_at, r.cancelled_at, " + BOOK_FIELDS + BOOK_FROM
                + " JOIN reservation r ON r.book_id=b.id WHERE r.buyer_id=?"
                + (orderId == null ? "" : " AND r.id=?") + " ORDER BY r.placed_at DESC, r.id DESC";
        var bookMapper = mapper(user);
        return db.query(sql, (r, i) -> {
            Timestamp end = r.getTimestamp("cancelled_at");
            return new Order(r.getLong("order_id"), bookMapper.mapRow(r, i),
                    r.getTimestamp("placed_at").toLocalDateTime(), end == null ? null : end.toLocalDateTime());
        }, orderId == null ? new Object[]{user} : new Object[]{user, orderId});
    }

    List<Order> history(long user) { return orders(user, null); }

    @Transactional
    public Order reserve(long user, long bookId) {
        var seller = db.query("SELECT seller_id FROM book WHERE id=? FOR UPDATE", (r, i) -> r.getLong(1), bookId)
                .stream().findFirst().orElseThrow(() -> new Problem(404, "未找到这本书。"));
        if (seller == user) throw new Problem(409, "不能预留自己发布的书籍。");
        try {
            long order = insert("INSERT INTO reservation(book_id, buyer_id) VALUES(?,?)", bookId, user);
            return orders(user, order).get(0);
        } catch (DuplicateKeyException e) {
            throw new Problem(409, "这本书已被预留，无法重复下单。");
        }
    }

    @Transactional
    public Order cancel(long user, long orderId) {
        // Always target the original order, never the current reservation of the book.
        int count = db.update("""
                UPDATE reservation SET cancelled_at=CURRENT_TIMESTAMP(3)
                WHERE id=? AND buyer_id=? AND cancelled_at IS NULL
                """, orderId, user);
        if (count == 0) {
            var owner = db.query("SELECT buyer_id FROM reservation WHERE id=?", (r, i) -> r.getLong(1), orderId)
                    .stream().findFirst().orElseThrow(() -> new Problem(404, "订单不存在。"));
            if (owner != user) throw new Problem(403, "只有下单的买家本人可以取消订单。");
            throw new Problem(409, "该订单已取消，无需重复操作。");
        }
        return orders(user, orderId).get(0);
    }
}
