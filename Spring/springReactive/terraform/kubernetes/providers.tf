# El proveedor de Kubernetes se ejecuta después de aprovisionar EKS.
terraform {
  required_version = "~> 1.17.3"

  required_providers {
    kubernetes = {
      source  = "hashicorp/kubernetes"
      version = "~> 2.36"
    }
  }
}

# Selecciona el contexto específico del laboratorio dentro del kubeconfig local.
provider "kubernetes" {
  config_path    = pathexpand(var.kubeconfig)
  config_context = var.contexto
}

# Lee las salidas de la infraestructura para obtener los parámetros del microservicio.
data "terraform_remote_state" "infraestructura" {
  backend = "local"
  config  = { path = abspath(var.estado_aws) }
}

# Comparte las etiquetas y activa las sondas de salud usadas en el Deployment.
locals {
  config    = data.terraform_remote_state.infraestructura.outputs.kubernetes
  etiquetas = { app = local.config.aplicacion }
  entorno = merge(local.config.entorno, {
    AWS_EC2_METADATA_DISABLED                 = "true"
    MANAGEMENT_ENDPOINT_HEALTH_PROBES_ENABLED = "true"
  })
}
