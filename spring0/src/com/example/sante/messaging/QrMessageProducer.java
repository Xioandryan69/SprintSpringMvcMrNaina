package com.example.sante.messaging;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.MessageProperties;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

public class QrMessageProducer {

    public void publishPatientQrRequest(int patientId, String nom, String prenom) throws Exception {
        String safeNom = escapeJson(nom);
        String safePrenom = escapeJson(prenom);
        String timestamp = Instant.now().toString();

        String jsonPayload = String.format(
                "{\"event\":\"PATIENT_QR_REQUEST\",\"patientId\":%d,\"nom\":\"%s\",\"prenom\":\"%s\",\"timestamp\":\"%s\"}",
                patientId, safeNom, safePrenom, timestamp
        );

        try (Connection connection = RabbitConfig.createConnection();
             Channel channel = connection.createChannel()) {

            channel.queueDeclare(RabbitConfig.QR_QUEUE, true, false, false, null);
            channel.queueDeclare(RabbitConfig.LOGS_QUEUE, true, false, false, null);

            channel.basicPublish(
                    "",
                    RabbitConfig.QR_QUEUE,
                    MessageProperties.PERSISTENT_TEXT_PLAIN,
                    jsonPayload.getBytes(StandardCharsets.UTF_8)
            );

            String logMsg = "[PRODUCER][INFO] " + timestamp + " - Message publié dans "
                    + RabbitConfig.QR_QUEUE + " pour patientId=" + patientId;
            System.out.println(logMsg);

            channel.basicPublish(
                    "",
                    RabbitConfig.LOGS_QUEUE,
                    MessageProperties.PERSISTENT_TEXT_PLAIN,
                    logMsg.getBytes(StandardCharsets.UTF_8)
            );
        }
    }

    private String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}