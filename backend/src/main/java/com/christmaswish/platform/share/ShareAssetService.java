package com.christmaswish.platform.share;

import com.christmaswish.platform.common.api.ApiException;
import com.christmaswish.platform.wall.MessageWall;
import com.christmaswish.platform.wall.MessageWallRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShareAssetService {

    private static final Set<String> TYPES =
            Set.of("QR_CODE", "OG_IMAGE", "SHARE_POSTER");

    private final MessageWallRepository wallRepository;
    private final ShareAssetRepository assetRepository;
    private final ShareImageRenderer imageRenderer;
    private final Path assetDirectory;
    private final String publicBaseUrl;

    public ShareAssetService(
            MessageWallRepository wallRepository,
            ShareAssetRepository assetRepository,
            ShareImageRenderer imageRenderer,
            @Value("${app.share.asset-dir:./data/share-assets}") String assetDirectory,
            @Value("${app.share.public-base-url}") String publicBaseUrl) {
        this.wallRepository = wallRepository;
        this.assetRepository = assetRepository;
        this.imageRenderer = imageRenderer;
        this.assetDirectory = Path.of(assetDirectory).toAbsolutePath().normalize();
        this.publicBaseUrl = publicBaseUrl.replaceAll("/+$", "");
    }

    @Transactional
    public GeneratedShareAsset generate(String shareCode, String assetType) {
        if (!TYPES.contains(assetType)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_SHARE_ASSET",
                    "分享资源类型无效。");
        }
        MessageWall wall = wallRepository
                .findByShareCodeAndLifecycleStatusAndDeletedAtIsNull(shareCode, "PUBLISHED")
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "WALL_NOT_FOUND",
                        "这棵圣诞树不存在或尚未发布。"));

        long version = wall.getUpdatedAt().toEpochMilli();
        ShareAsset asset = assetRepository
                .findByWallIdAndAssetTypeAndConfigVersion(wall.getId(), assetType, version)
                .orElseGet(() -> assetRepository.save(
                        new ShareAsset(wall.getId(), assetType, version)));

        if ("READY".equals(asset.getStatus()) && asset.getObjectKey() != null) {
            Path existing = assetDirectory.resolve(asset.getObjectKey()).normalize();
            if (Files.isRegularFile(existing)) {
                return new GeneratedShareAsset(
                        new FileSystemResource(existing),
                        "image/png",
                        asset.getId());
            }
        }

        try {
            String shareUrl = publicBaseUrl + "/share/" + wall.getShareCode();
            byte[] bytes = imageRenderer.render(assetType, wall, shareUrl);
            String relativeKey = "%s/%d/%s.png".formatted(
                    wall.getId(),
                    version,
                    assetType.toLowerCase(Locale.ROOT));
            Path target = assetDirectory.resolve(relativeKey).normalize();
            if (!target.startsWith(assetDirectory)) {
                throw new IllegalStateException("Share asset escaped its directory");
            }
            Files.createDirectories(target.getParent());
            Path temporary = Files.createTempFile(target.getParent(), "share-", ".png");
            Files.write(temporary, bytes);
            Files.move(
                    temporary,
                    target,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
            asset.ready(relativeKey, "image/png");
            assetRepository.save(asset);
            return new GeneratedShareAsset(
                    new FileSystemResource(target),
                    "image/png",
                    asset.getId());
        } catch (IOException | RuntimeException exception) {
            asset.failed("SHARE_ASSET_RENDER_FAILED");
            assetRepository.save(asset);
            throw new ApiException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "SHARE_ASSET_GENERATION_FAILED",
                    "分享图片生成失败，请稍后重试。");
        }
    }

    public String publicShareUrl(String shareCode) {
        return publicBaseUrl + "/share/" + shareCode;
    }

    public String publicUrl(String path) {
        String normalized = path.startsWith("/") ? path : "/" + path;
        return publicBaseUrl + normalized;
    }

    public record GeneratedShareAsset(
            FileSystemResource resource,
            String contentType,
            String assetId) {
    }
}

