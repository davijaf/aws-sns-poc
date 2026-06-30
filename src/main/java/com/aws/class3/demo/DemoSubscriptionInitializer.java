package com.aws.class3.demo;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.SubscribeRequest;

/**
 * No startup, inscreve o próprio endpoint HTTP (/sns/subscriber) no tópico,
 * para que as publicações da POC sejam entregues de volta e exibidas ao vivo.
 * Requer demo.public-base-url (ex.: http://IP-DA-EC2:8080). Sem isso, não inscreve
 * (localhost não é alcançável pelo SNS).
 */
@Component
public class DemoSubscriptionInitializer {

    private static final Logger log = LoggerFactory.getLogger(DemoSubscriptionInitializer.class);

    private final SnsClient snsClient;
    private final DemoState state;
    private final String topicArn;
    private final String baseUrl;

    public DemoSubscriptionInitializer(SnsClient snsClient,
                                       DemoState state,
                                       @Value("${sns.topic-arn}") String topicArn,
                                       @Value("${demo.public-base-url:}") String baseUrl) {
        this.snsClient = snsClient;
        this.state = state;
        this.topicArn = topicArn;
        this.baseUrl = baseUrl;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void subscribeSelf() {
        if (baseUrl == null || baseUrl.isBlank()) {
            log.warn("demo.public-base-url não definido; subscriber HTTP não será auto-inscrito (ok em ambiente local).");
            return;
        }
        String endpoint = baseUrl + "/sns/subscriber";
        try {
            boolean alreadySubscribed = snsClient
                    .listSubscriptionsByTopic(b -> b.topicArn(topicArn)).subscriptions().stream()
                    .anyMatch(s -> endpoint.equals(s.endpoint())
                            && s.subscriptionArn() != null
                            && s.subscriptionArn().startsWith("arn:"));
            if (alreadySubscribed) {
                log.info("Subscriber {} já inscrito e confirmado.", endpoint);
                state.addTimeline("SNS", "Subscriber HTTP ativo", endpoint);
                return;
            }
            String protocol = endpoint.startsWith("https") ? "https" : "http";
            snsClient.subscribe(SubscribeRequest.builder()
                    .topicArn(topicArn)
                    .protocol(protocol)
                    .endpoint(endpoint)
                    .build());
            state.addTimeline("SNS", "Auto-inscrição do subscriber solicitada", endpoint);
            log.info("Auto-inscrição solicitada para {} (aguardando SubscriptionConfirmation).", endpoint);
        } catch (Exception e) {
            log.error("Falha ao auto-inscrever subscriber {}: {}", endpoint, e.getMessage());
        }
    }
}
