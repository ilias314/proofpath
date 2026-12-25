package app.proofpath.ai;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface AiCallRepository extends JpaRepository<AiCall, UUID> {

    @Query("select coalesce(sum(c.costUsd), 0) from AiCall c where c.createdAt >= :since")
    BigDecimal costSince(Instant since);
}
