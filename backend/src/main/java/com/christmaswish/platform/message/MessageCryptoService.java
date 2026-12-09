package com.christmaswish.platform.message;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class MessageCryptoService {

    private static final int GCM_TAG_BITS = 128;
    private static final int NONCE_BYTES = 12;

    private final byte[] masterKey;
    private final SecureRandom random = new SecureRandom();

    public MessageCryptoService(@Value("${app.security.message-master-key}") String encodedKey) {
        this.masterKey = Base64.getDecoder().decode(encodedKey);
        if (masterKey.length < 32) {
            throw new IllegalArgumentException("Message master key must contain at least 32 bytes");
        }
    }

    public EncryptedValue encrypt(String value, String wallId) {
        try {
            byte[] nonce = new byte[NONCE_BYTES];
            random.nextBytes(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(
                    Cipher.ENCRYPT_MODE,
                    new SecretKeySpec(deriveWallKey(wallId), "AES"),
                    new GCMParameterSpec(GCM_TAG_BITS, nonce));
            cipher.updateAAD(wallId.getBytes(StandardCharsets.UTF_8));
            return new EncryptedValue(
                    cipher.doFinal(value.getBytes(StandardCharsets.UTF_8)),
                    nonce);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Unable to encrypt message", exception);
        }
    }

    public String decrypt(byte[] ciphertext, byte[] nonce, String wallId) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(
                    Cipher.DECRYPT_MODE,
                    new SecretKeySpec(deriveWallKey(wallId), "AES"),
                    new GCMParameterSpec(GCM_TAG_BITS, nonce));
            cipher.updateAAD(wallId.getBytes(StandardCharsets.UTF_8));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Unable to decrypt message", exception);
        }
    }

    private byte[] deriveWallKey(String wallId) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(masterKey);
            digest.update("christmas-wish-message-v1".getBytes(StandardCharsets.UTF_8));
            digest.update(wallId.getBytes(StandardCharsets.UTF_8));
            return digest.digest();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Unable to derive message key", exception);
        }
    }
}
