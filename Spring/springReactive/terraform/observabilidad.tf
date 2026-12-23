# Conserva durante dos semanas los registros del plano de control de Kubernetes.
resource "aws_cloudwatch_log_group" "eks" {
  name              = "/aws/eks/${local.nombre}/cluster"
  retention_in_days = 14
}

# Detecta tres recuperaciones o más del microservicio en un minuto.
resource "aws_cloudwatch_metric_alarm" "eks_fallback" {
  alarm_name          = "${local.nombre}-eks-fallback"
  namespace           = local.namespace_metricas
  metric_name         = "lab.operacion.resultados.count"
  statistic           = "Sum"
  period              = 60
  evaluation_periods  = 1
  threshold           = 3
  comparison_operator = "GreaterThanOrEqualToThreshold"
  treat_missing_data  = "notBreaching"
  dimensions          = { resultado = "fallback" }
}

# Reúne el tráfico de EKS y los mensajes visibles de SQS y de la cola de fallidos.
resource "aws_cloudwatch_dashboard" "laboratorio" {
  dashboard_name = local.nombre
  dashboard_body = jsonencode({
    widgets = [
      {
        type  = "metric"
        width = 12
        properties = {
          region = var.region
          title  = "Operaciones y recuperaciones"
          period = 60
          metrics = [
            [local.namespace_metricas, "lab.operacion.resultados.count", "resultado", "ok", { label = "EKS ok" }],
            [local.namespace_metricas, "lab.operacion.resultados.count", "resultado", "fallback", { label = "EKS fallback" }]
          ]
          stat = "Sum"
        }
      },
      {
        type  = "metric"
        width = 12
        properties = {
          region = var.region
          title  = "Mensajes visibles"
          period = 60
          metrics = [
            ["AWS/SQS", "ApproximateNumberOfMessagesVisible", "QueueName", aws_sqs_queue.eventos.name],
            ["AWS/SQS", "ApproximateNumberOfMessagesVisible", "QueueName", aws_sqs_queue.eventos_fallidos.name]
          ]
          stat = "Maximum"
        }
      }
    ]
  })
}
