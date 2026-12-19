package cn.shiye.books;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "spring.datasource.url=jdbc:mysql://${DB_HOST:127.0.0.1}:${DB_PORT:3306}/campus_leaf_test?createDatabaseIfNotExist=true&characterEncoding=utf8&connectionTimeZone=%2B08:00&forceConnectionTimeZoneToSession=true&allowPublicKeyRetrieval=true&useSSL=false")
@EnabledIfEnvironmentVariable(named="RUN_MYSQL_TESTS", matches="true")
@AutoConfigureMockMvc
class MarketTest {
    @Autowired Market market;
    @Autowired JdbcTemplate db;
    @Autowired MockMvc mvc;
    private Model.Draft draft(String title, String price) {
        return new Model.Draft(title, "测试作者", "图论课", "专业教材", "八成新", price, "书角微卷", null);
    }
    private int active(long id) {
        return db.queryForObject("SELECT COUNT(*) FROM reservation WHERE book_id=? AND cancelled_at IS NULL", Integer.class, id);
    }
    @Test void publishSearchAndValidation() {
        long before = db.queryForObject("SELECT COUNT(*) FROM book", Long.class);
        for (String p : List.of("0", "-1", "10000", "10.001", "", "0.00001", "1E1")) {
            assertThatThrownBy(() -> market.publish(2,draft("测试",p))).isInstanceOf(Problem.class);
        }
        assertThatThrownBy(() -> market.publish(2,draft("  ","6"))).hasMessageContaining("书名");
        assertThat(db.queryForObject("SELECT COUNT(*) FROM book",Long.class)).isEqualTo(before);
        for (String price : List.of("0.01", "9999.99")) {
            var book = market.publish(2, draft("离散数学_100%", price));
            for (String q : List.of("_100%", "测试作者", "图论课")) {
                assertThat(market.browse(1,q,"专业教材","available","new",false,1).items()).contains(book);
            }
            assertThat(market.browse(1,"离散数学_100%","","all","new",true,1).items()).doesNotContain(book);
            assertThatThrownBy(() -> market.reserve(2, book.id())).hasMessageContaining("自己");
        }
    }
    @Test void cancelAndLateRepeat() {
        long id = market.publish(2,draft("预留测试","5.5")).id();
        var first = market.reserve(1,id);
        assertThat(first.book().reservedByMe()).isTrue();
        assertThatThrownBy(() -> market.reserve(1,id)).hasMessageContaining("已被预留");
        assertThatThrownBy(() -> market.cancel(3,first.id())).hasMessageContaining("本人");
        assertThatThrownBy(() -> market.cancel(2,first.id())).hasMessageContaining("本人");
        assertThat(active(id)).isOne();
        assertThat(market.cancel(1,first.id()).book().available()).isTrue();
        var second = market.reserve(3,id);
        assertThatThrownBy(() -> market.cancel(1,first.id())).hasMessageContaining("已取消");
        assertThat(market.history(1)).anyMatch(o -> o.id()==first.id() && o.cancelledAt()!=null);
        assertThat(market.history(3)).contains(second);
        assertThat(active(id)).isOne();
    }
    @Test void simultaneousBuyers() throws Exception {
        var pool = Executors.newFixedThreadPool(8);
        try {
            for(int round=0;round<5;round++) {
                long id=market.publish(2,draft("并发预留","1")).id();
                var gate=new CyclicBarrier(8);
                var futures=new java.util.ArrayList<Future<Integer>>();
                for(int i=0;i<8;i++) {
                    long buyer=i%2==0 ? 1L : 3L;
                    futures.add(pool.submit(() -> {
                        gate.await(10,TimeUnit.SECONDS);
                        try { market.reserve(buyer,id); return 201; }
                        catch (Problem e) { return e.status; }
                    }));
                }
                var outcomes=new java.util.ArrayList<Integer>();
                for(var f:futures) outcomes.add(f.get(20,TimeUnit.SECONDS));
                assertThat(outcomes).containsOnlyOnce(201).containsOnly(201,409);
                assertThat(active(id)).isOne();
            }
        } finally { pool.shutdownNow(); }
    }
    @Test void apiSessionAndOwnership() throws Exception {
        var session = new MockHttpSession();
        mvc.perform(get("/api/orders").session(session)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/session").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.userId").value(1));
        mvc.perform(post("/api/session").session(session).contentType("application/json").content("{\"userId\":99}"))
            .andExpect(status().isBadRequest());
        long id=market.publish(2,draft("身份测试","12")).id();
        mvc.perform(post("/api/books/"+id+"/orders").session(session).header("X-Account",3)).andExpect(status().isConflict());
        mvc.perform(post("/api/books/"+id+"/orders").session(session).header("X-Account",1)).andExpect(status().isCreated());
        long order=market.history(1).get(0).id();
        mvc.perform(post("/api/session").session(session).contentType("application/json").content("{\"userId\":3}"))
            .andExpect(status().isOk());
        mvc.perform(post("/api/orders/"+order+"/cancel").session(session).header("X-Account",3)).andExpect(status().isForbidden());
        assertThat(active(id)).isOne();
    }
}
