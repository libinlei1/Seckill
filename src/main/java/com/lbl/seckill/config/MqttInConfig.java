package com.lbl.seckill.config;

import com.lbl.seckill.service.SeckillService;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.integration.channel.DirectChannel;
import org.springframework.integration.config.EnableIntegration;
import org.springframework.integration.core.MessageProducer;
import org.springframework.integration.mqtt.core.DefaultMqttPahoClientFactory;
import org.springframework.integration.mqtt.core.MqttPahoClientFactory;
import org.springframework.integration.mqtt.inbound.MqttPahoMessageDrivenChannelAdapter;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageHandler;
import org.springframework.util.StringUtils;

/**
 * @ClassName: MqttInConfig
 * @Description:
 * @Author: lbl
 * @Date: 2025/10/27 11:12
 * @Copyright: 2025 www.tuxun.net Inc. All rights reserved.
 */
@Configuration
@EnableIntegration
public class MqttInConfig {

    @Value("${spring.mqtt.broker}")
    private String brokerUrl;

    @Value("${spring.mqtt.username:}")
    private String username;

    @Value("${spring.mqtt.password:}")
    private String password;

    @Value("${spring.mqtt.client.inid}")
    private String clientId;

    @Autowired
    private SeckillService seckillService;


    /* 1. 连接工厂 */
    @Bean
    public MqttPahoClientFactory mqttClientFactory() {
        DefaultMqttPahoClientFactory f = new DefaultMqttPahoClientFactory();
        MqttConnectOptions opt = new MqttConnectOptions();
        opt.setServerURIs(StringUtils.commaDelimitedListToStringArray(brokerUrl));
        if (StringUtils.hasText(username)) {
            opt.setUserName(username);
            opt.setPassword(password.toCharArray());
        }
        // 添加连接稳定性配置
        opt.setKeepAliveInterval(60);           // 心跳间隔60秒
        opt.setConnectionTimeout(30);           // 连接超时30秒
        opt.setCleanSession(true);              // 清理会话
        opt.setAutomaticReconnect(true);        // 自动重连
        opt.setMaxReconnectDelay(30000);        // 最大重连延迟30秒
        opt.setExecutorServiceTimeout(10000);    // 执行器超时10秒
        f.setConnectionOptions(opt);
        return f;
    }

    /* 2. 订阅哪些主题就在这里写死或读配置 */
    @Bean
    public MessageProducer inbound() {
        // 订阅抢答相关的主题
        // 使用接收端专用 clientId，避免与其他客户端冲突导致 Session taken over
        MqttPahoMessageDrivenChannelAdapter adapter =
                new MqttPahoMessageDrivenChannelAdapter(
                        clientId, mqttClientFactory(),
                        "seckill/device/+/request", "seckill/admin/+/command");
        adapter.setCompletionTimeout(5_000);
        adapter.setQos(0);
        adapter.setOutputChannel(mqttInputChannel());
        return adapter;
    }

    /* 3. 消息进入的通道 */
    @Bean
    public MessageChannel mqttInputChannel() {
        return new DirectChannel();
    }

    /* 4. 真正的消费者 —— 一行 lambda 即可 */
    @Bean
    @ServiceActivator(inputChannel = "mqttInputChannel")
    public MessageHandler handler() {
        return msg -> {
            String payload = (String) msg.getPayload();
            String topic   = (String) msg.getHeaders().get("mqtt_receivedTopic");
            System.out.printf("收到消息 >> topic=%s , payload=%s%n", topic, payload);
            
            try {
                // 检查topic是否为null（某些内部消息可能没有topic）
                if (topic == null) {
                    System.out.println("收到内部消息（无topic），payload: " + payload);
                    return;
                }
                
                // 根据主题类型进行不同的处理
                if (topic.startsWith("seckill/device/")) {
                    seckillService.seckill(payload);
                } else if (topic.startsWith("seckill/admin/")) {
                    // 处理管理员命令
                    handleAdminCommand(payload);
                } else {
                    System.out.println("未知主题类型: " + topic);
                }
            } catch (Exception e) {
                System.err.printf("处理消息失败 >> topic=%s, payload=%s, error=%s%n", 
                    topic, payload, e.getMessage());
                e.printStackTrace();
                // 不抛出异常，避免影响其他消息处理
            }
        };
    }
    
    /**
     * 处理管理员命令
     */
    private void handleAdminCommand(String payload) {
        System.out.println("处理管理员命令: " + payload);
        // TODO: 实现管理员命令处理逻辑
    }
}
