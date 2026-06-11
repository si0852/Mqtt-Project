package com.myproject.testproject.config.redis;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;

@Configuration
public class RedisListenerConfig {

//    @Bean
//    public MessageListenerAdapter listenerAdapter(RedisExpiredEventListener redisExpiredEventListener) {
//        // 대장 노드의 만료/삭제 이벤트를 가로채서 처리할 리스너를 바인딩합니다.
//        return new MessageListenerAdapter(redisExpiredEventListener);
//    }

    @Bean
    public RedisMessageListenerContainer redisMessageListenerContainer(
            RedisConnectionFactory connectionFactory,
            RedisExpiredEventListener redisExpiredEventListener
    ) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);

        container.addMessageListener(redisExpiredEventListener, new PatternTopic("__keyevent@*__:del"));
        container.addMessageListener(redisExpiredEventListener, new PatternTopic("__keyevent@*__:expired"));
        return container;
    }
}
