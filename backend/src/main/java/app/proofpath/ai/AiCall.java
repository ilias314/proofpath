package app.proofpath.ai;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** One provider call. Prompts and responses are deliberately not stored. */
@Entity
@Table(name = "ai_call_log")
class AiCall {

    @Id
    private UUID id;
    private String flow;
    private String model;
    @Column(name = "input_tokens")
    private long inputTokens;
    @Column(name = "output_tokens")
    private long outputTokens;
    @Column(name = "cache_read_tokens")
    private long cacheReadTokens;
    @Column(name = "cache_write_tokens")
    private long cacheWriteTokens;
    @Column(name = "cost_usd")
    private BigDecimal costUsd;
    @Column(name = "stop_reason")
    private String stopReason;
    @Column(name = "created_at")
    private Instant createdAt;

    protected AiCall() {
    }

    AiCall(String flow, String model, LlmResponse.Usage usage, BigDecimal costUsd, String stopReason) {
        this.id = UUID.randomUUID();
        this.flow = flow;
        this.model = model;
        this.inputTokens = usage.input();
        this.outputTokens = usage.output();
        this.cacheReadTokens = usage.cacheRead();
        this.cacheWriteTokens = usage.cacheWrite();
        this.costUsd = costUsd;
        this.stopReason = stopReason;
        this.createdAt = Instant.now();
    }
}
