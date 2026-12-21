package com.sreeselvanindustries.system;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SystemSettingRepository extends JpaRepository<SystemSetting, UUID> {
    List<SystemSetting> findByIsPublicTrueOrderBySettingKeyAsc();
    List<SystemSetting> findAllByOrderByCategoryAscSettingKeyAsc();
    Optional<SystemSetting> findBySettingKey(String settingKey);
}
