/*
resource "aws_s3_bucket" "proveedores" {
  count  = 5
  bucket = "provedores-${random_string.sufijo[count.index].id}-colombia"

  tags = {
    Owner       = "jhony"
    Name        = "My bucket"
    Environment = "Dev"
    Office      = "provedores"

  }
}

resource "random_string" "sufijo" {
  count   = 5
  length  = 8
  special = false
  upper   = false
  numeric = false
}
*/