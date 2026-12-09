package com.example.sante.messaging;

import com.example.sante.util.QrCodeManager;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.DeliverCallback;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class QrStandaloneConsumer {

    private static final Path LOG_FILE = Paths.get("/home/andrianandrainy/temp/qrcode-data/qr-consumer.log");

    public static void main(String[] args) throws Exception {
        Connection connection = RabbitConfig.createConnection();
        Channel channel = connection.createChannel();

        channel.queueDeclare(RabbitConfig.QR_QUEUE, true, false, false, null);

        // Traite 1 message à la fois pour éviter de surcharger le disque/CPU
        channel.basicQos(1);

        appendLog("[CONSUMER][START] En attente sur la queue '" + RabbitConfig.QR_QUEUE + "'...");

        DeliverCallback deliverCallback = (consumerTag, delivery) -> {
            String message = new String(delivery.getBody(), StandardCharsets.UTF_8);
            long deliveryTag = delivery.getEnvelope().getDeliveryTag();

            try {
                int patientId = extractInt(message, "\"patientId\"\\s*:\\s*(\\d+)");
                String nom = extractString(message, "\"nom\"\\s*:\\s*\"([^\"]*)\"");
                String prenom = extractString(message, "\"prenom\"\\s*:\\s*\"([^\"]*)\"");

                if (patientId <= 0) {
                    throw new IllegalArgumentException("patientId invalide dans le message : " + message);
                }

                String content = QrCodeManager.formatPatientQrContent(patientId, nom, prenom);
                Path generatedPath = QrCodeManager.generatePatientQrCode(patientId, content);

                appendLog("[CONSUMER][OK] QR généré pour patientId=" + patientId + " -> " + generatedPath);
                channel.basicAck(deliveryTag, false);

            } catch (Exception ex) {
                appendLog("[CONSUMER][ERROR] Echec traitement message=" + message + " | cause=" + ex.getMessage());
                // requeue=false évite une boucle infinie sur un message corrompu
                channel.basicNack(deliveryTag, false, false);
            }
        };

        boolean autoAck = false;
        channel.basicConsume(RabbitConfig.QR_QUEUE, autoAck, deliverCallback, consumerTag -> {});
    }

    private static int extractInt(String json, String regex) {
        Matcher m = Pattern.compile(regex).matcher(json);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    private static String extractString(String json, String regex) {
        Matcher m = Pattern.compile(regex).matcher(json);
        return m.find() ? m.group(1).replace("\\\"", "\"").replace("\\\\", "\\") : "";
    }

    private static void appendLog(String line) {
        String formatted = Instant.now() + " " + line + System.lineSeparator();
        System.out.print(formatted);
        try {
            if (LOG_FILE.getParent() != null) {
                Files.createDirectories(LOG_FILE.getParent());
            }
            Files.writeString(
                    LOG_FILE,
                    formatted,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
        } catch (Exception e) {
            System.err.println("[CONSUMER][LOG_ERR] " + e.getMessage());
        }
    }
}