# Personal data in files

Every personal field this service stores, and how it goes when a person's account is erased (`users.account.deleted.v1`). See docs/SECURITY_AND_PRIVACY.md.

| Table or bucket | Field | Why it is needed | On erasure |
| --- | --- | --- | --- |
| `files` | `account_id`, `tenant_id`: IDs only | Who uploaded it, and their daily limit | Removed with the file |
| Quarantine and documents buckets | The file itself, which can hold anything | It is what the person sent | Removed if no service uses it. Otherwise the owning service decides, and deletes it here |

The name of a file is never asked for or stored. Files nobody uses go after 30 days, for everyone.
