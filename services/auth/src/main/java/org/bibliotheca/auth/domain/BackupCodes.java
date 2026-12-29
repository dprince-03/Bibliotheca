package org.bibliotheca.auth.domain;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * One-time codes for when the authenticator app is lost (ACC-04). Ten codes of 10 characters from
 * an alphabet without look-alikes (no 0, O, 1, I or L): about 50 bits each. Shown once; only a hash
 * is kept, salted with the account so equal codes in two accounts hash differently.
 */
public final class BackupCodes {

  public static final int COUNT = 10;
  private static final char[] ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ".toCharArray();
  private static final SecureRandom RANDOM = new SecureRandom();

  private BackupCodes() {}

  /** Shown as {@code XXXXX-XXXXX}. */
  public static List<String> create() {
    List<String> codes = new ArrayList<>();
    for (int i = 0; i < COUNT; i++) {
      StringBuilder code = new StringBuilder();
      for (int c = 0; c < 10; c++) {
        if (c == 5) {
          code.append('-');
        }
        code.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
      }
      codes.add(code.toString());
    }
    return List.copyOf(codes);
  }

  /** Whether the input looks like a backup code rather than an app code. */
  public static boolean looksLikeOne(String input) {
    return input != null && normalise(input).length() == 10;
  }

  /** Ignores case, spaces and the dash, so a code typed by hand still matches. */
  public static byte[] hash(UUID accountId, String code) {
    return SecretToken.hash(accountId + ":" + normalise(code));
  }

  private static String normalise(String code) {
    return code.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
  }
}
