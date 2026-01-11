package com.company.mail.ingest.dto;

import jakarta.validation.constraints.NotBlank;

public record IngestMaildirRequest(
        @NotBlank String userId,
        @NotBlank String maildirPath
) {
}
