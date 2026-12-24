# Glossary

Use these words in code, docs and the interface. The interface words also appear in the design doc's Content and terms tab.

| Term | Meaning | In code |
| --- | --- | --- |
| Account | One person's sign-in, for life | `account`, owned by `auth` and `users` |
| Account type | Reader, author, library or school, chosen in the switcher | `account_type` |
| Active member | A member who borrowed, read or signed in during the last 30 days | `active_member` |
| Assigned reading | A book a teacher set for a class or student, with a due date | `assignment` (`classroom`) |
| Branch | One physical place of a library | `branch` |
| Class | Students taught together; at a university, a course | `class` (`classroom`) |
| Class licence | A licence for every student in one class for a term or year | `licence.type = class` |
| Class materials | Documents, e-books and links a teacher shares with a class | `material` |
| Copy | One physical item of a printed book, with a barcode | `copy` (`borrow`) |
| Desk | Where librarians lend and take back books | – |
| Free read | One of three free books a free account can open in 21 days | `free_read` |
| Graduated | A student who finished at the school; keeps their account, loses student privileges | `enrolment.status = graduated` (`classroom`) |
| Hard copy | A printed copy collected from a library | – |
| Licence | What a library or school buys to lend an author's e-book: one copy, pay per read, whole library, class | `licence` |
| Loan | A book a reader has borrowed | `loan` |
| Member | A reader who has joined a library or school | `member` |
| Membership | A reader's place in a library or school | `membership` |
| Pen name | The name an author publishes under | `pen_name` |
| Plan | What a library or school pays the platform for; also a library's membership option for readers | `platform_plan`, `membership_plan` |
| Queue | Readers waiting for a one-copy e-book | `queue_entry` |
| Reservation | A copy kept for a reader to collect | `reservation` |
| Seller | The library, school or author that receives the money for a sale | `seller_tenant_id` |
| Service fee | The platform's fee added to a sale | `service_fee` |
| Soft copy | A digital copy opened in the app | – |
| Tenant | An organisation that owns data: an author organisation, a library or a school | `tenant`, `tenant_id` |
| Two-step sign-in | A code needed after the password | `mfa` |
