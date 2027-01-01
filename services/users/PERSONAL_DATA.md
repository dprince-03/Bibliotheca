# Personal data in users

Every personal field this service stores, and how the erasure worker removes it after the 30-day wait (`users.erasure.requested.v1`). See docs/SECURITY_AND_PRIVACY.md.

| Table or collection | Field | Why it is needed | On erasure |
| --- | --- | --- | --- |
| `profiles` | `display_name`, `language`, `country` | What the person tells us, shown to them and, for the name, to others | Deleted by the sweep 30 days after a deletion request |
| `preferences` | Reading and data settings | So settings follow the person to every device | Deleted by the sweep 30 days after a deletion request |
| `role_grants` | Which organisations the person works or worked for, and as what | To say who may act for an organisation | Deleted by the same sweep. `granted_by` and `revoked_by` keep only the ID of an erased person |
| `accounts` | ID, status and dates only | So a deleted account is never made again | Kept: holds nothing personal |

The email address is not here: it is kept only in `auth` (ADR 0023).
