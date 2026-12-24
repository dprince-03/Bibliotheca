# A local Kubernetes cluster in Docker, for trying the Helm charts in deploy/.
# State stays on your machine (terraform.tfstate is ignored by Git).

provider "kind" {}

resource "kind_cluster" "bibliotheca" {
  name           = var.cluster_name
  wait_for_ready = true

  kind_config {
    kind        = "Cluster"
    api_version = "kind.x-k8s.io/v1alpha4"

    node {
      role = "control-plane"

      # The gateway, reachable on the host at http://localhost:8080.
      extra_port_mappings {
        container_port = 30080
        host_port      = 8080
        listen_address = "127.0.0.1"
      }
    }

    node {
      role = "worker"
    }
  }
}
