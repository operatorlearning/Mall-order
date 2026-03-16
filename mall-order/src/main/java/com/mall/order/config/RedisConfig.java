package com.mall.order.config;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis配置类
 * 配置序列化方式、Lua脚本等
 */
@Configuration
@EnableCaching
public class RedisConfig {

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(factory);

        ObjectMapper om = new ObjectMapper();
        om.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);
        om.activateDefaultTyping(LaissezFaireSubTypeValidator.instance,
                ObjectMapper.DefaultTyping.NON_FINAL);
        // 支持 Java 8 日期时间类型 (LocalDateTime等)
        om.registerModule(new JavaTimeModule());
        om.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        Jackson2JsonRedisSerializer<Object> jsonSerializer =
                new Jackson2JsonRedisSerializer<>(om, Object.class);
        StringRedisSerializer stringSerializer = new StringRedisSerializer();

        template.setKeySerializer(stringSerializer);
        template.setHashKeySerializer(stringSerializer);
        template.setValueSerializer(jsonSerializer);
        template.setHashValueSerializer(jsonSerializer);
        template.afterPropertiesSet();
        return template;
    }

    /**
     * 库存扣减Lua脚本 - 保证原子性
     * KEYS[1]: 库存key
     * ARGV[1]: 扣减数量
     * 返回: 1-成功, 0-库存不足
     */
    @Bean
    public DefaultRedisScript<Long> stockDecrScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(
                "local stock = tonumber(redis.call('get', KEYS[1]))\n" +
                "if stock == nil then return -1 end\n" +
                "local num = tonumber(ARGV[1])\n" +
                "if stock >= num then\n" +
                "    redis.call('decrby', KEYS[1], num)\n" +
                "    return 1\n" +
                "end\n" +
                "return 0"
        );
        script.setResultType(Long.class);
        return script;
    }

    /**
     * 限流Lua脚本 - 滑动窗口限流
     * KEYS[1]: 限流key
     * ARGV[1]: 限流阈值
     * ARGV[2]: 窗口时间(秒)
     * 返回: 1-允许, 0-限流
     */
    @Bean
    public DefaultRedisScript<Long> rateLimitScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setScriptText(
                "local key = KEYS[1]\n" +
                "local limit = tonumber(ARGV[1])\n" +
                "local window = tonumber(ARGV[2])\n" +
                "local current = tonumber(redis.call('get', key) or '0')\n" +
                "if current + 1 > limit then\n" +
                "    return 0\n" +
                "else\n" +
                "    redis.call('incr', key)\n" +
                "    if current == 0 then\n" +
                "        redis.call('expire', key, window)\n" +
                "    end\n" +
                "    return 1\n" +
                "end"
        );
        script.setResultType(Long.class);
        return script;
    }
}
