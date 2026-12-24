# 0012. Readium LCP for copy protection

- Status: Accepted (owner's decision, 2026-12-11)
- Date: 2026-12-14

## Context

Authors choose whether their books are copy-protected; protected books open on up to 5 devices per reader (decided). Libraries need loans that end by themselves.

## Decision

Use Readium LCP for protected e-books in the apps. The license server is based on the open-source Readium LCP server; licences are issued by `files` when `borrow` allows access.

## Consequences

- Production use needs EDRLab certification and a yearly fee; production client libraries come from EDRLab after signing their terms.
- Web and desktop readers need a separate protection approach (deterrents: streaming, no print, watermarks) unless an LCP module covers them.
- If certification isn't ready, release 1 launches with protection off and authors are told.

## Alternatives considered

- Building our own DRM: insecure and expensive.
- Adobe DRM: higher costs and closed.
