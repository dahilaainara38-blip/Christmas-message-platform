package com.christmaswish.platform.common.id;

import java.security.SecureRandom;

public final class IdGenerator {

    private static final char[] CROCKFORD = "0123456789ABCDEFGHJKMNPQRSTVWXYZ".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private IdGenerator() {
    }

    public static String newUlid() {
        char[] value = new char[26];
        long timestamp = System.currentTimeMillis();

        for (int index = 9; index >= 0; index--) {
            value[index] = CROCKFORD[(int) (timestamp & 31)];
            timestamp >>>= 5;
        }
        for (int index = 10; index < value.length; index++) {
            value[index] = CROCKFORD[RANDOM.nextInt(CROCKFORD.length)];
        }
        return new String(value);
    }
}
