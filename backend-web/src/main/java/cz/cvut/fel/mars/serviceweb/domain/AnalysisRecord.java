package cz.cvut.fel.mars.serviceweb.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "analysis_records")
@Getter
public class AnalysisRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @Column(name = "image_id", nullable = false)
    private String imageId;

    @Column(nullable = false, columnDefinition = "text")
    private String prompt;

    @Column(nullable = false, columnDefinition = "text")
    private String answer;

    @Column(nullable = false)
    private String model;

    @Column(name = "response_time_ms", nullable = false)
    private long responseTimeMs;

    @Column(name = "open_ai_response_id")
    private String openAiResponseId;

    @Column(name = "analyzed_at", nullable = false)
    private Instant analyzedAt;

    @Column(name = "mime_type")
    private String mimeType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "image_metadata", columnDefinition = "jsonb")
    private Map<String, Object> imageMetadata;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "usage_data", columnDefinition = "jsonb")
    private Map<String, Object> usage;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AnalysisRecord() {
    }

    public AnalysisRecord(
            AppUser user,
            String imageId,
            String prompt,
            String answer,
            String model,
            long responseTimeMs,
            String openAiResponseId,
            Instant analyzedAt,
            String mimeType,
            Map<String, Object> imageMetadata,
            Map<String, Object> usage
    ) {
        this.user = user;
        this.imageId = imageId;
        this.prompt = prompt;
        this.answer = answer;
        this.model = model;
        this.responseTimeMs = responseTimeMs;
        this.openAiResponseId = openAiResponseId;
        this.analyzedAt = analyzedAt;
        this.mimeType = mimeType;
        this.imageMetadata = imageMetadata;
        this.usage = usage;
    }

    @PrePersist
    void prePersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
