# syntax=docker/dockerfile:1
# Pin the image tags (and digests in CI) you test with.
FROM rust:1-bookworm AS build
WORKDIR /src
COPY Cargo.toml Cargo.lock ./
COPY src ./src
RUN cargo build --release --locked

FROM gcr.io/distroless/cc-debian12:nonroot AS runtime
COPY --from=build /src/target/release/books-import-worker /usr/local/bin/app
USER nonroot
EXPOSE 8080
ENTRYPOINT ["/usr/local/bin/app"]
