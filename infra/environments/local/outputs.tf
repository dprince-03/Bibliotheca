output "kubeconfig_context" {
  description = "kubectl context for the cluster."
  value       = "kind-${kind_cluster.bibliotheca.name}"
}
