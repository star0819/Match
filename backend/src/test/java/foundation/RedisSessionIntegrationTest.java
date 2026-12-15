package foundation;

import static org.assertj.core.api.Assertions.assertThat;

import cn.dev33.satoken.dao.SaTokenDao;
import cn.dev33.satoken.dao.SaTokenDaoForRedisTemplate;
import com.match.MatchApplication;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.ActiveProfiles;

/** Opt in only with a dedicated Redis instance bound to loopback. */
@EnabledIfEnvironmentVariable(named = "MATCH_TEST_REDIS_PORT", matches = "[1-9][0-9]{0,4}")
@SpringBootTest(classes = MatchApplication.class, properties = {
        "spring.data.redis.url=redis://127.0.0.1:${MATCH_TEST_REDIS_PORT}/0",
        "spring.datasource.url=jdbc:h2:mem:match_redis;MODE=Oracle"
})
@ActiveProfiles({"test", "redis-test"})
class RedisSessionIntegrationTest {

    @Autowired SaTokenDao dao;
    @Autowired StringRedisTemplate redis;

    @Test
    void sessionDataUsesRedisAndExpires() {
        var store = (SaTokenDaoForRedisTemplate) dao;
        String key = "match:session-probe:" + UUID.randomUUID();
        try {
            store.set(key, "ok", 60);
            assertThat(redis.opsForValue().get(store.wrapKey(key))).isEqualTo("ok");
            String redisKey = store.wrapKey(key);
            // Use a non-round TTL shorter than the initial one to catch timeout resets.
            redis.expire(redisKey, Duration.ofMillis(45_234));
            long before = redis.getExpire(redisKey, TimeUnit.MILLISECONDS);
            store.update(key, "updated");
            assertThat(store.get(key)).isEqualTo("updated");
            assertThat(redis.getExpire(redisKey, TimeUnit.MILLISECONDS)).isBetween(1L, before);
            store.delete(key);
            store.update(key, "not-resurrected");
            assertThat(store.get(key)).isNull();
            store.set(key, "persistent", -1);
            store.update(key, "new");
            assertThat(store.get(key)).isEqualTo("new");
            assertThat(store.getTimeout(key)).isEqualTo(-1L);
        } finally {
            store.delete(key);
        }
        assertThat(redis.hasKey(store.wrapKey(key))).isFalse();
    }
}
