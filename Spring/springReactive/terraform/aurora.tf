# Selecciona las subredes privadas en las que RDS puede ubicar instancias Aurora.
resource "aws_db_subnet_group" "base" {
  name       = local.nombre
  subnet_ids = [for subnet in aws_subnet.base : subnet.id]
}

# Define almacenamiento cifrado, copias y credenciales administradas por Secrets Manager.
resource "aws_rds_cluster" "postgresql" {
  cluster_identifier          = local.nombre
  engine                      = "aurora-postgresql"
  engine_mode                 = "provisioned"
  engine_version              = var.aurora_version
  database_name               = "spring_reactive"
  master_username             = "springlabadmin"
  manage_master_user_password = true
  db_subnet_group_name        = aws_db_subnet_group.base.name
  vpc_security_group_ids      = [aws_security_group.base.id]
  storage_encrypted           = true
  backup_retention_period     = 7
  deletion_protection         = var.proteger_base
  skip_final_snapshot         = false
  final_snapshot_identifier   = "${local.nombre}-final"
  copy_tags_to_snapshot       = true

  # Aurora ajusta la capacidad del motor entre estos límites de ACU.
  serverlessv2_scaling_configuration {
    min_capacity = 0.5
    max_capacity = 2
  }
}

# Instancia escritora que atiende las operaciones R2DBC del microservicio.
resource "aws_rds_cluster_instance" "escritor" {
  identifier           = "${local.nombre}-escritor"
  cluster_identifier   = aws_rds_cluster.postgresql.id
  instance_class       = "db.serverless"
  engine               = aws_rds_cluster.postgresql.engine
  engine_version       = aws_rds_cluster.postgresql.engine_version
  db_subnet_group_name = aws_db_subnet_group.base.name
  publicly_accessible  = false
}
