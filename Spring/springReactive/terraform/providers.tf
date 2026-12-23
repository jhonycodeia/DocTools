# Fija versiones compatibles con los laboratorios de Terraform del repositorio.
terraform {
  required_version = "~> 1.17.3"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.71.0"
    }
    archive = {
      source  = "hashicorp/archive"
      version = "~> 2.7"
    }
  }
}

# Usa el perfil configurado en AWS CLI o la cadena habitual de credenciales del proveedor.
provider "aws" {
  region  = var.region
  profile = var.aws_profile
  default_tags {
    tags = {
      Project     = "springReactive"
      Environment = var.entorno
      ManagedBy   = "Terraform"
    }
  }
}

# Conserva la partición de la cuenta al construir ARN de políticas administradas.
data "aws_partition" "actual" {}
