package com.christmaswish.platform.message;

public record EncryptedValue(byte[] ciphertext, byte[] nonce) {
}
