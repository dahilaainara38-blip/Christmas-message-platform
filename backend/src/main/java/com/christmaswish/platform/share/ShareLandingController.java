package com.christmaswish.platform.share;

import com.christmaswish.platform.common.api.ApiException;
import com.christmaswish.platform.wall.WallService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.HtmlUtils;

@RestController
public class ShareLandingController {

    private final WallService wallService;
    private final ShareAssetService shareAssetService;

    public ShareLandingController(
            WallService wallService,
            ShareAssetService shareAssetService) {
        this.wallService = wallService;
        this.shareAssetService = shareAssetService;
    }

    @GetMapping(value = "/share/{shareCode}", produces = "text/html;charset=UTF-8")
    public ResponseEntity<String> shareLanding(@PathVariable String shareCode) {
        try {
            WallService.PublicWall wall = wallService.publicWall(shareCode);
            String title = HtmlUtils.htmlEscape(wall.title());
            String description = HtmlUtils.htmlEscape(
                    wall.intro() == null || wall.intro().isBlank()
                            ? "一封留给圣诞节的邀请，请来留下你的祝福。"
                            : wall.intro());
            String shareUrl = shareAssetService.publicShareUrl(shareCode);
            String treeUrl = shareAssetService.publicUrl("/tree/" + shareCode);
            String imageUrl = shareAssetService.publicUrl(
                    "/api/v1/public/walls/" + shareCode + "/share/og-image");
            String html = """
                    <!doctype html>
                    <html lang="zh-CN">
                    <head>
                      <meta charset="utf-8">
                      <meta name="viewport" content="width=device-width,initial-scale=1">
                      <title>%s</title>
                      <meta name="description" content="%s">
                      <meta property="og:type" content="website">
                      <meta property="og:site_name" content="Christmas Wish">
                      <meta property="og:title" content="%s">
                      <meta property="og:description" content="%s">
                      <meta property="og:url" content="%s">
                      <meta property="og:image" content="%s">
                      <meta property="og:image:width" content="1200">
                      <meta property="og:image:height" content="630">
                      <meta name="twitter:card" content="summary_large_image">
                      <link rel="canonical" href="%s">
                      <meta http-equiv="refresh" content="0;url=%s">
                      <style>
                        body{background:#071a15;color:#f4eedf;font:16px sans-serif;display:grid;min-height:100vh;place-content:center;padding:24px;text-align:center}
                        a{color:#d8b978}
                      </style>
                    </head>
                    <body>
                      <p>正在打开这棵圣诞树…</p>
                      <p><a href="%s">如果页面没有自动跳转，请点这里</a></p>
                    </body>
                    </html>
                    """.formatted(
                    title,
                    description,
                    title,
                    description,
                    shareUrl,
                    imageUrl,
                    shareUrl,
                    treeUrl,
                    treeUrl);
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType("text/html;charset=UTF-8"))
                    .body(html);
        } catch (ApiException exception) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .contentType(MediaType.parseMediaType("text/html;charset=UTF-8"))
                    .body("""
                            <!doctype html>
                            <html lang="zh-CN"><head><meta charset="utf-8"><title>圣诞树不存在</title></head>
                            <body><p>这棵圣诞树不存在或尚未发布。</p></body></html>
                            """);
        }
    }
}

