# Template: a resource in a Java service

Example: renewals in `borrow` (`POST /v1/loans/{id}/renewals`).

```
contracts/openapi/borrow/v1.yaml                         path + schemas (first, own pull request)
contracts/proto/bibliotheca/borrow/v1/loan_events.proto  LoanRenewed event, if new

services/borrow/
  src/main/resources/db/migration/V12__loan_renewals.sql
  src/main/java/org/bibliotheca/borrow/
    domain/loan/Loan.java                   renew(rules, clock): checks limit and waiting reservations
    domain/loan/RenewalRefused.java         domain exception with a stable code
    application/loan/RenewLoan.java         use case: load, authorise, renew, save, outbox
    api/loan/LoanRenewalController.java     POST /v1/loans/{id}/renewals
    api/loan/RenewalResponse.java           response record
    infrastructure/persistence/LoanRepository.java
    infrastructure/outbox/OutboxWriter.java
  src/test/java/org/bibliotheca/borrow/
    domain/loan/LoanTest.java               rules: limit, someone waiting
    application/loan/RenewLoanIT.java       Testcontainers PostgreSQL; tenant isolation
    api/loan/LoanRenewalContractTest.java   matches the OpenAPI spec
```

## Use case shape

```java
@Transactional
public RenewalResult renew(UUID loanId, Caller caller, String idempotencyKey) {
    Loan loan = loans.findVisible(loanId, caller)          // tenant + ownership; empty → 404
        .orElseThrow(() -> new NotFound("LOAN_NOT_FOUND"));
    LoanRules rules = loanRules.forTenant(loan.tenantId());
    boolean someoneWaiting = reservations.anyWaiting(loan.bookId(), loan.tenantId());

    Loan renewed = loan.renew(rules, someoneWaiting, clock); // throws RenewalRefused (422)
    loans.save(renewed);                                      // version check → 409
    outbox.add("borrow.loan.renewed.v1", renewed.id(),
               LoanRenewed.of(renewed));                      // IDs and facts only
    return RenewalResult.from(renewed);
}
```

- The idempotency key is checked and stored by a filter shared within the service, returning the stored response for repeats.
- `findVisible` runs under row-level security (`set local app.tenant_id`) and also checks the caller's role or that the loan is theirs.
- The clock is injected so due dates are testable.
