# Retiene eventos que agotaron sus reintentos para poder diagnosticar sus fallos.
resource "aws_sqs_queue" "eventos_fallidos" {
  name                      = "${local.nombre}-eventos-dlq"
  sqs_managed_sse_enabled   = true
  message_retention_seconds = 1209600
}

# Cola Standard que recibe los mensajes publicados por el microservicio.
resource "aws_sqs_queue" "eventos" {
  name                       = "${local.nombre}-eventos"
  receive_wait_time_seconds  = 20
  visibility_timeout_seconds = 65
  sqs_managed_sse_enabled    = true
  redrive_policy = jsonencode({
    deadLetterTargetArn = aws_sqs_queue.eventos_fallidos.arn
    maxReceiveCount     = 5
  })
}

# Limita el envío de mensajes fallidos a la cola principal de este laboratorio.
resource "aws_sqs_queue_redrive_allow_policy" "eventos_fallidos" {
  queue_url = aws_sqs_queue.eventos_fallidos.url
  redrive_allow_policy = jsonencode({
    redrivePermission = "byQueue"
    sourceQueueArns   = [aws_sqs_queue.eventos.arn]
  })
}

# Empaqueta únicamente el código que necesita el runtime de Lambda.
data "archive_file" "lambda_eventos" {
  type        = "zip"
  source_file = "${path.module}/lambda/procesar_eventos.py"
  output_path = "${path.module}/lambda/lambda_eventos.zip"
}

# Conserva los registros donde se puede correlacionar el identificador de cada evento.
resource "aws_cloudwatch_log_group" "lambda" {
  name              = "/aws/lambda/${local.nombre}-eventos"
  retention_in_days = 14
}

# Permite que Lambda asuma su rol de ejecución.
resource "aws_iam_role" "lambda" {
  name = "${local.nombre}-lambda"
  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Action    = "sts:AssumeRole"
      Principal = { Service = "lambda.amazonaws.com" }
    }]
  })
}

# Da acceso a la cola de origen y al grupo de logs de la función.
resource "aws_iam_role_policy" "lambda" {
  name = "consumir-eventos-y-registrar-logs"
  role = aws_iam_role.lambda.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect   = "Allow"
        Action   = ["sqs:ReceiveMessage", "sqs:DeleteMessage", "sqs:GetQueueAttributes"]
        Resource = aws_sqs_queue.eventos.arn
      },
      {
        Effect   = "Allow"
        Action   = ["logs:CreateLogStream", "logs:PutLogEvents"]
        Resource = "${aws_cloudwatch_log_group.lambda.arn}:*"
      }
    ]
  })
}

# Ejecuta el código Python que valida y registra cada evento.
resource "aws_lambda_function" "eventos" {
  function_name    = "${local.nombre}-eventos"
  role             = aws_iam_role.lambda.arn
  filename         = data.archive_file.lambda_eventos.output_path
  source_code_hash = data.archive_file.lambda_eventos.output_base64sha256
  runtime          = "python3.13"
  handler          = "procesar_eventos.handler"
  timeout          = 10
  memory_size      = 128

  depends_on = [aws_iam_role_policy.lambda]
}

# Entrega lotes desde SQS y reintenta los registros marcados como fallidos.
resource "aws_lambda_event_source_mapping" "eventos" {
  event_source_arn        = aws_sqs_queue.eventos.arn
  function_name           = aws_lambda_function.eventos.arn
  batch_size              = 10
  function_response_types = ["ReportBatchItemFailures"]

  scaling_config {
    maximum_concurrency = 2
  }
}

# Avisa cuando hay al menos un mensaje visible en la cola de fallidos.
resource "aws_cloudwatch_metric_alarm" "dlq" {
  alarm_name          = "${local.nombre}-mensajes-dlq"
  namespace           = "AWS/SQS"
  metric_name         = "ApproximateNumberOfMessagesVisible"
  statistic           = "Maximum"
  period              = 60
  evaluation_periods  = 1
  threshold           = 1
  comparison_operator = "GreaterThanOrEqualToThreshold"
  treat_missing_data  = "notBreaching"
  dimensions          = { QueueName = aws_sqs_queue.eventos_fallidos.name }
}
