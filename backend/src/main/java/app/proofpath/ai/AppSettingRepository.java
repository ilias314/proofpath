package app.proofpath.ai;

import org.springframework.data.repository.Repository;
import java.util.Optional;

interface AppSettingRepository extends Repository<AppSetting, String> {

    Optional<AppSetting> findById(String key);
}
