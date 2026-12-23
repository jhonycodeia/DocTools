# Identificadores operativos usados en el manual y el script de Kubernetes.
output "region" {
  description = "Región para ejecutar los comandos de AWS CLI."
  value       = var.region
}

output "ecr_url" {
  description = "URL de ECR donde se publica la imagen del microservicio."
  value       = aws_ecr_repository.aplicacion.repository_url
}

output "imagen" {
  description = "Referencia completa que usa el Deployment."
  value       = local.imagen
}

output "eks_cluster" {
  description = "Nombre del clúster para preparar kubeconfig."
  value       = aws_eks_cluster.laboratorio.name
}

output "eks_endpoint" {
  description = "Endpoint que el script usa para verificar el contexto local de Kubernetes."
  value       = aws_eks_cluster.laboratorio.endpoint
}

output "eks_grupo_nodos" {
  description = "Grupo administrado de nodos EC2 para el clúster."
  value       = aws_eks_node_group.laboratorio.node_group_name
}

output "eks_logs" {
  description = "Grupo CloudWatch de registros del plano de control de EKS."
  value       = aws_cloudwatch_log_group.eks.name
}

# Identificadores de Aurora y mensajería para verificar las dependencias por CLI.
output "aurora_cluster" {
  description = "Identificador del clúster Aurora PostgreSQL."
  value       = aws_rds_cluster.postgresql.id
}

output "aurora_secret_arn" {
  description = "ARN del secreto administrador. Expone el identificador del secreto."
  value       = aws_rds_cluster.postgresql.master_user_secret[0].secret_arn
}

output "cloudwatch_namespace" {
  description = "Espacio de nombres de métricas publicadas por la aplicación."
  value       = local.namespace_metricas
}

output "sqs_url" {
  description = "URL de la cola de eventos que recibe los mensajes del microservicio."
  value       = aws_sqs_queue.eventos.url
}

output "dlq_url" {
  description = "URL de la cola de mensajes que agotaron sus reintentos."
  value       = aws_sqs_queue.eventos_fallidos.url
}

output "lambda_logs" {
  description = "Grupo CloudWatch donde Lambda registra el procesamiento de mensajes."
  value       = aws_cloudwatch_log_group.lambda.name
}

output "lambda_nombre" {
  description = "Nombre de la función consumidora de SQS."
  value       = aws_lambda_function.eventos.function_name
}

# Contrato con la raíz Terraform kubernetes/. Los valores son configuración del despliegue.
output "kubernetes" {
  description = "Parámetros de infraestructura consumidos por el Deployment."
  value = {
    cluster         = aws_eks_cluster.laboratorio.name
    region          = var.region
    namespace       = local.namespace_eks
    cuenta_servicio = local.cuenta_servicio
    aplicacion      = local.aplicacion
    imagen          = local.imagen
    puerto          = local.puerto
    entorno         = local.entorno_aplicacion
  }
}
