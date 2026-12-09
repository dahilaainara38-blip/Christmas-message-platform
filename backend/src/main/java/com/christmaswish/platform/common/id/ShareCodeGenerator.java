package com.christmaswish.platform.common.id;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

@Component
public class ShareCodeGenerator {

    private static final char[] ALPHABET =
            "23456789abcdefghjkmnpqrstuvwxyz".toCharArray();
    private final SecureRandom random = new SecureRandom();

    public String next() {
        char[] value = new char[10];
        for (int index = 0; index < value.length; index++) {
            value[index] = ALPHABET[random.nextInt(ALPHABET.length)];
        }
        return new String(value);
    }
}
