terraform {
  # 書き込み専用の引数（password_wo など）を使うため、1.11以上が必要
  required_version = ">= 1.11"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.75"
    }
  }
}

provider "aws" {
  region = "ap-northeast-1"
}
