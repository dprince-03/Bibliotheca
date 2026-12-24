# 0004. JavaScript, not TypeScript, in web clients

- Status: Accepted (owner's decision, 2026-12-11)
- Date: 2026-12-14

## Context

The marketing site, web app and staff admin use Next.js. The owner doesn't like TypeScript.

## Decision

No TypeScript files anywhere in the project. Web clients use JavaScript, with JSDoc comments to document shapes.

## Consequences

- Runtime performance is the same: TypeScript compiles to JavaScript, and Node.js can run TypeScript by stripping types, so speed was never a difference.
- Less type checking at API boundaries. Mitigations: API clients generated from OpenAPI specs, runtime validation of responses in development, contract tests, and JSDoc.
- Third-party libraries written in TypeScript can still be used.

## Alternatives considered

- TypeScript: stronger type checks as the codebase grows; rejected by the owner.
- JavaScript with editor type checking from JSDoc: available later without changing files.
