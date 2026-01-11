package com.company.mail.ingest.dto;

import java.time.Instant;

public record IncomingMailEvent(
        Long messageId,
        String userId,
        String maildirPath,
        String subject,
        Instant dateReceived
) {
}
