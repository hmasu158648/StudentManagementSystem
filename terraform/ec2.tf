locals {
  test_resources = "${path.module}/../src/test/resources"

  # テスト用のSQLを、RDSの初期データとしても使う
  # Windowsの改行（CRLF）はLinuxで問題になるため、LFにそろえる
  schema_sql = replace(file("${local.test_resources}/schema.sql"), "\r\n", "\n")

  # ALTER TABLE の行はH2専用で、MySQLではエラーになるため除く
  # （MySQLは、次のIDを最大のID+1に自動で合わせる）
  data_sql = replace(
    replace(file("${local.test_resources}/data.sql"), "\r\n", "\n"),
    "/(?m)^ALTER TABLE .*$/", ""
  )

  user_data = replace(
    templatefile("${path.module}/user_data.sh.tftpl", {
      db_host            = aws_db_instance.main.address
      db_name            = aws_db_instance.main.db_name
      db_username        = aws_db_instance.main.username
      password_parameter = aws_ssm_parameter.db_password.name
      schema_sql         = local.schema_sql
      data_sql           = local.data_sql
    }),
    "\r\n", "\n"
  )
}

# Amazon Linux 2023の最新のAMI
data "aws_ssm_parameter" "al2023_ami" {
  name = "/aws/service/ami-amazon-linux-latest/al2023-ami-kernel-6.18-x86_64"
}

# キーペアは管理対象にせず、既存のものを参照する（destroyしても残る）
data "aws_key_pair" "main" {
  key_name = "java-course-key"
}

resource "aws_instance" "main" {
  ami           = data.aws_ssm_parameter.al2023_ami.insecure_value
  instance_type = "t3.micro"
  key_name      = data.aws_key_pair.main.key_name
  ebs_optimized = true

  subnet_id                   = aws_subnet.main["public1"].id
  associate_public_ip_address = true
  vpc_security_group_ids      = [aws_security_group.ec2.id, aws_security_group.ec2_rds.id]
  iam_instance_profile        = aws_iam_instance_profile.ec2.name

  # user_dataの上限（16KB）に収めるため、gzipで圧縮する
  user_data_base64 = base64gzip(local.user_data)

  root_block_device {
    volume_type           = "gp3"
    volume_size           = 8
    delete_on_termination = true
  }

  credit_specification {
    cpu_credits = "unlimited"
  }

  metadata_options {
    http_endpoint               = "enabled"
    http_tokens                 = "required"
    http_put_response_hop_limit = 2
  }

  tags = { Name = "StudentManagement" }

  lifecycle {
    # 次の変化では、EC2を作り直さない
    # ・新しいAMIの公開  ・テスト用SQLや初期設定の変更  ・停止中にパブリックIPがなくなること
    # 作り直したいときは terraform apply -replace="aws_instance.main" を使う
    ignore_changes = [ami, user_data_base64, associate_public_ip_address]
  }

  # 初期設定でパスワードの読み取りとインターネット接続を使うため、先に作っておく
  depends_on = [
    aws_iam_role_policy.read_db_password,
    aws_route_table_association.main,
    aws_vpc_security_group_egress_rule.ec2_all,
    aws_vpc_security_group_egress_rule.ec2_to_rds,
    aws_vpc_security_group_ingress_rule.rds_from_ec2,
  ]
}

# ===== EC2がDBパスワードを読み取るための権限 =====
resource "aws_iam_role" "ec2" {
  name = "student-management-ec2-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Action    = "sts:AssumeRole"
      Principal = { Service = "ec2.amazonaws.com" }
    }]
  })
}

resource "aws_iam_role_policy" "read_db_password" {
  name = "read-db-password"
  role = aws_iam_role.ec2.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect   = "Allow"
      Action   = "ssm:GetParameter"
      Resource = aws_ssm_parameter.db_password.arn
    }]
  })
}

resource "aws_iam_instance_profile" "ec2" {
  name = "student-management-ec2-profile"
  role = aws_iam_role.ec2.name
}
