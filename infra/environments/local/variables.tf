variable "cluster_name" {
  description = "Name of the local kind cluster."
  type        = string
  default     = "bibliotheca"
}

variable "node_image" {
  description = "kind node image: the Kubernetes version of the local cluster."
  type        = string
  default     = "kindest/node:v1.34.0"
}
