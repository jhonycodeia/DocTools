terraform {
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = ">=6.69.0,<= 6.71.0,!=6.70.0"
    }
    random = {
      source  = "hashicorp/random"
      version = "3.4.3"
    }
  }
  required_version = "~>1.17.3"
}

provider "aws" {
  region = "us-east-1"
  default_tags {
    tags = var.tags
  }
}

provider "aws" {
  region = "us-east-2"
  alias = "ohio"
}