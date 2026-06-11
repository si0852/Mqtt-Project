package com.myproject.testproject.config.mqtt;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RBucket;
import org.redisson.api.RTopic;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.StringCodec;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

import java.net.InetAddress;
import java.net.UnknownHostException;

@Slf4j
@Component
@RequiredArgsConstructor
public class MqttConnectionManager {

    private final RedissonClient redissonClient;
    private final MqttClient mqttClient;
    private final MqttConnectOptions mqttConnectionOptions;

    private static final String REDIS_KEY = "finance:active:node";
    private static final String FAILOVER_TOPIC = "finance:failover:channel";

    @PostConstruct
    public void initFailoverListener() {
        try {
            RTopic topic = redissonClient.getTopic(FAILOVER_TOPIC, StringCodec.INSTANCE);

            topic.addListener(String.class, (channel, msg) -> {
                String myIp = null;
                try {
                    myIp = InetAddress.getLocalHost().getHostAddress();
                } catch (UnknownHostException e) {
                    throw new RuntimeException(e);
                }

                log.warn("[REDIS PUB/SUB ALERT] 대장 노드로부터 전파된 신호 수신: [{}]", msg);

                // 💡 [핵심 방어벽] 내가 보낸 다운 신호라면, 나는 어차피 죽어가는 중이므로 무시합니다.
                if (msg != null && msg.contains(myIp)) {
                    log.info("[SAFETY GUARD] 내가 송출한 셧다운 신호이므로 페일오버 경쟁에 참여하지 않고 퇴근합니다.");
                    return;
                }

                // 살아있는 다른 노드들만 이 라인에 도달하여 안전하게 빈집 털기를 시작합니다.
                tryConnectAsActive();
            });

            log.info("[INFRA READY] 무결점 RTopic 직통 페일오버 감시망 가동 완료.");
        }
        catch (Exception e) {
            log.error("리스너 초기화 실패: {}", e.getMessage());
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    public void tryConnectAsActive() {
        try {
            String myIp = InetAddress.getLocalHost().getHostAddress();
            RBucket<String> bucket = redissonClient.getBucket(REDIS_KEY, StringCodec.INSTANCE);

            // 💡 [가독성 튜닝] 만약 내가 이미 Redis 상에 대장으로 등록되어 있고, MQTT도 잘 붙어있다면?
            if (myIp.equals(bucket.get()) && mqttClient.isConnected()) {
                log.info("[MAINTAINACTIVE] 부하 노드의 변화가 있었으나, 내가 여전히 온전한 Active 대장입니다. 권한을 유지합니다.");
                return; // 굳이 밑으로 내려가서 setIfAbsent를 찌르거나 Standby 로그를 찍지 않고 조용히 종료!
            }

            // 아래는 빈집이거나 진짜 페일오버 상황일 때만 실행됩니다.
            boolean isHit = bucket.setIfAbsent(myIp);
            if (isHit) {
                log.info("[HIT SUCCESS] Redis 락 선점 성공. 내가 Active WAS입니다. MQTT 커넥션을 활성화합니다. IP: {}", myIp);
                connectMqtt();
            } else {
                String currentLeaderIp = bucket.get();
                log.info("[STANDBY MODE] 선점 실패. 현재 Active WAS는 [{}] 입니다. MQTT 연결 없이 대기합니다.", currentLeaderIp);

                if (mqttClient != null && mqttClient.isConnected()) {
                    mqttClient.disconnect();
                }
            }
        } catch (Exception e) {
            log.error("[CONNECTION ERROR] 상태 제어 및 MQTT 연결 중 예외 발생: {}", e.getMessage(), e);
        }
    }

    private void connectMqtt() throws Exception {
        if (!mqttClient.isConnected()) {
            mqttClient.connect(mqttConnectionOptions);
            mqttClient.subscribe("finance/gateway/v1", 1);
            log.info("[MQTT CONNECTED] 금융 Gateway MQTT 브로커와 유일한 세션 연결 완료.");
        }
    }

    @PreDestroy
    public void releaseLockOnShutdown() {
        try {
            String myIp = InetAddress.getLocalHost().getHostAddress();
            RBucket<String> bucket = redissonClient.getBucket(REDIS_KEY, StringCodec.INSTANCE);

            if (myIp.equals(bucket.get())) {
                bucket.delete(); // 락 해제

                // 퇴근하면서 내 IP를 실어서 확실하게 방송 송출
                RTopic topic = redissonClient.getTopic(FAILOVER_TOPIC, StringCodec.INSTANCE);
                topic.publish("LEADER_DOWN:" + myIp);

                log.info("[SHUTDOWN] Active 권한 반납 및 페일오버 방송 송출 완료. IP: {}", myIp);
                if (mqttClient.isConnected()) {
                    mqttClient.disconnect();
                }
            }
        } catch (Exception e) {
            log.error("종료 처리 중 에러: {}", e.getMessage());
        }
    }
}