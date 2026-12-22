locals {
  # EC2とRDSを置くアベイラビリティゾーン
  main_az = "ap-northeast-1a"

  # サブネットの一覧。route_table は、下の aws_route_table のどれを使うかを表す
  # private1 と private2 は、VPCの作成時に自動で作られたもの（現在は未使用）
  subnets = {
    public1  = { name = "StudentManagement-subnet-public1-ap-northeast-1a", cidr = "10.0.0.0/20", az = "ap-northeast-1a", route_table = "public" }
    public2  = { name = "StudentManagement-subnet-public2-ap-northeast-1c", cidr = "10.0.16.0/20", az = "ap-northeast-1c", route_table = "public" }
    private1 = { name = "StudentManagement-subnet-private1-ap-northeast-1a", cidr = "10.0.128.0/20", az = "ap-northeast-1a", route_table = "private1" }
    private2 = { name = "StudentManagement-subnet-private2-ap-northeast-1c", cidr = "10.0.144.0/20", az = "ap-northeast-1c", route_table = "private2" }
    rds1     = { name = "RDS-Pvt-subnet-1", cidr = "10.0.32.0/25", az = "ap-northeast-1a", route_table = "rds" }
    rds2     = { name = "RDS-Pvt-subnet-2", cidr = "10.0.32.128/25", az = "ap-northeast-1c", route_table = "rds" }
    rds3     = { name = "RDS-Pvt-subnet-3", cidr = "10.0.33.0/25", az = "ap-northeast-1d", route_table = "rds" }
  }

  # インターネットへの経路を持たないルートテーブル
  private_route_tables = {
    private1 = "StudentManagement-rtb-private1-ap-northeast-1a"
    private2 = "StudentManagement-rtb-private2-ap-northeast-1c"
    rds      = "RDS-Pvt-rt"
  }

  route_table_ids = merge(
    { public = aws_route_table.public.id },
    { for key, table in aws_route_table.private : key => table.id }
  )
}

# AWS上の自分専用のネットワーク
resource "aws_vpc" "main" {
  cidr_block           = "10.0.0.0/16"
  enable_dns_support   = true
  enable_dns_hostnames = true

  tags = { Name = "StudentManagement-vpc" }
}

# VPCとインターネットをつなぐ出入口
resource "aws_internet_gateway" "main" {
  vpc_id = aws_vpc.main.id

  tags = { Name = "StudentManagement-igw" }
}

resource "aws_subnet" "main" {
  for_each = local.subnets

  vpc_id            = aws_vpc.main.id
  cidr_block        = each.value.cidr
  availability_zone = each.value.az

  tags = { Name = each.value.name }
}

# パブリックサブネット用。VPCの外への通信をインターネットゲートウェイに送る
resource "aws_route_table" "public" {
  vpc_id = aws_vpc.main.id

  route {
    cidr_block = "0.0.0.0/0"
    gateway_id = aws_internet_gateway.main.id
  }

  tags = { Name = "StudentManagement-rtb-public" }
}

# プライベートサブネット用。VPCの中だけで通信できる
resource "aws_route_table" "private" {
  for_each = local.private_route_tables

  vpc_id = aws_vpc.main.id

  tags = { Name = each.value }
}

resource "aws_route_table_association" "main" {
  for_each = local.subnets

  subnet_id      = aws_subnet.main[each.key].id
  route_table_id = local.route_table_ids[each.value.route_table]
}
