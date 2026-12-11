resource "aws_instance" "public_instance" {
    ami = var.ec2_specs.ami
    instance_type = var.ec2_specs.instance_type
    subnet_id = aws_subnet.public_subnet.id
    key_name = data.aws_key_pair.key.key_name
    vpc_security_group_ids = [aws_security_group.sg_public_instance.id]
    user_data = file("scripts/userdata.sh")

    provisioner "local-exec" {
      command = "echo instancia creada con ip ${aws_instance.public_instance.public_ip} >> datos_instancia.txt"
    }

    provisioner "local-exec" {
      when = destroy
      command = "echo instancia creada con ip ${self.public_ip} destruida >> datos_instancia.txt"
    }

    /*provisioner "remote-exec" {
      inline = [ 
        "echo 'hola mundo' > ~/saludo.txt"
       ]

       connection {
         type = "ssh"
         host = self.public_ip
         user = "ec2-user"
         private_key = file("mykey.pem")
       }
      
    }
    */
    /*
    lifecycle {
      create_before_destroy = true
      prevent_destroy = true
      ignore_changes = [instance_type,ami]
      replace_triggered_by = [ aws_subnet.private_subnet.id ]
    }
    */
}

/*
#importa recursos
resource "aws_instance" "mywebserver" {
  #crear recurso vacio y ejecutar terraform import aws_instance.mywebserver $id
  #solo carga recurso en los state no modifica codigo
}
*/

variable "instancias" {
  description = "nombre de las instancias"
  type = list(string)
  default = [ "apache","mysql","jumpserver" ]
  
}

variable "instancias_for" {
  description = "nombre de las instancias"
  type = set(string)
  default = [ "mysql","jumpserver" ]
  
}

resource "aws_instance" "public_instance_count" {
  count = length(var.instancias)
  ami = var.ec2_specs.ami
  instance_type = var.ec2_specs.instance_type
  subnet_id = aws_subnet.public_subnet.id
  key_name = data.aws_key_pair.key.key_name
  vpc_security_group_ids = [aws_security_group.sg_public_instance.id]
  user_data = file("scripts/userdata.sh")

  tags = {
    "Name" = var.instancias[count.index]
  }
}

resource "aws_instance" "public_instance_for" {
  for_each = toset(var.instancias)
  #for_each = var.instancias_for
  ami = var.ec2_specs.ami
  instance_type = var.ec2_specs.instance_type
  subnet_id = aws_subnet.public_subnet.id
  key_name = data.aws_key_pair.key.key_name
  vpc_security_group_ids = [aws_security_group.sg_public_instance.id]
  user_data = file("scripts/userdata.sh")

  tags = {
    "Name" = each.value
  }
}

variable "enable_monitoring" {
  description = "define si se quiere monitor"
  type = bool
  default = false
}

resource "aws_instance" "public_instance_if" {
  #count = var.enable_monitoring == 1 ? 1 : 0
  count = var.enable_monitoring ? 1 : 0
  ami = var.ec2_specs.ami
  instance_type = var.ec2_specs.instance_type
  subnet_id = aws_subnet.public_subnet.id
  key_name = data.aws_key_pair.key.key_name
  vpc_security_group_ids = [aws_security_group.sg_public_instance.id]
  user_data = file("scripts/userdata.sh")

  tags = {
    "Name" = "Monitor"
  }
}