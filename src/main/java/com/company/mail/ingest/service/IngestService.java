package com.company.mail.ingest.service;

import com.company.mail.ingest.dto.IncomingMailEvent;
import com.company.mail.ingest.dto.IngestMaildirRequest;
import com.company.mail.ingest.entity.MessageEntity;
import com.company.mail.ingest.kafka.IncomingMailProducer;
import com.company.mail.ingest.repository.MessageRepository;
import com.company.mail.ingest.util.MailParser;
import com.company.mail.ingest.util.MailParser.MailMetadata;
import jakarta.transaction.Transactional;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class IngestService {

    private final MessageRepository messageRepository;
    private final MailParser mailParser;
    private final IncomingMailProducer incomingMailProducer;
    private final Path maildirRootPath;

    public IngestService(
            MessageRepository messageRepository,
            MailParser mailParser,
            IncomingMailProducer incomingMailProducer,
            @Value("${maildir.root-path}") String maildirRootPath
    ) {
        this.messageRepository = messageRepository;
        this.mailParser = mailParser;
        this.incomingMailProducer = incomingMailProducer;
        this.maildirRootPath = Paths.get(maildirRootPath).toAbsolutePath().normalize();
    }

    @Transactional
    public MessageEntity ingestMaildir(IngestMaildirRequest request) {
        Path messagePath = resolveMailPath(request.maildirPath());
        MailMetadata metadata = mailParser.parse(messagePath);
        MessageEntity entity = new MessageEntity();
        entity.setUserId(request.userId());
        entity.setMaildirPath(request.maildirPath());
        entity.setFromAddr(metadata.fromAddr());
        entity.setToAddrs(copyList(metadata.toAddrs()));
        entity.setCcAddrs(copyList(metadata.ccAddrs()));
        entity.setSubject(metadata.subject());
        entity.setDateReceived(metadata.dateReceived());
        entity.setSizeBytes(metadata.sizeBytes());
        entity.setCategory(metadata.category());
        entity.setRead(metadata.isRead());
        entity.setDeleted(metadata.isDeleted());

        MessageEntity saved = messageRepository.save(entity);
        incomingMailProducer.publish(new IncomingMailEvent(
                saved.getId(),
                saved.getUserId(),
                saved.getMaildirPath(),
                saved.getSubject(),
                saved.getDateReceived()
        ));
        return saved;
    }

    private Path resolveMailPath(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new IllegalArgumentException("Maildir path is required");
        }
        Path resolved = maildirRootPath.resolve(relativePath).normalize();
        if (!resolved.startsWith(maildirRootPath)) {
            throw new IllegalArgumentException("Maildir path escapes configured root");
        }
        if (!Files.exists(resolved) || !Files.isRegularFile(resolved)) {
            throw new IllegalArgumentException("Maildir message does not exist: " + relativePath);
        }
        return resolved;
    }

    private List<String> copyList(List<String> source) {
        return source == null ? List.of() : List.copyOf(source);
    }
}
