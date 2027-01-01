# analytics workflow

Turns events into dashboards.

**Planned.** Slice 12. Steps, paths and refusals can change when it is built.

## The whole workflow

```mermaid
flowchart LR
  all([Events from every service]) --> count[Count and add up] --> dash[(Dashboards)]
  dash --> lib[Libraries]
  dash --> aut[Authors]
```

## Contents

- [Count what happens](#count-what-happens)
- [See a dashboard: dashboards](#see-a-dashboard-dashboards)

## Count what happens

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive an event from any<br/>service"]
  s0 --> s1
  s2{"Was it counted before?"}
  s1 --> s2
  r2("Nothing changes")
  s2 -->|Yes| r2
  s3["Add it to the totals"]
  s2 -->|No| s3
  s4(["Dashboards show it"])
  s3 --> s4
```

- `analytics` never reads another service's database.

## See a dashboard: `dashboards`

Started by: a library or an author.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it their own dashboard?"}
  s0 --> s1
  r1("Refused")
  s1 -->|No| r1
  s2{"Is it a library?"}
  s1 -->|Yes| s2
  r2("Loans, returns, overdue,<br/>reservations, members<br/>against the plan, earnings")
  s2 -->|Yes| r2
  s3(["For an author: sales,<br/>licences and earnings, as<br/>totals only"])
  s2 -->|No| s3
```

---

[All workflows](README.md) · Service: [`services/analytics`](../../services/analytics/README.md) · Contract: [`contracts/openapi/analytics/v1.yaml`](../../contracts/openapi/analytics/v1.yaml)
