package com.lbl.seckill.config;

import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.integration.channel.DirectChannel;
import org.springframework.integration.config.EnableIntegration;
import org.springframework.integration.mqtt.core.DefaultMqttPahoClientFactory;
import org.springframework.integration.mqtt.core.MqttPahoClientFactory;
import org.springframework.integration.mqtt.outbound.MqttPahoMessageHandler;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageHandler;
import org.springframework.util.StringUtils;

/**
 * @ClassName: MqttOutConfig
 * @Description:
 * @Author: lbl
 * @Date: 2025/10/27 11:20
 * @Copyright: 2025 www.tuxun.net Inc. All rights reserved.
 */
@Configuration
@EnableIntegration
public class MqttOutConfig {

    @Value("${spring.mqtt.broker}")
    private String brokerUrl;
    @Value("${spring.mqtt.username:}")
    private String username;
    @Value("${spring.mqtt.password:}")
    private String password;
    @Value("${spring.mqtt.client.outid}")
    private String clientId;

    /* 输出专用的连接工厂 */
    @Bean
    public MqttPahoClientFactory mqttOutboundClientFactory() {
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

    /* 输出通道：业务代码只要把消息发到这个通道即可 */
    @Bean
    public MessageChannel mqttOutboundChannel() {
        return new DirectChannel();
    }

    /* 出站适配器：把通道里的消息真正发到 MQTT */
    @Bean
    @ServiceActivator(inputChannel = "mqttOutboundChannel")
    public MessageHandler mqttOutbound() {
        MqttPahoMessageHandler handler =
                new MqttPahoMessageHandler(clientId, mqttOutboundClientFactory());
        handler.setAsync(true);          // 异步发送
        handler.setDefaultQos(1);        // 默认 QoS
        handler.setAsyncEvents(true);    // 启动发送成功/失败事件（可选）
        return handler;
    }
}