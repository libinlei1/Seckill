package com.lbl.seckill.config;

import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @ClassName: MqttCallbackConfig
 * @Description: MQTT连接状态监听配置
 * @Author: lbl
 * @Date: 2025/10/27 16:30
 * @Copyright: 2025 www.tuxun.net Inc. All rights reserved.
 */
@Configuration
@Slf4j
public class MqttCallbackConfig {

    @Bean
    public MqttCallback mqttCallback() {
        return new MqttCallback() {
            @Override
            public void connectionLost(Throwable cause) {
                log.error("MQTT连接丢失: {}", cause != null ? cause.getMessage() : "未知原因");
                if (cause != null) {
                    cause.printStackTrace();
                }
            }

            @Override
            public void messageArrived(String topic, MqttMessage message) throws Exception {
                log.info("收到MQTT消息 - Topic: {}, Payload: {}", topic, new String(message.getPayload()));
            }

            @Override
            public void deliveryComplete(IMqttDeliveryToken token) {
                log.debug("MQTT消息发送完成 - MessageId: {}", token.getMessageId());
            }
        };
    }
}
