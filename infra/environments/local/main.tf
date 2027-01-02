# A local Kubernetes cluster in Docker, for trying the Helm charts in deploy/.
# State stays on your machine (terraform.tfstate is ignored by Git).

provider "kind" {}

resource "kind_cluster" "bibliotheca" {
  name           = var.cluster_name
  node_image     = var.node_image
  wait_for_ready = true

  kind_config {
    kind        = "Cluster"
    api_version = "kind.x-k8s.io/v1alpha4"

    node {
      role = "control-plane"

      # Reachable from this machine only (127.0.0.1). The node ports are set in deploy/.
      # The gateway: http://localhost:8080.
      extra_port_mappings {
        container_port = 30080
        host_port      = 8080
        listen_address = "127.0.0.1"
      }

      # The admin gateway, for platform staff: http://localhost:8081.
      extra_port_mappings {
        container_port = 30081
        host_port      = 8081
        listen_address = "127.0.0.1"
      }

      # Grafana, for traces: http://localhost:3300 (3000 and up are left to the web clients).
      extra_port_mappings {
        container_port = 30300
        host_port      = 3300
        listen_address = "127.0.0.1"
      }

      # Kafka's host listener, for local tools such as scripts/cmd/smoke.
      extra_port_mappings {
        container_port = 30094
        host_port      = 9094
        listen_address = "127.0.0.1"
      }
    }

    node {
      role = "worker"
    }
  }
}
