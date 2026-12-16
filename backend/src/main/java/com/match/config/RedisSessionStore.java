package com.match.config;

import cn.dev33.satoken.dao.SaTokenDaoForRedisTemplate;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

/** Keep Sa-Token's serializer and key format. Redis 5 lacks SET XX KEEPTTL (added in 6). */
@Component
@Profile("!test | redis-test")
public class RedisSessionStore extends SaTokenDaoForRedisTemplate {
    // One atomic operation: no timeout extension, and a concurrent logout cannot recreate the key.
    private static final DefaultRedisScript<Long> UPDATE = new DefaultRedisScript<>("""
            local ttl = redis.call('PTTL', KEYS[1])
            if ttl == -1 then
                redis.call('SET', KEYS[1], ARGV[1], 'XX')
            elseif ttl > 0 then
                redis.call('SET', KEYS[1], ARGV[1], 'XX', 'PX', ttl)
            else
                return 0
            end
            return 1
            """, Long.class);

    @Override
    public void setStringAndKeepTTL(String finalKey, String value) {
        stringRedisTemplate.execute(UPDATE, List.of(finalKey), value);
    }
}
