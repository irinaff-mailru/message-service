package com.messaging.ms.config;

import java.net.InetAddress;
import java.net.UnknownHostException;

import com.messaging.ms.kafka.MessageProducer;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Идентификатор инстанса Message Service. Берётся из конфигурации
 * ({@code message.instance-id}), иначе — из hostname. Используется как имя
 * Kafka-топика инстанса ({@code ms-instance-<id>}) и в реестре соединений.
 */
@Component
public class InstanceIdProvider {

    private final String instanceId;

    public InstanceIdProvider(@Value("${message.instance-id:}") String configured) {
        this.instanceId = (configured == null || configured.isBlank()) ? resolveHostname() : configured;
    }

    public String instanceId() {
        return instanceId;
    }

    /** Kafka-топик этого инстанса ({@code ms-instance-<id>}). */
    public String topic() {
        return MessageProducer.topic(instanceId);
    }

    private static String resolveHostname() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            return "ms-local";
        }
    }
}
