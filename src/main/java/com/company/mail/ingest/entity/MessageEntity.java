package com.company.mail.ingest.entity;

import com.company.mail.ingest.entity.converter.StringListConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "messages")
public class MessageEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String userId;

    @Column(nullable = false)
    private String maildirPath;

    private String fromAddr;

    @Convert(converter = StringListConverter.class)
    @Column(columnDefinition = "text")
    private List<String> toAddrs = new ArrayList<>();

    @Convert(converter = StringListConverter.class)
    @Column(columnDefinition = "text")
    private List<String> ccAddrs = new ArrayList<>();

    private String subject;

    private Instant dateReceived;

    private long sizeBytes;

    private String category;

    private boolean isRead;

    private boolean isDeleted;

    public MessageEntity() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getMaildirPath() {
        return maildirPath;
    }

    public void setMaildirPath(String maildirPath) {
        this.maildirPath = maildirPath;
    }

    public String getFromAddr() {
        return fromAddr;
    }

    public void setFromAddr(String fromAddr) {
        this.fromAddr = fromAddr;
    }

    public List<String> getToAddrs() {
        return toAddrs;
    }

    public void setToAddrs(List<String> toAddrs) {
        this.toAddrs = toAddrs;
    }

    public List<String> getCcAddrs() {
        return ccAddrs;
    }

    public void setCcAddrs(List<String> ccAddrs) {
        this.ccAddrs = ccAddrs;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public Instant getDateReceived() {
        return dateReceived;
    }

    public void setDateReceived(Instant dateReceived) {
        this.dateReceived = dateReceived;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public boolean isRead() {
        return isRead;
    }

    public void setRead(boolean read) {
        isRead = read;
    }

    public boolean isDeleted() {
        return isDeleted;
    }

    public void setDeleted(boolean deleted) {
        isDeleted = deleted;
    }
}
