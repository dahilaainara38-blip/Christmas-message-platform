package com.christmaswish.platform.message;

import com.christmaswish.platform.common.api.ApiException;
import com.christmaswish.platform.moderation.ModerationOutcome;
import com.christmaswish.platform.moderation.ModerationService;
import com.christmaswish.platform.wall.MessageWall;
import com.christmaswish.platform.wall.WallService;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MessageService {

    private final WallService wallService;
    private final WallMessageRepository messageRepository;
    private final DecorationAllocator decorationAllocator;
    private final MessageCryptoService cryptoService;
    private final ModerationService moderationService;
    private final Clock clock;

    public MessageService(
            WallService wallService,
            WallMessageRepository messageRepository,
            DecorationAllocator decorationAllocator,
            MessageCryptoService cryptoService,
            ModerationService moderationService,
            Clock clock) {
        this.wallService = wallService;
        this.messageRepository = messageRepository;
        this.decorationAllocator = decorationAllocator;
        this.cryptoService = cryptoService;
        this.moderationService = moderationService;
        this.clock = clock;
    }

    @Transactional
    public SubmitResult submit(String shareCode, SubmitCommand command) {
        MessageWall wall = wallService.requirePublicWall(shareCode);
        if (!wall.isAcceptingMessages()) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "WALL_CLOSED",
                    "这棵圣诞树已经停止接收新的祝福。");
        }

        long count = messageRepository.countByWallIdAndModerationStatusAndDeletedAtIsNull(
                wall.getId(),
                "APPROVED");
        if (count >= wall.getMaxMessages()) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "WALL_FULL",
                    "这棵圣诞树已经挂满祝福。");
        }

        String content = command.content().trim();
        String displayMode = command.displayMode().toUpperCase();
        String senderName = command.senderName() == null ? null : command.senderName().trim();
        if ("NAMED".equals(displayMode) && (senderName == null || senderName.isBlank())) {
            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "SENDER_NAME_REQUIRED",
                    "选择显示昵称时，请填写一个昵称。");
        }

        EncryptedValue encryptedContent = cryptoService.encrypt(content, wall.getId());
        EncryptedValue encryptedName = "NAMED".equals(displayMode)
                ? cryptoService.encrypt(senderName, wall.getId())
                : null;

        WallMessage message = messageRepository.save(new WallMessage(
                wall.getId(),
                encryptedContent.ciphertext(),
                encryptedContent.nonce(),
                displayMode,
                encryptedName == null ? null : encryptedName.ciphertext(),
                encryptedName == null ? null : encryptedName.nonce()));

        ModerationOutcome outcome = moderationService.review(content);
        DecorationReceipt decorationReceipt = null;
        if (outcome.approved()) {
            message.approve();
            messageRepository.save(message);
            WallDecoration decoration = decorationAllocator.allocate(message);
            decorationReceipt = new DecorationReceipt(
                    decoration.getSlotKey(),
                    decoration.getDecorationKind(),
                    decoration.getVisualVariant());
        } else {
            message.quarantine(outcome.reasonCode());
            messageRepository.save(message);
        }

        return new SubmitResult(
                true,
                messageRepository.countByWallIdAndModerationStatusAndDeletedAtIsNull(
                        wall.getId(),
                        "APPROVED"),
                decorationReceipt);
    }

    @Transactional(readOnly = true)
    public List<PrivateMessage> ownerMessages(String ownerEmail, String wallId) {
        MessageWall wall = wallService.requireOwnedWall(ownerEmail, wallId);
        Instant now = Instant.now(clock);
        if (wall.isLocked(now)) {
            throw new ApiException(
                    HttpStatus.LOCKED,
                    "MESSAGE_LOCKED",
                    "圣诞节才能拆开这份礼物。");
        }

        return messageRepository
                .findByWallIdAndModerationStatusAndDeletedAtIsNullOrderByCreatedAtAsc(
                        wallId,
                        "APPROVED")
                .stream()
                .map(message -> privateView(wallId, message))
                .toList();
    }

    @Transactional
    public PrivateMessage openMessage(String ownerEmail, String wallId, String messageId) {
        MessageWall wall = requireUnlockedOwnerWall(ownerEmail, wallId);
        WallMessage message = requireVisibleMessage(wall.getId(), messageId);
        message.markOpened(Instant.now(clock));
        messageRepository.save(message);
        return privateView(wall.getId(), message);
    }

    @Transactional
    public void deleteMessage(String ownerEmail, String wallId, String messageId) {
        MessageWall wall = requireUnlockedOwnerWall(ownerEmail, wallId);
        WallMessage message = requireVisibleMessage(wall.getId(), messageId);
        message.softDelete(Instant.now(clock));
        messageRepository.save(message);
    }

    private MessageWall requireUnlockedOwnerWall(String ownerEmail, String wallId) {
        MessageWall wall = wallService.requireOwnedWall(ownerEmail, wallId);
        if (wall.isLocked(Instant.now(clock))) {
            throw new ApiException(
                    HttpStatus.LOCKED,
                    "MESSAGE_LOCKED",
                    "圣诞节才能拆开这份礼物。");
        }
        return wall;
    }

    private WallMessage requireVisibleMessage(String wallId, String messageId) {
        return messageRepository.findById(messageId)
                .filter(message -> wallId.equals(message.getWallId()))
                .filter(message -> "APPROVED".equals(message.getModerationStatus()))
                .filter(message -> message.getDeletedAt() == null)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "MESSAGE_NOT_FOUND",
                        "留言不存在。"));
    }

    private PrivateMessage privateView(String wallId, WallMessage message) {
        return new PrivateMessage(
                message.getId(),
                cryptoService.decrypt(
                        message.getContentCiphertext(),
                        message.getContentNonce(),
                        wallId),
                "NAMED".equals(message.getDisplayMode())
                        ? cryptoService.decrypt(
                                message.getSenderNameCiphertext(),
                                message.getSenderNameNonce(),
                                wallId)
                        : null,
                message.getDisplayMode(),
                message.getCreatedAt(),
                message.getOpenedAt());
    }

    public record SubmitCommand(
            String content,
            String senderName,
            String displayMode) {
    }

    public record DecorationReceipt(String slot, String kind, String variant) {
    }

    public record SubmitResult(
            boolean accepted,
            long messageCount,
            DecorationReceipt decoration) {
    }

    public record PrivateMessage(
            String id,
            String content,
            String senderName,
            String displayMode,
            Instant createdAt,
            Instant openedAt) {
    }
}
