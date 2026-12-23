# Guarda una imagen por etiqueta inmutable para que cada despliegue sea reproducible.
resource "aws_ecr_repository" "aplicacion" {
  name                 = local.nombre
  image_tag_mutability = "IMMUTABLE"

  image_scanning_configuration {
    scan_on_push = true
  }
}
