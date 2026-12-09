package com.christmaswish.platform.theme;

import com.christmaswish.platform.common.api.ApiException;
import com.christmaswish.platform.wall.MessageWall;
import com.christmaswish.platform.wall.MessageWallRepository;
import com.christmaswish.platform.wall.WallService;
import com.christmaswish.platform.wall.WallTheme;
import com.christmaswish.platform.wall.WallThemeRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ThemeService {

    private static final String TEMPLATE_KEY = "christmas-tree";

    private final ThemeTemplateRepository templateRepository;
    private final WallThemeRepository wallThemeRepository;
    private final MessageWallRepository wallRepository;
    private final WallService wallService;

    public ThemeService(
            ThemeTemplateRepository templateRepository,
            WallThemeRepository wallThemeRepository,
            MessageWallRepository wallRepository,
            WallService wallService) {
        this.templateRepository = templateRepository;
        this.wallThemeRepository = wallThemeRepository;
        this.wallRepository = wallRepository;
        this.wallService = wallService;
    }

    @Transactional(readOnly = true)
    public ThemeTemplateView template() {
        return templateView(requireActiveTemplate());
    }

    @Transactional(readOnly = true)
    public WallThemeView current(String ownerEmail, String wallId) {
        MessageWall wall = wallService.requireOwnedWall(ownerEmail, wallId);
        ThemeTemplate template = template(wall);
        WallTheme theme = requireTheme(wallId);
        return new WallThemeView(
                wallId,
                theme.getConfig(),
                options(template),
                templateView(template).defaultConfig());
    }

    @Transactional
    public WallThemeView update(String ownerEmail, String wallId, ThemeCommand command) {
        MessageWall wall = wallService.requireOwnedWall(ownerEmail, wallId);
        ThemeTemplate template = template(wall);
        validateOption(template, "backgrounds", "background", command.background());
        validateOption(template, "palettes", "palette", command.palette());
        validateOption(template, "toppers", "topper", command.topper());

        WallTheme theme = requireTheme(wallId);
        Map<String, Object> config = new LinkedHashMap<>(theme.getConfig());
        config.put("background", command.background());
        config.put("palette", command.palette());
        config.put("topper", command.topper());
        theme.updateConfig(config);
        wallThemeRepository.save(theme);

        wall.markConfigurationChanged();
        wallRepository.save(wall);

        return new WallThemeView(
                wallId,
                theme.getConfig(),
                options(template),
                templateView(template).defaultConfig());
    }

    private ThemeTemplate template(MessageWall wall) {
        return templateRepository.findById(wall.getThemeTemplateId())
                .filter(template -> TEMPLATE_KEY.equals(template.getTemplateKey()))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "THEME_TEMPLATE_NOT_FOUND",
                        "这棵树使用的主题模板不存在。"));
    }

    private ThemeTemplate requireActiveTemplate() {
        return templateRepository
                .findFirstByTemplateKeyAndStatusOrderByTemplateVersionDesc(
                        TEMPLATE_KEY,
                        "PUBLISHED")
                .orElseThrow(() -> new ApiException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "TEMPLATE_UNAVAILABLE",
                        "圣诞主题暂时不可用。"));
    }

    private WallTheme requireTheme(String wallId) {
        return wallThemeRepository.findByWallId(wallId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "WALL_THEME_NOT_FOUND",
                        "这棵树的主题配置不存在。"));
    }

    private void validateOption(
            ThemeTemplate template,
            String capabilityKey,
            String field,
            String value) {
        if (!stringList(template.getCapabilities(), capabilityKey).contains(value)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_THEME_OPTION",
                    "主题选项无效，请重新选择。");
        }
    }

    private ThemeTemplateView templateView(ThemeTemplate template) {
        return new ThemeTemplateView(
                template.getTemplateKey(),
                template.getDisplayName(),
                template.getRendererKey(),
                template.getConfigSchemaVersion(),
                options(template),
                template.getDefaultConfig());
    }

    private Map<String, List<String>> options(ThemeTemplate template) {
        Map<String, List<String>> options = new LinkedHashMap<>();
        options.put("backgrounds", stringList(template.getCapabilities(), "backgrounds"));
        options.put("palettes", stringList(template.getCapabilities(), "palettes"));
        options.put("toppers", stringList(template.getCapabilities(), "toppers"));
        return options;
    }

    private List<String> stringList(Map<String, Object> source, String key) {
        Object value = source.get(key);
        if (!(value instanceof List<?> list)) {
            return List.of();
        }
        return list.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .toList();
    }

    public record ThemeCommand(
            String background,
            String palette,
            String topper) {
    }

    public record ThemeTemplateView(
            String templateKey,
            String displayName,
            String rendererKey,
            int schemaVersion,
            Map<String, List<String>> options,
            Map<String, Object> defaultConfig) {
    }

    public record WallThemeView(
            String wallId,
            Map<String, Object> config,
            Map<String, List<String>> options,
            Map<String, Object> defaultConfig) {
    }
}
