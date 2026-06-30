package com.aws.class3.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.*;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * API que o front da POC consome:
 * - POST /api/publish : publica no SNS com MessageAttributes (author, eventType).
 * - GET  /api/state   : estado atual (ARN, região, inscritos, última publicação, recebidas, timeline).
 * - POST /api/reset   : limpa o estado da demonstração.
 */
@RestController
@RequestMapping("/api")
public class DemoController {

    private static final Logger log = LoggerFactory.getLogger(DemoController.class);

    private final SnsClient snsClient;
    private final DemoState state;
    private final String topicArn;
    private final String region;
    private final String subscriberEndpoint;

    public DemoController(SnsClient snsClient,
                          DemoState state,
                          @Value("${sns.topic-arn}") String topicArn,
                          @Value("${demo.public-base-url:}") String baseUrl) {
        this.snsClient = snsClient;
        this.state = state;
        this.topicArn = topicArn;
        this.region = topicArn.split(":").length > 3 ? topicArn.split(":")[3] : "-";
        this.subscriberEndpoint = (baseUrl == null || baseUrl.isBlank())
                ? "/sns/subscriber" : baseUrl + "/sns/subscriber";
    }

    @PostMapping("/publish")
    public Map<String, Object> publish(@RequestBody Map<String, String> body) {
        String author = body.getOrDefault("author", "").trim();
        String eventType = body.getOrDefault("eventType", "").trim();
        String message = body.getOrDefault("message", "").trim();

        Map<String, Object> response = new LinkedHashMap<>();
        try {
            Map<String, MessageAttributeValue> attributes = new LinkedHashMap<>();
            if (!author.isBlank()) attributes.put("author", attr(author));
            if (!eventType.isBlank()) attributes.put("eventType", attr(eventType));
            attributes.put("source", attr("poc-front"));

            PublishResponse result = snsClient.publish(PublishRequest.builder()
                    .topicArn(topicArn)
                    .subject("POC SNS - " + (eventType.isBlank() ? "EVENTO" : eventType))
                    .message(message)
                    .messageAttributes(attributes)
                    .build());

            Map<String, Object> attrEcho = new LinkedHashMap<>();
            attributes.forEach((k, v) -> attrEcho.put(k, v.stringValue()));

            Map<String, Object> lastPublish = new LinkedHashMap<>();
            lastPublish.put("success", true);
            lastPublish.put("messageId", result.messageId());
            lastPublish.put("publishedAt", Instant.now().toString());
            lastPublish.put("attributes", attrEcho);

            state.setLastPublish(lastPublish);
            state.addTimeline("Publisher", "Mensagem publicada no SNS",
                    "MessageId " + result.messageId());

            response.putAll(lastPublish);
            log.info("Publicado via /api/publish. MessageId {}", result.messageId());
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getMessage());
            Map<String, Object> fail = new LinkedHashMap<>();
            fail.put("success", false);
            fail.put("error", String.valueOf(e.getMessage()));
            state.setLastPublish(fail);
            state.addTimeline("Publisher", "Falha ao publicar", String.valueOf(e.getMessage()));
            log.error("Falha no /api/publish: {}", e.getMessage());
        }
        return response;
    }

    @GetMapping("/state")
    public Map<String, Object> state() {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("topicArn", topicArn);
        snapshot.put("region", region);
        snapshot.put("httpSubscriberEndpoint", subscriberEndpoint);
        snapshot.put("emailSubscribers", confirmedEmails());
        snapshot.put("lastPublish", state.getLastPublish());
        snapshot.put("receivedMessages", state.getReceivedMessages());
        snapshot.put("timeline", state.getTimeline());
        return snapshot;
    }

    @PostMapping("/reset")
    public Map<String, Object> reset() {
        state.reset();
        return Map.of("ok", true);
    }

    private List<String> confirmedEmails() {
        try {
            return snsClient.listSubscriptionsByTopic(b -> b.topicArn(topicArn)).subscriptions().stream()
                    .filter(s -> "email".equals(s.protocol())
                            && s.subscriptionArn() != null
                            && s.subscriptionArn().startsWith("arn:"))
                    .map(Subscription::endpoint)
                    .distinct()
                    .toList();
        } catch (Exception e) {
            return List.of();
        }
    }

    private static MessageAttributeValue attr(String value) {
        return MessageAttributeValue.builder().dataType("String").stringValue(value).build();
    }
}
