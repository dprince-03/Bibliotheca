# contracts

What services share, and the only thing they share: language-neutral API and message definitions (ADR 0010). Never code in one language.

| Folder | Holds |
| --- | --- |
| `openapi/<service>/v1.yaml` | Each service's REST API (OpenAPI 3.1). `openapi/common/v1.yaml` holds problem details and paging parameters |
| `proto/bibliotheca/<service>/v1/` | Kafka events (`events.proto`) and RabbitMQ jobs (`jobs.proto`) in Protobuf |
| `proto/bibliotheca/common/v1/` | The envelope every message carries, and `Money` |

The release 1 events and jobs come from [docs/EVENTS_AND_JOBS.md](../docs/EVENTS_AND_JOBS.md). Payload types the docs do not fix are marked "not decided" in comments. Job payloads the docs do not list carry only the envelope.

## Rules

- Add fields; never reuse or renumber one. A breaking change is a new version: `/v2` paths, a `.v2` topic, a `v2` package.
- CI runs `buf lint` and `buf breaking` on every change (`make test`).
- No personal data in events or jobs: carry IDs.

## Run it

- `make lint`: buf lint and Redocly lint
- `make breaking`: compare with `main`
- `make build`: compile the Protobuf files
