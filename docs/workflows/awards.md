# awards workflow

Reading goals, streaks and badges.

**Planned.** Release B3. Steps, paths and refusals can change when it is built.

## Contents

- [Count a day of reading](#count-a-day-of-reading)

## Count a day of reading

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive<br/>reading.daily.completed.v1"]
  s0 --> s1
  s2["Update the goal and the<br/>streak. One rest day a<br/>week is allowed"]
  s1 --> s2
  s3{"Is no badge earned?"}
  s2 --> s3
  r3("Done")
  s3 -->|Yes| r3
  s4(["A badge, with no money<br/>value"])
  s3 -->|No| s4
```

---

[All workflows](README.md) · Service: [`services/awards`](../../services/awards/README.md) · Contract: [`contracts/openapi/awards/v1.yaml`](../../contracts/openapi/awards/v1.yaml)
