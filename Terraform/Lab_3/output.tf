output "ec2_public_ip" {
  description = "ip public instancia"
  value = aws_instance.public_instance.public_ip
}