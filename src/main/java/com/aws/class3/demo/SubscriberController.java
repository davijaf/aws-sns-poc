package com.aws.class3.demo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.ConfirmSubscriptionRequest;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Subscriber HTTP visual da POC. É o endpoint inscrito no tópico e chamado pelo SNS.
 * - SubscriptionConfirmation: confirma a inscrição automaticamente.
 * - Notification: armazena a mensagem no DemoState para o front exibir ao vivo.
 */
@RestController
public class SubscriberController {

    private static final Logger log = LoggerFactory.getLogger(SubscriberController.class);

    private final SnsClient snsClient;
    private final DemoState state;
    private final ObjectMapper mapper = new ObjectMapper();

    public SubscriberController(SnsClient snsClient, DemoState state) {
        this.snsClient = snsClient;
        this.state = state;
    }

    @PostMapping("/sns/subscriber")
    public ResponseEntity<String> receive(@RequestBody String body) throws Exception {
        JsonNode payload = mapper.readTree(body);
        String type = payload.path("Type").asText("");

        if ("SubscriptionConfirmation".equals(type)) {
            snsClient.confirmSubscription(ConfirmSubscriptionRequest.builder()
                    .topicArn(payload.path("TopicArn").asText())
                    .token(payload.path("Token").asText())
                    .build());
            state.addTimeline("SNS", "Inscrição HTTP confirmada",
                    "Endpoint /sns/subscriber confirmado no tópico.");
            log.info("Subscriber HTTP confirmado no tópico.");
            return ResponseEntity.ok("confirmed");
        }

        if ("Notification".equals(type)) {
            Map<String, Object> message = new LinkedHashMap<>();
            message.put("type", type);
            message.put("messageId", text(payload, "MessageId"));
            message.put("topicArn", text(payload, "TopicArn"));
            message.put("subject", text(payload, "Subject"));
            message.put("message", text(payload, "Message"));
            message.put("timestamp", text(payload, "Timestamp"));
            message.put("signatureVersion", text(payload, "SignatureVersion"));
            message.put("signingCertUrl", text(payload, "SigningCertURL"));
            message.put("unsubscribeUrl", text(payload, "UnsubscribeURL"));
            message.put("receivedAt", Instant.now().toString());

            Map<String, Object> attributes = new LinkedHashMap<>();
            JsonNode ma = payload.path("MessageAttributes");
            if (ma.isObject()) {
                ma.fields().forEachRemaining(e ->
                        attributes.put(e.getKey(), e.getValue().path("Value").asText(null)));
            }
            message.put("messageAttributes", attributes);
            message.put("rawJson", payload.toPrettyString());

            state.addReceived(message);
            state.addTimeline("Subscriber", "Notificação recebida do SNS",
                    "MessageId " + message.get("messageId"));
            log.info("Notificação armazenada no subscriber visual. MessageId {}", message.get("messageId"));
            return ResponseEntity.ok("received");
        }

        log.warn("Tipo SNS desconhecido no subscriber: {}", type);
        return ResponseEntity.ok("ignored");
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return (value == null || value.isNull()) ? null : value.asText();
    }
}
