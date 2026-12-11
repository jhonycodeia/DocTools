resource "aws_s3_bucket" "cerberus_buscker" {
  bucket = local.s3-sufix
}