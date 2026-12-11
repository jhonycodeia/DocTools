variable "virginia_cidr" {
  
}

/*
variable "access_key" {
  
}

variable "secret_key" {
  
}*/

variable "subnet" {
  description = "CIDR public subnet"
  type = list(string)
}

variable "tags"{
  description = "tags proyecto"
  type = map(string)
}

variable "sg_ingress_cidr" {
  description = "CIDR for ingress traffic"
  type = string
}

variable "ec2_specs" {
  description = "parametros instancia"
  type = map(string)
  
}

variable "ingress_port_list" {
  description = "lista port index"
  type = list(number)
}

/*

variable "ohio_cidr_env" {
}

variable "public_subnet" {
  description = "CIDR public subnet"
  type = string
}

variable "private_subnet" {
  description = "CIDR private subnet"
  type = string
}

variable "virginia_cidr" {
  default = "10.10.0.0/16"
  description = "cidr de virginia"
  type = string
  # string , number , bool y any
  sensitive = true
}

variable "ohio_cidr" {
  default = "10.20.0.0/16"
  description = "cidr de virginia"
  type = string
  # string , number , bool y any
  sensitive = true
}

variable "ohio_cidr_list" {
  # var.ohio_cidr_list[0]
  default = ["10.20.0.0/16","10.10.0.0/16"]
  description = "cidr de virginia"
  type = list(string)
  sensitive = true
}

variable "ohio_cidr_map" {
  # var.ohio_cidr_map["virginia"]
  default = {
    "virginia" = "10.20.0.0/16"
    "ohio" = "10.10.0.0/16"
  }
  description = "cidr de virginia"
  type = map(string)
  sensitive = true
}

variable "ohio_cidr_set" {
  # for_each = var.ohio_cidr_set
  # cidr_block = each.value
  default = ["10.20.0.0/16","10.10.0.0/16"]
  description = "cidr de virginia"
  type = set(string)
  sensitive = true
}

variable "ohio_cidr_object" {
  type = object({
    name = string
    cantidad = number
    cidrs = list(string)
    disponible = bool
    env = string
    owner = string
  })
  default = {
    name = "virginia"
    cantidad = 1
    cidrs = ["10.30.0.0/16"]
    disponible = true
    env = "dev"
    owner = "jhony"
  }
  description = "cidr de virginia"
   
    #var.ohio_cidr_object.cidrs[0]
    #var.ohio_cidr_object.env
    #var.ohio_cidr_object.owner
    
}

variable "ohio_cidr_tupla" {
  default = ["ohio","10.10.0.0/16",1,false,"dev"]
  description = "cidr de virginia"
  type = tuple([string,string,number,bool,string])
  #var.ohio_cidr_tupla[0]
}

#output

output "linux_public_ip" {
    value = aws_instance.linux.public_ip
    description = "ip publico de la instancia"  
}

*/