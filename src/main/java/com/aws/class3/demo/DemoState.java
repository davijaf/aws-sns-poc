package com.aws.class3.demo;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Estado em memória da POC (Publisher -> Topic -> Subscriber).
 * Guarda a última publicação, as notificações recebidas pelo subscriber HTTP
 * e a linha do tempo de eventos. Consumido por GET /api/state (polling do front).
 */
@Component
public class DemoState {

    private final List<Map<String, Object>> receivedMessages = new CopyOnWriteArrayList<>();
    private final List<Map<String, Object>> timeline = new CopyOnWriteArrayList<>();
    private volatile Map<String, Object> lastPublish;

    public void addReceived(Map<String, Object> message) {
        receivedMessages.add(0, message);
    }

    public void addTimeline(String stage, String title, String detail) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("at", Instant.now().toString());
        event.put("stage", stage);
        event.put("title", title);
        event.put("detail", detail);
        timeline.add(0, event);
    }

    public void setLastPublish(Map<String, Object> publish) {
        this.lastPublish = publish;
    }

    public Map<String, Object> getLastPublish() {
        return lastPublish;
    }

    public List<Map<String, Object>> getReceivedMessages() {
        return receivedMessages;
    }

    public List<Map<String, Object>> getTimeline() {
        return timeline;
    }

    public void reset() {
        receivedMessages.clear();
        timeline.clear();
        lastPublish = null;
    }
}
