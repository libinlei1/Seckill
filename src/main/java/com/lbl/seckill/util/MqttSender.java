package com.lbl.seckill.util;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.integration.mqtt.support.MqttHeaders;
import org.springframework.messaging.MessageChannel;
import org.springframework.stereotype.Component;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;

/**
 * @ClassName: MqttSender
 * @Description:
 * @Author: lbl
 * @Date: 2025/10/27 11:22
 * @Copyright: 2025 www.tuxun.net Inc. All rights reserved.
 */
@Component
public class MqttSender {

    @Autowired
    @Qualifier("mqttInputChannel")
    private MessageChannel mqttOutboundChannel;

    /**
     * 发送消息
     * @param topic   目标主题
     * @param payload 消息体（字符串）
     */
    public void send(String topic, String payload) {
        Message<String> msg = MessageBuilder
                .withPayload(payload)
                .setHeader(MqttHeaders.TOPIC, topic)   // 指定主题
                .setHeader(MqttHeaders.QOS, 1)         // 指定 QoS
                .build();
        mqttOutboundChannel.send(msg);
    }
}
