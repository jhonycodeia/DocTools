# Ruta y alias usados por kubectl y Terraform para conectarse al clúster.
variable "kubeconfig" {
  description = "Ruta al archivo kubeconfig que escribió AWS CLI."
  type        = string
  default     = "~/.kube/config"
}

variable "contexto" {
  description = "Alias generado por aws eks update-kubeconfig para este laboratorio."
  type        = string
  default     = "spring-reactive-lab"
}

# Configuración compartida por la raíz AWS y cantidad de pods de la aplicación.
variable "estado_aws" {
  description = "Ruta al estado local del proyecto Terraform que creó EKS."
  type        = string
  default     = "../terraform.tfstate"
}

variable "replicas" {
  description = "Número de pods solicitados al Deployment del microservicio."
  type        = number
  default     = 3

  validation {
    condition     = var.replicas >= 0 && floor(var.replicas) == var.replicas
    error_message = "Indica un número entero mayor o igual a cero."
  }
}
