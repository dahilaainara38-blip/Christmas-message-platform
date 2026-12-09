package com.christmaswish.platform.theme;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ThemeController {

    private final ThemeService themeService;

    public ThemeController(ThemeService themeService) {
        this.themeService = themeService;
    }

    @GetMapping("/api/v1/public/themes/christmas-tree")
    public ThemeService.ThemeTemplateView template() {
        return themeService.template();
    }

    @GetMapping("/api/v1/walls/{wallId}/theme")
    public ThemeService.WallThemeView current(
            Authentication authentication,
            @PathVariable String wallId) {
        return themeService.current(authentication.getName(), wallId);
    }

    @PutMapping("/api/v1/walls/{wallId}/theme")
    public ThemeService.WallThemeView update(
            Authentication authentication,
            @PathVariable String wallId,
            @Valid @RequestBody ThemeRequest request) {
        return themeService.update(
                authentication.getName(),
                wallId,
                new ThemeService.ThemeCommand(
                        request.background(),
                        request.palette(),
                        request.topper()));
    }

    public record ThemeRequest(
            @NotBlank String background,
            @NotBlank String palette,
            @NotBlank String topper) {
    }
}
