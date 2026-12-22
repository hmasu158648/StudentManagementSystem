# RDSを置くサブネットのまとまり（2つ以上のアベイラビリティゾーンが必要）
resource "aws_db_subnet_group" "main" {
  name        = "rds-ec2-db-subnet-group-1"
  description = "Created from the RDS Management Console"
  subnet_ids  = [for key in ["rds1", "rds2", "rds3"] : aws_subnet.main[key].id]
}

resource "aws_db_instance" "main" {
  identifier     = "student-management-db"
  engine         = "mysql"
  engine_version = "8.4"
  instance_class = "db.t3.micro"

  db_name             = "student_management"
  username            = "root"
  password_wo         = var.db_password
  password_wo_version = var.db_password_version

  storage_type          = "gp2"
  allocated_storage     = 20
  max_allocated_storage = 1000
  storage_encrypted     = true

  # インターネットには公開せず、EC2からだけ接続できるようにする
  publicly_accessible    = false
  multi_az               = false
  availability_zone      = local.main_az
  db_subnet_group_name   = aws_db_subnet_group.main.name
  vpc_security_group_ids = [aws_security_group.rds.id, aws_security_group.rds_ec2.id]

  copy_tags_to_snapshot    = true
  engine_lifecycle_support = "open-source-rds-extended-support-disabled"

  # 学習用のため、バックアップも削除時のスナップショットも残さない
  # データは、EC2の初期設定でテスト用のSQLから作り直す
  backup_retention_period = 0
  skip_final_snapshot     = true
  deletion_protection     = false
}

# DBパスワードの保管場所。EC2は初期設定のときに、ここから読み取る
resource "aws_ssm_parameter" "db_password" {
  name             = "/student-management/db-password"
  description      = "RDS master password for StudentManagement"
  type             = "SecureString"
  value_wo         = var.db_password
  value_wo_version = var.db_password_version
}
