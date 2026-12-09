package com.example.sante.messaging;

import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;

public class RabbitConfig {

    public static final String HOST = envOrDefault("RABBITMQ_HOST", "localhost");
    public static final int PORT = Integer.parseInt(envOrDefault("RABBITMQ_PORT", "5672"));
    public static final String USERNAME = envOrDefault("RABBITMQ_USER", "admin");
    public static final String PASSWORD = envOrDefault("RABBITMQ_PASS", "RabbitMQ_2026");
    public static final String VHOST = envOrDefault("RABBITMQ_VHOST", "/");

    public static final String QR_QUEUE = "qr.patient.queue";
    public static final String LOGS_QUEUE = "app.logs.queue";

    public static Connection createConnection() throws Exception {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(HOST);
        factory.setPort(PORT);
        factory.setUsername(USERNAME);
        factory.setPassword(PASSWORD);
        factory.setVirtualHost(VHOST);

        // Reconnexion automatique en cas de coupure réseau
        factory.setAutomaticRecoveryEnabled(true);
        factory.setNetworkRecoveryInterval(5000);

        return factory.newConnection();
    }

    private static String envOrDefault(String key, String fallback) {
        String val = System.getenv(key);
        return (val != null && !val.isBlank()) ? val.trim() : fallback;
    }
}