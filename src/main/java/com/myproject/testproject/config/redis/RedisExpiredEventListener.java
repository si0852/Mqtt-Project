package com.myproject.testproject.config.redis;

import com.myproject.testproject.config.mqtt.MqttConnectionManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class RedisExpiredEventListener implements MessageListener {

    private final MqttConnectionManager mqttConnectionManager;
    private static final String TARGET_KEY = "finance:active:node";


    @Override
    public void onMessage(Message message, byte[] pattern) {
        String expiredKey = message.toString();

        if (expiredKey.contains(TARGET_KEY)) {
            log.error("[FAILOVER ALERT] 대장 WAS의 Redis 만료 감지! 내가 대장 승격을 시도하고 MQTT 연결을 개시합니다.");

            mqttConnectionManager.tryConnectAsActive();
        }
    }
}
