package com.christmaswish.platform.share;

import java.time.Duration;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/walls/{shareCode}/share")
public class ShareAssetController {

    private final ShareAssetService shareAssetService;

    public ShareAssetController(ShareAssetService shareAssetService) {
        this.shareAssetService = shareAssetService;
    }

    @GetMapping(value = "/og-image", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<FileSystemResource> ogImage(@PathVariable String shareCode) {
        return asset(shareAssetService.generate(shareCode, "OG_IMAGE"), "og-image.png");
    }

    @GetMapping(value = "/poster", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<FileSystemResource> poster(@PathVariable String shareCode) {
        return asset(shareAssetService.generate(shareCode, "SHARE_POSTER"), "share-poster.png");
    }

    @GetMapping(value = "/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<FileSystemResource> qrCode(@PathVariable String shareCode) {
        return asset(shareAssetService.generate(shareCode, "QR_CODE"), "share-qr.png");
    }

    private ResponseEntity<FileSystemResource> asset(
            ShareAssetService.GeneratedShareAsset asset,
            String filename) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .eTag(asset.assetId())
                .body(asset.resource());
    }
}

