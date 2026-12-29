package org.bibliotheca.auth.infrastructure;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Encrypts secrets auth keeps in its database (ADR 0021): private signing keys now, and
 * authenticator secrets later. AES-256-GCM under one master key that never enters the database.
 *
 * <p>A sealed value is {@code version (1 byte) | nonce (12) | ciphertext and tag}. The version
 * names the master key, so a new one can be added later and old values still opened. The context,
 * such as the row's ID, is bound to the value: a sealed value copied to another row will not open.
 */
public final class SecretBox {

  private static final byte VERSION = 1;
  private static final int NONCE_BYTES = 12;
  private static final int TAG_BITS = 128;

  private final SecretKey masterKey;
  private final SecureRandom random = new SecureRandom();

  private SecretBox(byte[] key) {
    this.masterKey = new SecretKeySpec(key, "AES");
  }

  /**
   * @param base64 32 random bytes in base64, such as from {@code openssl rand -base64 32}
   */
  public static SecretBox fromBase64(String base64) {
    if (base64 == null || base64.isBlank()) {
      throw new IllegalStateException("bibliotheca.auth.master-key (AUTH_MASTER_KEY) must be set");
    }
    byte[] key;
    try {
      key = Base64.getDecoder().decode(base64.strip());
    } catch (IllegalArgumentException e) {
      throw new IllegalStateException("AUTH_MASTER_KEY must be base64");
    }
    if (key.length != 32) {
      throw new IllegalStateException("AUTH_MASTER_KEY must be 32 bytes, base64 encoded");
    }
    return new SecretBox(key);
  }

  public byte[] seal(byte[] plaintext, String context) {
    byte[] nonce = new byte[NONCE_BYTES];
    random.nextBytes(nonce);
    try {
      Cipher cipher = cipher(Cipher.ENCRYPT_MODE, nonce, context);
      byte[] sealed = cipher.doFinal(plaintext);
      return ByteBuffer.allocate(1 + NONCE_BYTES + sealed.length)
          .put(VERSION)
          .put(nonce)
          .put(sealed)
          .array();
    } catch (GeneralSecurityException e) {
      throw new IllegalStateException("could not encrypt", e);
    }
  }

  /**
   * @throws IllegalStateException if the value was changed, belongs to another context, or was
   *     sealed under another master key
   */
  public byte[] open(byte[] sealed, String context) {
    if (sealed.length < 1 + NONCE_BYTES + TAG_BITS / 8 || sealed[0] != VERSION) {
      throw new IllegalStateException("not a sealed value of a known version");
    }
    byte[] nonce = new byte[NONCE_BYTES];
    System.arraycopy(sealed, 1, nonce, 0, NONCE_BYTES);
    try {
      Cipher cipher = cipher(Cipher.DECRYPT_MODE, nonce, context);
      return cipher.doFinal(sealed, 1 + NONCE_BYTES, sealed.length - 1 - NONCE_BYTES);
    } catch (GeneralSecurityException e) {
      // No detail: it would only help someone guessing.
      throw new IllegalStateException("could not open a sealed value");
    }
  }

  private Cipher cipher(int mode, byte[] nonce, String context) throws GeneralSecurityException {
    Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
    cipher.init(mode, masterKey, new GCMParameterSpec(TAG_BITS, nonce));
    cipher.updateAAD(new byte[] {VERSION});
    cipher.updateAAD(context.getBytes(StandardCharsets.UTF_8));
    return cipher;
  }
}
