package org.bibliotheca.library.domain;

import java.util.Currency;
import java.util.regex.Pattern;

/**
 * How an organisation lends (LIB-08).
 *
 * @param collectDays how long a reserved book waits to be collected
 * @param finePerDay null when there is none; required while fines are on
 */
public record LoanRules(
    int loanDays,
    int maxLoans,
    int maxRenewals,
    int collectDays,
    boolean finesEnabled,
    Money finePerDay) {

  /** Whole numbers in the currency's smallest unit, never floating point. */
  public record Money(long amountMinor, String currency) {

    private static final Pattern CODE = Pattern.compile("[A-Z]{3}");

    public Money {
      if (amountMinor < 1 || currency == null || !CODE.matcher(currency).matches()) {
        throw fine();
      }
      try {
        Currency.getInstance(currency);
      } catch (IllegalArgumentException e) {
        throw fine();
      }
    }

    private static InvalidValue fine() {
      return new InvalidValue(
          "FINE_INVALID", "A fine is a whole number above 0 and a currency code.");
    }
  }

  /** What applies until an organisation changes it (proposed). */
  public static final LoanRules DEFAULTS = new LoanRules(14, 5, 2, 3, false, null);

  public LoanRules {
    range(loanDays, 1, 365, "LOAN_DAYS_INVALID", "Loan days");
    range(maxLoans, 1, 100, "MAX_LOANS_INVALID", "The number of books");
    range(maxRenewals, 0, 20, "MAX_RENEWALS_INVALID", "Renewals");
    range(collectDays, 1, 30, "COLLECT_DAYS_INVALID", "Days to collect");
    if (finesEnabled && finePerDay == null) {
      throw new InvalidValue("FINE_REQUIRED", "Say how much the fine is for each day.");
    }
  }

  private static void range(int value, int min, int max, String code, String what) {
    if (value < min || value > max) {
      throw new InvalidValue(code, what + " must be from " + min + " to " + max + ".");
    }
  }
}
