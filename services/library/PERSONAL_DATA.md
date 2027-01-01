# Personal data in library

Every personal field this service stores, and how it goes when a person's account is erased (`users.account.deleted.v1`). See docs/SECURITY_AND_PRIVACY.md.

| Table or collection | Field | Why it is needed | On erasure |
| --- | --- | --- | --- |
| `tenants`, `applications`, `branches`, `application_documents`, `application_decisions` | What a person registered, before approval | So platform staff can decide it | Deleted |
| The same, once approved | `created_by`, `reviewer_id`, `decided_by`: account IDs only | Who registered and who decided | Kept: an ID means nothing once the account is gone, and the library belongs to the organisation |
| `application_decisions` | `reason`: a reviewer's words | So the owner knows why | Goes with the application if it was never approved |
| `staff_invitations` | `email_hint`, `email_hash` | To tell invitations apart, and notice the same address again | Removed 30 days after the invitation ends, for everyone |

The address an invitation goes to is passed to `notification` and never stored (ADR 0023).

Registration documents are kept by `files`. `document_releases` holds the IDs of those to delete, with the uploader's account ID, until `files` has deleted them.
