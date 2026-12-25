package app.proofpath.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import java.util.UUID;

interface SkillAliasRepository extends JpaRepository<SkillAlias, UUID> {

    boolean existsByAlias(String alias);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from SkillAlias a where a.source = app.proofpath.catalog.SkillSource.catalog")
    void deleteCatalogAliases();
}
