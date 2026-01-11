package com.company.mail.ingest.kafka;

import com.company.mail.ingest.dto.IncomingMailEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class IncomingMailProducer {

    public static final String TOPIC = "incoming-mail";

    private static final Logger log = LoggerFactory.getLogger(IncomingMailProducer.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public IncomingMailProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publish(IncomingMailEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(TOPIC, event.userId(), payload);
            log.debug("Published incoming mail event {}", event);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to serialize incoming mail event", e);
        }
    }
}
