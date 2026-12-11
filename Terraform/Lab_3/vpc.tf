resource "aws_vpc" "vpc_virginia" {
  cidr_block = var.virginia_cidr
  #cidr_block = lookup(var.virginia_cidr,terraform.workspace)

  tags = {
    Name = "vpc-virginia-${local.sufix}"
  }
}

resource "aws_subnet" "public_subnet" {
  vpc_id = aws_vpc.vpc_virginia.id
  cidr_block = var.subnet[0]
  map_public_ip_on_launch = true
  tags = {
    Name = "public subnet"
  }
}

resource "aws_subnet" "private_subnet" {
  vpc_id = aws_vpc.vpc_virginia.id
  cidr_block = var.subnet[1]
  tags = {
    Name = "private subnet"
  }
  depends_on = [ aws_subnet.public_subnet ]
}

resource "aws_internet_gateway" "igw" {
  vpc_id = aws_vpc.vpc_virginia.id

  tags = {
    "Name" = "igw vpc virgina"
  }
}

resource "aws_route_table" "public_crt" {
  vpc_id = aws_vpc.vpc_virginia.id
  route {
    cidr_block = "0.0.0.0/0"
    gateway_id = aws_internet_gateway.igw.id
  }
  tags = {
    "Name" = "public crt"
  }
}

resource "aws_route_table_association" "crta_public_subnet" {
  subnet_id = aws_subnet.public_subnet.id
  route_table_id = aws_route_table.public_crt.id
}

resource "aws_security_group" "sg_public_instance" {
  name = "public instace SG"
  description = "Allow SSH inbound traffic and ALL egress traffic"
  vpc_id = aws_vpc.vpc_virginia.id
  
  dynamic "ingress" {
    for_each = var.ingress_port_list
    content {
      from_port = ingress.value
      to_port = ingress.value
      protocol = "tcp"
      cidr_blocks = [var.sg_ingress_cidr]
    }
  }
  /*
  ingress {
    description = "SSH over Internet"
    from_port = 22
    to_port = 22
    protocol = "tcp"
    cidr_blocks = [var.sg_ingress_cidr]
  }
  */

  


  egress {
    from_port = 0
    to_port = 0
    protocol = "-1"
    cidr_blocks = ["0.0.0.0/0"]
    ipv6_cidr_blocks = ["::/0"]
  }

  tags = {
    "Name" = "allow_tls"
  }
  
}

/*
resource "aws_vpc" "vpc_ohio" {
  cidr_block = var.ohio_cidr_env
  tags = {
    Name = "vpc-ohio"
    env = "dev"
  }
  provider = aws.ohio
}
*/

module "mybucket" {
  source = "./modulos/s3"
  bucket_name = "nombreunio22424242"
}

output "s3_arn" {
  value = module.mybucket.s3_bucket_arn
}