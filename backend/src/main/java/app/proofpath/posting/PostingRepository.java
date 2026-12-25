package app.proofpath.posting;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface PostingRepository extends JpaRepository<Posting, UUID> {

    Optional<Posting> findByTextHash(String textHash);

    List<Posting> findAllByOrderByFoundAtDesc();

    List<Posting> findByStatus(PostingStatus status);
}
