package com.company.mail.ingest.util;

import jakarta.mail.Address;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class MailParser {

    private static final String DEFAULT_CATEGORY = "uncategorized";

    public MailMetadata parse(Path messagePath) {
        ensureFileExists(messagePath);
        try (InputStream inputStream = Files.newInputStream(messagePath)) {
            Session session = Session.getInstance(new Properties());
            MimeMessage message = new MimeMessage(session, inputStream);
            long sizeBytes = Files.size(messagePath);
            return new MailMetadata(
                    extractFirstAddress(message.getFrom()),
                    extractAddresses(message.getRecipients(MimeMessage.RecipientType.TO)),
                    extractAddresses(message.getRecipients(MimeMessage.RecipientType.CC)),
                    message.getSubject(),
                    determineReceivedInstant(message),
                    sizeBytes,
                    resolveCategory(message),
                    resolveFlag(message, "Status", "R"),
                    resolveFlag(message, "X-Deleted", "true")
            );
        } catch (MessagingException | IOException ex) {
            throw new MailParsingException("Failed to parse message: " + messagePath, ex);
        }
    }

    private void ensureFileExists(Path messagePath) {
        if (!Files.exists(messagePath) || !Files.isRegularFile(messagePath)) {
            throw new MailParsingException("Mail message not found: " + messagePath);
        }
    }

    private String extractFirstAddress(Address[] addresses) {
        List<String> parsed = extractAddresses(addresses);
        return parsed.isEmpty() ? null : parsed.get(0);
    }

    private List<String> extractAddresses(Address[] addresses) {
        if (addresses == null || addresses.length == 0) {
            return Collections.emptyList();
        }
        return Arrays.stream(addresses)
                .filter(InternetAddress.class::isInstance)
                .map(InternetAddress.class::cast)
                .map(InternetAddress::toUnicodeString)
                .collect(Collectors.toList());
    }

    private Instant determineReceivedInstant(MimeMessage message) throws MessagingException {
        Date receivedDate = message.getReceivedDate();
        if (receivedDate == null) {
            receivedDate = message.getSentDate();
        }
        return receivedDate != null ? receivedDate.toInstant() : Instant.now();
    }

    private String resolveCategory(MimeMessage message) throws MessagingException {
        return Optional.ofNullable(message.getHeader("X-Category", null))
                .filter(header -> !header.isBlank())
                .orElse(DEFAULT_CATEGORY);
    }

    private boolean resolveFlag(MimeMessage message, String header, String expectedValue) throws MessagingException {
        String headerValue = message.getHeader(header, null);
        if (headerValue == null) {
            return false;
        }
        return headerValue.trim().equalsIgnoreCase(expectedValue);
    }

    public record MailMetadata(
            String fromAddr,
            List<String> toAddrs,
            List<String> ccAddrs,
            String subject,
            Instant dateReceived,
            long sizeBytes,
            String category,
            boolean isRead,
            boolean isDeleted
    ) {
    }

    public static class MailParsingException extends RuntimeException {
        public MailParsingException(String message) {
            super(message);
        }

        public MailParsingException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
