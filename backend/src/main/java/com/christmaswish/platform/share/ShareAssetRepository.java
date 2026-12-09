package com.christmaswish.platform.share;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShareAssetRepository extends JpaRepository<ShareAsset, String> {

    Optional<ShareAsset> findByWallIdAndAssetTypeAndConfigVersion(
            String wallId,
            String assetType,
            long configVersion);
}

