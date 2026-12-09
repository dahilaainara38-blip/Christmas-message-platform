package com.christmaswish.platform.message;

import com.christmaswish.platform.common.api.ApiException;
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

    private static final List<String> DECORATION_KINDS =
            List.of("bauble", "bell", "gift", "letter");
    private static final List<String> DECORATION_VARIANTS =
            List.of("champagne", "berry", "pine", "cream");

    private final WallService wallService;
    private final WallMessageRepository messageRepository;
    private final WallDecorationRepository decorationRepository;
    private final MessageCryptoService cryptoService;
    private final Clock clock;

    public MessageService(
            WallService wallService,
            WallMessageRepository messageRepository,
            WallDecorationRepository decorationRepository,
            MessageCryptoService cryptoService,
            Clock clock) {
        this.wallService = wallService;
        this.messageRepository = messageRepository;
        this.decorationRepository = decorationRepository;
        this.cryptoService = cryptoService;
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
        message.approve();
        messageRepository.save(message);

        int decorationIndex = (int) count + 1;
        WallDecoration decoration = decorationRepository.save(new WallDecoration(
                wall.getId(),
                message.getId(),
                DECORATION_KINDS.get((decorationIndex - 1) % DECORATION_KINDS.size()),
                DECORATION_VARIANTS.get((decorationIndex - 1) % DECORATION_VARIANTS.size()),
                "tree-%03d".formatted(decorationIndex),
                decorationIndex));

        return new SubmitResult(
                true,
                count + 1,
                new DecorationReceipt(
                        decoration.getSlotKey(),
                        decoration.getDecorationKind(),
                        decoration.getVisualVariant()));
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
                .map(message -> new PrivateMessage(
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
                        "NAMED".equals(message.getDisplayMode()) ? "NAMED" : "ANONYMOUS",
                        message.getCreatedAt()))
                .toList();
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
            Instant createdAt) {
    }
}
