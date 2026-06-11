package com.myproject.testproject.config;


import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.springframework.amqp.core.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;

@Configuration
public class RabbitMQConfig {

//    public static final String EXCHANGE_NAME = "my.exchange";
//    public static final String QUEUE_NAME = "my.queue";
//    public static final String ROUTING_KEY = "my.routing.key";
//
//    public static final String DLX_EXCHANGE_NAME = "my.dlx.exchange";
//    public static final String DLQ_QUEUE_NAME = "my.dlq.queue";

    @Value("${spring.rabbitmq.host}")
    private String host;

    @Value("${spring.rabbitmq.port}")
    private int port;

    @Value("${spring.rabbitmq.username}")
    private String username;

    @Value("${spring.rabbitmq.password}")
    private String password;

    @Value("${spring.rabbitmq.client-id-prefix}")
    private String clientIdPrefix;

    @Bean
    public MqttConnectOptions mqttConnectionOptions() {
        MqttConnectOptions options = new MqttConnectOptions();

        options.setUserName(username);
        options.setPassword(password.toCharArray());

        options.setAutomaticReconnect(true);
        options.setCleanSession(false);
        options.setKeepAliveInterval(10);

        options.setMqttVersion(MqttConnectOptions.MQTT_VERSION_3_1_1);

        String myNodeName = clientIdPrefix + getLocalIp();
        String willTopic = "finance/status/" + myNodeName;
        options.setWill(willTopic, "DEAD".getBytes(), 1, false);

        return options;
    }

    @Bean
    public MqttClient mqttClient() throws Exception {
        String serverURI = String.format("tcp://%s:%d", host, port);
        String myNodeName = clientIdPrefix + getLocalIp();
        return new MqttClient(serverURI, myNodeName);
    }

    private String getLocalIp() {
        try {
            return InetAddress.getLocalHost().getHostAddress();

        } catch (UnknownHostException e) {
            return "unknown-node";
        }
    }


//    @Bean
//    public ConnectionFactory connectionFactory() {
//        CachingConnectionFactory factory = new CachingConnectionFactory();
//        factory.setHost(host);
//        factory.setPort(port);
//        factory.setUsername(username);
//        factory.setPassword(password);
//        factory.setPublisherConfirmType(CachingConnectionFactory.ConfirmType.CORRELATED);
//        factory.setPublisherReturns(true);
//        return factory;
//    }

    // Dead Letter Exchange & Queue
//    @Bean
//    public DirectExchange deadLetterExchange() {
//        return new DirectExchange(DLX_EXCHANGE_NAME);
//    }
//
//    @Bean
//    public Queue deadLetterQueue() {
//        return QueueBuilder.durable(DLQ_QUEUE_NAME).build();
//    }
//
//    @Bean
//    public Binding deadLetterBinding() {
//        return BindingBuilder.bind(deadLetterQueue()).to(deadLetterExchange()).with(ROUTING_KEY);
//    }
//
//    // Main Exchange, Queue, Binding
//    @Bean
//    public TopicExchange exchange() {
//        return new TopicExchange(EXCHANGE_NAME);
//    }
//
//    @Bean
//    public Queue queue() {
//        return QueueBuilder.durable(QUEUE_NAME)
//                .withArgument("x-dead-letter-exchange", DLX_EXCHANGE_NAME)
//                .withArgument("x-dead-letter-routing-key", ROUTING_KEY)
//                .build();
//    }
//
//    @Bean
//    public Binding binding(Queue queue, TopicExchange exchange) {
//        return BindingBuilder.bind(queue).to(exchange).with(ROUTING_KEY);
//    }
//
//    @Bean
//    public MessageConverter messageConverter() {
//        return new Jackson2JsonMessageConverter();
//    }
//
//    @Bean
//    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
//        RabbitTemplate template = new RabbitTemplate(connectionFactory);
//        template.setMessageConverter(messageConverter());
//        template.setMandatory(true);
//        return template;
//    }
//
//    @Bean
//    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(ConnectionFactory connectionFactory) {
//        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
//        factory.setConnectionFactory(connectionFactory);
//        factory.setMessageConverter(messageConverter());
//        factory.setAcknowledgeMode(AcknowledgeMode.MANUAL);
//        factory.setPrefetchCount(1);
//        return factory;
//    }
}
