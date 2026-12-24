# syntax=docker/dockerfile:1
FROM envoyproxy/envoy:distroless-v1.40.2
COPY envoy.yaml /etc/envoy/envoy.yaml
EXPOSE 8080
CMD ["-c", "/etc/envoy/envoy.yaml"]
