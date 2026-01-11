package com.company.mail.ingest.service;

import com.company.mail.ingest.dto.IngestMaildirRequest;
import com.company.mail.ingest.entity.MessageEntity;
import com.company.mail.ingest.kafka.IncomingMailProducer;
import com.company.mail.ingest.repository.MessageRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Map;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@EmbeddedKafka(partitions = 1, topics = IncomingMailProducer.TOPIC)
class IngestServiceIntegrationTest {

    private static Path maildirRoot;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        if (maildirRoot == null) {
            try {
                maildirRoot = Files.createTempDirectory("maildir");
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
        Path finalMaildirRoot = maildirRoot;
        registry.add("maildir.root-path", () -> finalMaildirRoot.toString());
    }

    @Autowired
    private IngestService ingestService;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private EmbeddedKafkaBroker embeddedKafkaBroker;

    @Autowired
    private ObjectMapper objectMapper;

    private Consumer<String, String> consumer;

    @BeforeEach
    void setUp() {
        messageRepository.deleteAll();
        Map<String, Object> consumerProps = KafkaTestUtils.consumerProps("ingest-tests", "true", embeddedKafkaBroker);
        consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        DefaultKafkaConsumerFactory<String, String> factory = new DefaultKafkaConsumerFactory<>(
                consumerProps, new StringDeserializer(), new StringDeserializer());
        consumer = factory.createConsumer();
        embeddedKafkaBroker.consumeFromAnEmbeddedTopic(consumer, IncomingMailProducer.TOPIC);
    }

    @AfterEach
    void tearDown() {
        if (consumer != null) {
            consumer.close();
        }
    }

    @Test
    void ingestMaildir_PersistsMessageAndPublishesEvent() throws Exception {
        String relativePath = "users/alice/new/test-message.eml";
        Path messagePath = maildirRoot.resolve(relativePath);
        Files.createDirectories(messagePath.getParent());
        Files.writeString(messagePath, buildMailContent(), StandardCharsets.UTF_8);

        MessageEntity saved = ingestService.ingestMaildir(new IngestMaildirRequest("user-42", relativePath));

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getSubject()).isEqualTo("Integration Test Subject");
        assertThat(saved.getToAddrs()).containsExactly("receiver@example.com");

        var record = KafkaTestUtils.getSingleRecord(consumer, IncomingMailProducer.TOPIC);
        var event = objectMapper.readTree(record.value());
        assertThat(event.get("messageId").asLong()).isEqualTo(saved.getId());
        assertThat(event.get("userId").asText()).isEqualTo("user-42");
        assertThat(event.get("subject").asText()).isEqualTo("Integration Test Subject");
    }

    private String buildMailContent() {
        ZonedDateTime date = ZonedDateTime.of(2024, 1, 20, 10, 15, 0, 0, ZoneId.of("UTC"));
        return """
                From: sender@example.com
                To: receiver@example.com
                Cc: other@example.com
                Subject: Integration Test Subject
                Date: %s
                X-Category: notifications

                Hello from integration test.
                """.formatted(date);
    }
}
