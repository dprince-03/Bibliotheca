# syntax=docker/dockerfile:1
FROM envoyproxy/envoy:distroless-v1.40.2
COPY envoy.yaml /etc/envoy/envoy.yaml
# The admin gateway runs from the same image with `-c /etc/envoy/admin.yaml`.
COPY admin.yaml /etc/envoy/admin.yaml
EXPOSE 8080
CMD ["-c", "/etc/envoy/envoy.yaml"]
