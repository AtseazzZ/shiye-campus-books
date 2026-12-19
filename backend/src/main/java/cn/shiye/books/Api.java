package cn.shiye.books;

import static cn.shiye.books.Model.*;

import jakarta.servlet.http.HttpSession;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class Api {
    private final Market market;
    Api(Market market) { this.market = market; }

    private long current(HttpSession session) {
        if (session.getAttribute("userId") instanceof Long id) return id;
        throw new Problem(401, "会话已过期，请重新选择测试账号。");
    }
    private long actor(HttpSession session, long expected) {
        if (current(session) != expected) throw new Problem(409, "当前账号已切换，请刷新页面再操作。");
        return expected;
    }

    @GetMapping("/session")
    SessionInfo session(HttpSession session) {
        if (session.getAttribute("userId") == null) session.setAttribute("userId", 1L);
        return new SessionInfo(current(session), market.users(), CATEGORIES, QUALITIES);
    }

    @PostMapping(value="/session", consumes=MediaType.APPLICATION_JSON_VALUE)
    SessionInfo select(HttpSession session, @RequestBody SwitchUser choice) {
        if (market.users().stream().noneMatch(u -> u.id() == choice.userId()))
            throw new Problem(400, "请选择预置测试账号。");
        session.setAttribute("userId", choice.userId());
        return session(session);
    }

    @GetMapping("/books")
    Page books(HttpSession session, @RequestParam(defaultValue="") String q,
            @RequestParam(defaultValue="") String category, @RequestParam(defaultValue="all") String status,
            @RequestParam(defaultValue="new") String sort, @RequestParam(defaultValue="false") boolean mine,
            @RequestParam(defaultValue="1") int page) {
        return market.browse(current(session), q, category, status, sort, mine, page);
    }

    @GetMapping("/books/{id}")
    Book detail(HttpSession session, @PathVariable long id) { return market.get(current(session), id); }

    @GetMapping(value="/books/{id}/cover", produces=MediaType.IMAGE_JPEG_VALUE)
    byte[] cover(@PathVariable long id) { return market.cover(id); }

    @PostMapping("/books")
    @ResponseStatus(HttpStatus.CREATED)
    Book publish(HttpSession session, @RequestHeader("X-Account") long expected, @RequestBody Draft draft) {
        return market.publish(actor(session, expected), draft);
    }

    @GetMapping("/orders")
    List<Order> orders(HttpSession session) { return market.history(current(session)); }

    @PostMapping("/books/{id}/orders")
    @ResponseStatus(HttpStatus.CREATED)
    Order reserve(HttpSession session, @RequestHeader("X-Account") long expected, @PathVariable long id) {
        return market.reserve(actor(session, expected), id);
    }

    @PostMapping("/orders/{id}/cancel")
    Order cancel(HttpSession session, @RequestHeader("X-Account") long expected, @PathVariable long id) {
        return market.cancel(actor(session, expected), id);
    }
}
