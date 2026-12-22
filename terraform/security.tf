# ===== EC2への外部からのアクセス =====
resource "aws_security_group" "ec2" {
  name        = "Student-Management-Security-Group"
  description = "Student-Management-Security-Group"
  vpc_id      = aws_vpc.main.id
}

# HTTP、HTTPS、アプリ（8080番）は、どこからでも接続できる
resource "aws_vpc_security_group_ingress_rule" "ec2_web" {
  for_each = toset(["80", "443", "8080"])

  security_group_id = aws_security_group.ec2.id
  ip_protocol       = "tcp"
  from_port         = tonumber(each.value)
  to_port           = tonumber(each.value)
  cidr_ipv4         = "0.0.0.0/0"
}

# SSHは、自分のIPからだけ接続できる
resource "aws_vpc_security_group_ingress_rule" "ec2_ssh" {
  security_group_id = aws_security_group.ec2.id
  ip_protocol       = "tcp"
  from_port         = 22
  to_port           = 22
  cidr_ipv4         = var.my_ip_cidr
}

# GitHub Actionsでデプロイする間だけ、SSHをすべてのIPに開ける
resource "aws_vpc_security_group_ingress_rule" "ec2_ssh_anywhere" {
  count = var.allow_ssh_from_anywhere ? 1 : 0

  security_group_id = aws_security_group.ec2.id
  ip_protocol       = "tcp"
  from_port         = 22
  to_port           = 22
  cidr_ipv4         = "0.0.0.0/0"
}

resource "aws_vpc_security_group_egress_rule" "ec2_all" {
  security_group_id = aws_security_group.ec2.id
  ip_protocol       = "-1"
  cidr_ipv4         = "0.0.0.0/0"
}

# ===== EC2とRDSの間の接続 =====
# 2つのグループが互いを参照するため、ルールはグループと分けて定義する

# EC2側: RDSへの接続を許可する
resource "aws_security_group" "ec2_rds" {
  name        = "ec2-rds-1"
  description = "Security group attached to instances to securely connect to Student-Management-DB. Modification could lead to connection loss."
  vpc_id      = aws_vpc.main.id
}

resource "aws_vpc_security_group_egress_rule" "ec2_to_rds" {
  security_group_id            = aws_security_group.ec2_rds.id
  description                  = "Rule to allow connections to Student-Management-DB from any instances this security group is attached to"
  ip_protocol                  = "tcp"
  from_port                    = 3306
  to_port                      = 3306
  referenced_security_group_id = aws_security_group.rds_ec2.id
}

# RDS側: 上のグループが付いたEC2からの接続を許可する
resource "aws_security_group" "rds_ec2" {
  name        = "rds-ec2-1"
  description = "Security group attached to Student-Management-DB to allow EC2 instances with specific security groups attached to connect to the database. Modification could lead to connection loss."
  vpc_id      = aws_vpc.main.id
}

resource "aws_vpc_security_group_ingress_rule" "rds_from_ec2" {
  security_group_id            = aws_security_group.rds_ec2.id
  description                  = "Rule to allow connections from EC2 instances with ${aws_security_group.ec2_rds.id} attached"
  ip_protocol                  = "tcp"
  from_port                    = 3306
  to_port                      = 3306
  referenced_security_group_id = aws_security_group.ec2_rds.id
}

# ===== RDSの作成時に自動で作られたグループ =====
# 自分のIPを許可しているが、RDSは非公開のため、PCから直接は接続できない
resource "aws_security_group" "rds" {
  name        = "Student-Management-DB-Security-GP"
  description = "Created by RDS management console"
  vpc_id      = aws_vpc.main.id
}

resource "aws_vpc_security_group_ingress_rule" "rds_my_ip" {
  security_group_id = aws_security_group.rds.id
  ip_protocol       = "tcp"
  from_port         = 3306
  to_port           = 3306
  cidr_ipv4         = var.my_ip_cidr
}

resource "aws_vpc_security_group_egress_rule" "rds_all" {
  security_group_id = aws_security_group.rds.id
  ip_protocol       = "-1"
  cidr_ipv4         = "0.0.0.0/0"
}
