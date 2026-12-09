package com.christmaswish.platform.wall;

import com.christmaswish.platform.auth.AppUser;
import com.christmaswish.platform.auth.AuthService;
import com.christmaswish.platform.common.api.ApiException;
import com.christmaswish.platform.common.id.ShareCodeGenerator;
import com.christmaswish.platform.festival.Festival;
import com.christmaswish.platform.festival.FestivalRepository;
import com.christmaswish.platform.message.WallDecorationRepository;
import com.christmaswish.platform.message.WallMessageRepository;
import com.christmaswish.platform.theme.ThemeTemplate;
import com.christmaswish.platform.theme.ThemeTemplateRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WallService {

    private final MessageWallRepository wallRepository;
    private final WallThemeRepository wallThemeRepository;
    private final FestivalRepository festivalRepository;
    private final ThemeTemplateRepository themeTemplateRepository;
    private final WallMessageRepository messageRepository;
    private final WallDecorationRepository decorationRepository;
    private final AuthService authService;
    private final ShareCodeGenerator shareCodeGenerator;
    private final Clock clock;

    public WallService(
            MessageWallRepository wallRepository,
            WallThemeRepository wallThemeRepository,
            FestivalRepository festivalRepository,
            ThemeTemplateRepository themeTemplateRepository,
            WallMessageRepository messageRepository,
            WallDecorationRepository decorationRepository,
            AuthService authService,
            ShareCodeGenerator shareCodeGenerator,
            Clock clock) {
        this.wallRepository = wallRepository;
        this.wallThemeRepository = wallThemeRepository;
        this.festivalRepository = festivalRepository;
        this.themeTemplateRepository = themeTemplateRepository;
        this.messageRepository = messageRepository;
        this.decorationRepository = decorationRepository;
        this.authService = authService;
        this.shareCodeGenerator = shareCodeGenerator;
        this.clock = clock;
    }

    @Transactional
    public WallDetail create(String ownerEmail, CreateWallCommand command) {
        AppUser owner = authService.requireByEmail(ownerEmail);
        validateUnlockAt(command.unlockAt());

        Festival festival = festivalRepository.findByCodeAndEnabledTrue("CHRISTMAS")
                .orElseThrow(() -> new ApiException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "FESTIVAL_UNAVAILABLE",
                        "圣诞主题暂时不可用。"));
        ThemeTemplate template = themeTemplateRepository
                .findFirstByTemplateKeyAndStatusOrderByTemplateVersionDesc("christmas-tree", "PUBLISHED")
                .orElseThrow(() -> new ApiException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "TEMPLATE_UNAVAILABLE",
                        "圣诞树模板暂时不可用。"));

        MessageWall wall = wallRepository.save(new MessageWall(
                owner.getId(),
                festival.getId(),
                template.getId(),
                nextShareCode(),
                command.title().trim(),
                trimToNull(command.recipientName()),
                trimToNull(command.intro()),
                command.unlockAt()));

        wallThemeRepository.save(new WallTheme(
                wall.getId(),
                template.getConfigSchemaVersion(),
                template.getDefaultConfig()));

        return detail(wall);
    }

    @Transactional
    public WallDetail update(String ownerEmail, String wallId, UpdateWallCommand command) {
        MessageWall wall = requireOwnedWall(ownerEmail, wallId);
        boolean hasMessages = approvedCount(wallId) > 0;
        Instant now = Instant.now(clock);

        if (hasMessages && !command.unlockAt().equals(wall.getUnlockAt())) {
            if (!now.isBefore(wall.getUnlockAt())) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "UNLOCK_ALREADY_REACHED",
                        "解锁已经发生，不能重新锁定。");
            }
            if (command.unlockAt().isBefore(wall.getUnlockAt())) {
                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "UNLOCK_CANNOT_MOVE_EARLIER",
                        "收到祝福后只能延后解锁时间。");
            }
            validateUnlockAt(command.unlockAt());
        } else if (!hasMessages) {
            validateUnlockAt(command.unlockAt());
        }

        wall.updateDetails(
                command.title().trim(),
                trimToNull(command.recipientName()),
                trimToNull(command.intro()));
        wall.changeUnlockAt(command.unlockAt());
        return detail(wallRepository.save(wall));
    }

    @Transactional
    public WallDetail publish(String ownerEmail, String wallId) {
        MessageWall wall = requireOwnedWall(ownerEmail, wallId);
        if ("DRAFT".equals(wall.getLifecycleStatus())) {
            validateUnlockAt(wall.getUnlockAt());
            wall.publish();
            wallRepository.save(wall);
        }
        return detail(wall);
    }

    @Transactional
    public WallDetail setAcceptingMessages(String ownerEmail, String wallId, boolean accepting) {
        MessageWall wall = requireOwnedWall(ownerEmail, wallId);
        wall.setAcceptingMessages(accepting);
        return detail(wallRepository.save(wall));
    }

    @Transactional(readOnly = true)
    public List<WallSummary> listMine(String ownerEmail) {
        AppUser owner = authService.requireByEmail(ownerEmail);
        Instant now = Instant.now(clock);
        return wallRepository.findByOwnerUserIdAndDeletedAtIsNullOrderByCreatedAtDesc(owner.getId())
                .stream()
                .map(wall -> summary(wall, now))
                .toList();
    }

    @Transactional(readOnly = true)
    public WallDetail detailForOwner(String ownerEmail, String wallId) {
        return detail(requireOwnedWall(ownerEmail, wallId));
    }

    @Transactional(readOnly = true)
    public PublicWall publicWall(String shareCode) {
        MessageWall wall = wallRepository
                .findByShareCodeAndLifecycleStatusAndDeletedAtIsNull(shareCode, "PUBLISHED")
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "WALL_NOT_FOUND",
                        "这棵圣诞树不存在或尚未发布。"));
        Instant now = Instant.now(clock);
        Map<String, Object> theme = wallThemeRepository.findByWallId(wall.getId())
                .map(WallTheme::getConfig)
                .orElse(Map.of());

        List<DecorationView> decorations = decorationRepository.findVisibleByWallId(wall.getId())
                .stream()
                .map(decoration -> new DecorationView(
                        decoration.getSlotKey(),
                        decoration.getDecorationKind(),
                        decoration.getVisualVariant()))
                .toList();

        return new PublicWall(
                wall.getShareCode(),
                wall.getTitle(),
                wall.getRecipientName(),
                wall.getIntro(),
                theme,
                approvedCount(wall.getId()),
                wall.isLocked(now),
                wall.getUnlockAt(),
                wall.isAcceptingMessages(),
                decorations);
    }

    @Transactional(readOnly = true)
    public MessageWall requirePublicWall(String shareCode) {
        return wallRepository
                .findByShareCodeAndLifecycleStatusAndDeletedAtIsNull(shareCode, "PUBLISHED")
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "WALL_NOT_FOUND",
                        "这棵圣诞树不存在或尚未发布。"));
    }

    @Transactional(readOnly = true)
    public MessageWall requireOwnedWall(String ownerEmail, String wallId) {
        AppUser owner = authService.requireByEmail(ownerEmail);
        MessageWall wall = wallRepository.findByIdAndDeletedAtIsNull(wallId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "WALL_NOT_FOUND",
                        "留言墙不存在。"));
        if (!wall.getOwnerUserId().equals(owner.getId())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "WALL_NOT_FOUND", "留言墙不存在。");
        }
        return wall;
    }

    private WallDetail detail(MessageWall wall) {
        Instant now = Instant.now(clock);
        return new WallDetail(
                wall.getId(),
                wall.getShareCode(),
                wall.getTitle(),
                wall.getRecipientName(),
                wall.getIntro(),
                wall.getLifecycleStatus(),
                wall.getUnlockAt(),
                wall.isLocked(now),
                wall.isAcceptingMessages(),
                approvedCount(wall.getId()),
                wall.getMaxMessages(),
                wall.getCreatedAt());
    }

    private WallSummary summary(MessageWall wall, Instant now) {
        return new WallSummary(
                wall.getId(),
                wall.getShareCode(),
                wall.getTitle(),
                wall.getLifecycleStatus(),
                wall.getUnlockAt(),
                wall.isLocked(now),
                wall.isAcceptingMessages(),
                approvedCount(wall.getId()));
    }

    private long approvedCount(String wallId) {
        return messageRepository.countByWallIdAndModerationStatusAndDeletedAtIsNull(
                wallId,
                "APPROVED");
    }

    private void validateUnlockAt(Instant unlockAt) {
        Instant now = Instant.now(clock);
        if (!unlockAt.isAfter(now)) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_UNLOCK_TIME",
                    "解锁时间必须晚于当前时间。");
        }
        if (unlockAt.isAfter(now.plus(Duration.ofDays(366)))) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_UNLOCK_TIME",
                    "解锁时间不能超过一年。");
        }
    }

    private String nextShareCode() {
        String code;
        do {
            code = shareCodeGenerator.next();
        } while (wallRepository.existsByShareCode(code));
        return code;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    public record CreateWallCommand(
            String title,
            String recipientName,
            String intro,
            Instant unlockAt) {
    }

    public record UpdateWallCommand(
            String title,
            String recipientName,
            String intro,
            Instant unlockAt) {
    }

    public record WallSummary(
            String id,
            String shareCode,
            String title,
            String lifecycleStatus,
            Instant unlockAt,
            boolean locked,
            boolean acceptingMessages,
            long messageCount) {
    }

    public record WallDetail(
            String id,
            String shareCode,
            String title,
            String recipientName,
            String intro,
            String lifecycleStatus,
            Instant unlockAt,
            boolean locked,
            boolean acceptingMessages,
            long messageCount,
            int maxMessages,
            Instant createdAt) {
    }

    public record DecorationView(String slot, String kind, String variant) {
    }

    public record PublicWall(
            String shareCode,
            String title,
            String recipientName,
            String intro,
            Map<String, Object> theme,
            long messageCount,
            boolean locked,
            Instant unlockAt,
            boolean acceptingMessages,
            List<DecorationView> decorations) {
    }
}
