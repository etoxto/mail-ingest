package com.company.mail.ingest.controller;

import com.company.mail.ingest.dto.IngestMaildirRequest;
import com.company.mail.ingest.dto.IngestMaildirResponse;
import com.company.mail.ingest.entity.MessageEntity;
import com.company.mail.ingest.service.IngestService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ingest/maildir")
public class IngestController {

    private final IngestService ingestService;

    public IngestController(IngestService ingestService) {
        this.ingestService = ingestService;
    }

    @PostMapping
    public ResponseEntity<IngestMaildirResponse> ingest(@Valid @RequestBody IngestMaildirRequest request) {
        MessageEntity entity = ingestService.ingestMaildir(request);
        return ResponseEntity.ok(new IngestMaildirResponse(entity.getId()));
    }
}
