# Identidad, región y valores que distinguen este laboratorio en la cuenta AWS.
variable "region" {
  description = "Región de todos los recursos del laboratorio."
  type        = string
  default     = "us-east-1"
}

variable "aws_profile" {
  description = "Perfil local de AWS CLI. Null usa la cadena de credenciales de AWS."
  type        = string
  default     = null
}

variable "entorno" {
  description = "Sufijo que identifica y etiqueta los recursos del entorno."
  type        = string
  default     = "lab"

  validation {
    condition     = can(regex("^[a-z][a-z0-9-]{0,12}$", var.entorno)) && !endswith(var.entorno, "-")
    error_message = "Usa hasta 13 caracteres alfanuméricos en minúscula o guiones. Comienza con una letra."
  }
}

# Autoriza redes de operadores para el endpoint público de la API de Kubernetes.
variable "cidrs_acceso" {
  description = "CIDR IPv4 que pueden usar el endpoint público de EKS."
  type        = set(string)

  validation {
    condition     = length(var.cidrs_acceso) > 0 && alltrue([for cidr in var.cidrs_acceso : try(cidrnetmask(cidr) != "0.0.0.0", false)])
    error_message = "Indica al menos un CIDR IPv4 acotado, por ejemplo la IP del operador con máscara /32."
  }
}

# La etiqueta es compartida por la publicación en ECR y el Deployment de Kubernetes.
variable "imagen_tag" {
  description = "Etiqueta inmutable de la imagen Docker que se sube a ECR."
  type        = string
  default     = "0.1.0"

  validation {
    condition     = can(regex("^[A-Za-z0-9_][A-Za-z0-9_.-]{0,127}$", var.imagen_tag))
    error_message = "Indica una etiqueta válida de imagen Docker."
  }
}

# Configuración del motor y protección del almacenamiento relacional.
variable "aurora_version" {
  description = "Versión exacta de Aurora PostgreSQL admitida por db.serverless. Null usa la versión predeterminada de AWS."
  type        = string
  default     = null
}

variable "proteger_base" {
  description = "Activa la protección contra eliminación del clúster Aurora."
  type        = bool
  default     = true
}

# Capacidad EC2 para EKS. Las réplicas de la aplicación se configuran en kubernetes/.
variable "eks_version" {
  description = "Versión de Kubernetes. Null usa la versión predeterminada de EKS."
  type        = string
  default     = null
}

variable "eks_tipo_instancia" {
  description = "Tipo de instancia EC2 x86-64 para el grupo de nodos administrado."
  type        = string
  default     = "t3.medium"
}

variable "eks_nodos_minimos" {
  description = "Capacidad mínima del grupo de nodos EC2."
  type        = number
  default     = 2

  validation {
    condition     = var.eks_nodos_minimos >= 0 && floor(var.eks_nodos_minimos) == var.eks_nodos_minimos
    error_message = "El mínimo debe ser un número entero mayor o igual a cero."
  }
}

variable "eks_nodos_maximos" {
  description = "Capacidad máxima del grupo de nodos EC2."
  type        = number
  default     = 3

  validation {
    condition     = var.eks_nodos_maximos >= 1 && floor(var.eks_nodos_maximos) == var.eks_nodos_maximos
    error_message = "El máximo debe ser un número entero mayor o igual a uno."
  }
}

variable "eks_nodos_deseados" {
  description = "Número de nodos EC2 solicitados al aplicar Terraform."
  type        = number
  default     = 2

  validation {
    condition = (
      floor(var.eks_nodos_deseados) == var.eks_nodos_deseados &&
      var.eks_nodos_minimos <= var.eks_nodos_deseados &&
      var.eks_nodos_deseados <= var.eks_nodos_maximos
    )
    error_message = "Usa valores enteros con mínimo <= deseado <= máximo."
  }
}
