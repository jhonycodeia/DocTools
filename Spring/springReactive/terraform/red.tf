# Consulta las zonas normales disponibles en la región del proveedor.
data "aws_availability_zones" "disponibles" {
  state = "available"
  filter {
    name   = "zone-type"
    values = ["availability-zone"]
  }
}

# La VPC resuelve el endpoint privado de Kubernetes y el nombre del escritor Aurora.
resource "aws_vpc" "laboratorio" {
  cidr_block           = "10.42.0.0/16"
  enable_dns_support   = true
  enable_dns_hostnames = true
  tags                 = { Name = local.nombre }
}

# Da salida a Internet a los nodos para descargar imágenes y acceder a las API de AWS.
resource "aws_internet_gateway" "laboratorio" {
  vpc_id = aws_vpc.laboratorio.id
  tags   = { Name = local.nombre }
}

# Una subred de cómputo por zona para repartir los nodos administrados.
resource "aws_subnet" "publica" {
  for_each                = local.redes_publicas
  vpc_id                  = aws_vpc.laboratorio.id
  cidr_block              = each.value
  availability_zone       = local.zonas[each.key]
  map_public_ip_on_launch = true
  tags                    = { Name = "${local.nombre}-publica-${each.key}" }
}

# Aurora usa dos subredes separadas de las de cómputo.
resource "aws_subnet" "base" {
  for_each          = local.redes_privadas
  vpc_id            = aws_vpc.laboratorio.id
  cidr_block        = each.value
  availability_zone = local.zonas[each.key]
  tags              = { Name = "${local.nombre}-base-${each.key}" }
}

# Asocia las subredes de cómputo a la salida por la puerta de enlace.
resource "aws_route_table" "publica" {
  vpc_id = aws_vpc.laboratorio.id
  route {
    cidr_block = "0.0.0.0/0"
    gateway_id = aws_internet_gateway.laboratorio.id
  }
}

resource "aws_route_table_association" "publica" {
  for_each       = aws_subnet.publica
  subnet_id      = each.value.id
  route_table_id = aws_route_table.publica.id
}

# Las subredes privadas conservan únicamente la ruta local de la VPC.
resource "aws_route_table" "base" {
  vpc_id = aws_vpc.laboratorio.id
  tags   = { Name = "${local.nombre}-base" }
}

resource "aws_route_table_association" "base" {
  for_each       = aws_subnet.base
  subnet_id      = each.value.id
  route_table_id = aws_route_table.base.id
}

# El grupo del clúster está asociado a los nodos EC2 y puede llegar a PostgreSQL.
resource "aws_security_group" "base" {
  name   = "${local.nombre}-base"
  vpc_id = aws_vpc.laboratorio.id
}

resource "aws_vpc_security_group_ingress_rule" "base_eks" {
  security_group_id            = aws_security_group.base.id
  referenced_security_group_id = aws_eks_cluster.laboratorio.vpc_config[0].cluster_security_group_id
  ip_protocol                  = "tcp"
  from_port                    = 5432
  to_port                      = 5432
}
