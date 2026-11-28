# ── VPC ──────────────────────────────────────────────
resource "aws_vpc" "primehaven" {
  cidr_block           = "10.0.0.0/16"
  enable_dns_hostnames = true
  enable_dns_support   = true
  tags = { Name = "primehaven-vpc" }
}

resource "aws_internet_gateway" "primehaven" {
  vpc_id = aws_vpc.primehaven.id
  tags   = { Name = "primehaven-igw" }
}

resource "aws_subnet" "public_a" {
  vpc_id                  = aws_vpc.primehaven.id
  cidr_block              = "10.0.1.0/24"
  availability_zone       = "${var.aws_region}a"
  map_public_ip_on_launch = true
  tags = { Name = "primehaven-public-a" }
}

resource "aws_subnet" "public_b" {
  vpc_id                  = aws_vpc.primehaven.id
  cidr_block              = "10.0.2.0/24"
  availability_zone       = "${var.aws_region}b"
  map_public_ip_on_launch = true
  tags = { Name = "primehaven-public-b" }
}

resource "aws_route_table" "public" {
  vpc_id = aws_vpc.primehaven.id
  route {
    cidr_block = "0.0.0.0/0"
    gateway_id = aws_internet_gateway.primehaven.id
  }
  tags = { Name = "primehaven-rt" }
}

resource "aws_route_table_association" "a" {
  subnet_id      = aws_subnet.public_a.id
  route_table_id = aws_route_table.public.id
}
resource "aws_route_table_association" "b" {
  subnet_id      = aws_subnet.public_b.id
  route_table_id = aws_route_table.public.id
}

# ── Security Groups ───────────────────────────────────
resource "aws_security_group" "alb" {
  name   = "primehaven-alb-sg"
  vpc_id = aws_vpc.primehaven.id
  ingress {
    from_port   = 80
    to_port     = 80
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }
  ingress {
    from_port   = 443
    to_port     = 443
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }
  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }
  tags = { Name = "primehaven-alb-sg" }
}

resource "aws_security_group" "ecs" {
  name   = "primehaven-ecs-sg"
  vpc_id = aws_vpc.primehaven.id
  ingress {
    from_port       = 0
    to_port         = 65535
    protocol        = "tcp"
    security_groups = [aws_security_group.alb.id]
  }
  ingress {
    from_port = 0
    to_port   = 65535
    protocol  = "tcp"
    self      = true
  }
  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }
  tags = { Name = "primehaven-ecs-sg" }
}

resource "aws_security_group" "rds" {
  name   = "primehaven-rds-sg"
  vpc_id = aws_vpc.primehaven.id
  ingress {
    from_port       = 3306
    to_port         = 3306
    protocol        = "tcp"
    security_groups = [aws_security_group.ecs.id]
  }
  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }
  tags = { Name = "primehaven-rds-sg" }
}
