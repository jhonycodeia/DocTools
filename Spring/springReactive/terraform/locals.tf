# Nombres y red compartidos para que EKS y Aurora usen las mismas dos zonas.
locals {
  nombre             = "spring-reactive-${var.entorno}"
  aplicacion         = "spring-reactive"
  namespace_metricas = "DocTools/SpringReactive/${var.entorno}/EKS"
  namespace_eks      = "spring-reactive"
  cuenta_servicio    = "spring-reactive"
  puerto             = 8080
  zonas = {
    a = data.aws_availability_zones.disponibles.names[0]
    b = data.aws_availability_zones.disponibles.names[1]
  }
  redes_publicas = { a = "10.42.0.0/24", b = "10.42.1.0/24" }
  redes_privadas = { a = "10.42.10.0/24", b = "10.42.11.0/24" }

  # La conexión usa el escritor de Aurora y verifica su certificado con la CA de la imagen.
  r2dbc_url = "r2dbc:postgresql://${aws_rds_cluster.postgresql.endpoint}:5432/${aws_rds_cluster.postgresql.database_name}?sslMode=verify-full&sslRootCert=/app/rds-global-bundle.pem"
  imagen    = "${aws_ecr_repository.aplicacion.repository_url}:${var.imagen_tag}"

  # El estado comparte parámetros operativos. El Secret de Kubernetes aporta las credenciales.
  entorno_aplicacion = {
    SPRING_PROFILES_ACTIVE   = "cloudwatch,sqs"
    SPRING_R2DBC_URL         = local.r2dbc_url
    AWS_REGION               = var.region
    LAB_CLOUDWATCH_NAMESPACE = local.namespace_metricas
    LAB_SQS_QUEUE_URL        = aws_sqs_queue.eventos.url
  }
}
