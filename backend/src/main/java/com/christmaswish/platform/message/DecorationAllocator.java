package com.christmaswish.platform.message;

import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DecorationAllocator {

    private static final List<String> KINDS =
            List.of("bauble", "bell", "gift", "letter");
    private static final List<String> VARIANTS =
            List.of("champagne", "berry", "pine", "cream");

    private final WallDecorationRepository decorationRepository;

    public DecorationAllocator(WallDecorationRepository decorationRepository) {
        this.decorationRepository = decorationRepository;
    }

    public WallDecoration allocate(WallMessage message) {
        return decorationRepository.findByMessageId(message.getId())
                .orElseGet(() -> {
                    int index = Math.toIntExact(
                            decorationRepository.countByWallId(message.getWallId())) + 1;
                    return decorationRepository.save(new WallDecoration(
                            message.getWallId(),
                            message.getId(),
                            KINDS.get((index - 1) % KINDS.size()),
                            VARIANTS.get((index - 1) % VARIANTS.size()),
                            "tree-%03d".formatted(index),
                            index));
                });
    }
}
