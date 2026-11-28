# ── VPC & Networking ─────────────────────────────────
data "aws_vpc" "default" {
  default = true
}

data "aws_subnets" "default" {
  filter {
    name   = "vpc-id"
    values = [data.aws_vpc.default.id]
  }
  filter {
    name   = "availability-zone"
    values = ["us-east-1a", "us-east-1b", "us-east-1c", "us-east-1d"]
  }
}

# ── Security Group ────────────────────────────────────
resource "aws_security_group" "primehaven" {
  name        = "primehaven-sg"
  description = "PrimeHaven microservices security group"
  vpc_id      = data.aws_vpc.default.id

  ingress {
    from_port   = 22
    to_port     = 22
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
    description = "SSH"
  }
  ingress {
    from_port   = 8080
    to_port     = 8080
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
    description = "API Gateway"
  }
  ingress {
    from_port   = 8761
    to_port     = 8761
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
    description = "Eureka"
  }
  ingress {
    from_port   = 80
    to_port     = 80
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
    description = "HTTP"
  }
  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }
  tags = { Name = "primehaven-sg" }
}

# ── TLS Key Pair (auto-generated) ────────────────────
resource "tls_private_key" "primehaven" {
  algorithm = "RSA"
  rsa_bits  = 4096
}

resource "aws_key_pair" "primehaven" {
  key_name   = "primehaven-key"
  public_key = tls_private_key.primehaven.public_key_openssh
}

resource "local_file" "primehaven_pem" {
  content         = tls_private_key.primehaven.private_key_pem
  filename        = "${path.module}/primehaven-key.pem"
  file_permission = "0400"
}

# ── EC2 Instance ──────────────────────────────────────
data "aws_ami" "amazon_linux" {
  most_recent = true
  owners      = ["amazon"]
  filter {
    name   = "name"
    values = ["al2023-ami-*-x86_64"]
  }
  filter {
    name   = "virtualization-type"
    values = ["hvm"]
  }
}

resource "aws_instance" "primehaven" {
  ami                         = data.aws_ami.amazon_linux.id
  instance_type               = "t3.large"
  subnet_id                   = tolist(data.aws_subnets.default.ids)[0]
  vpc_security_group_ids      = [aws_security_group.primehaven.id]
  associate_public_ip_address = true
  key_name                    = aws_key_pair.primehaven.key_name

  root_block_device {
    volume_size = 30
    volume_type = "gp3"
  }

  user_data = base64encode(templatefile("${path.module}/userdata.sh", {
    mail_password = var.mail_password
    jwt_secret    = var.jwt_secret
  }))

  tags = { Name = "primehaven-server" }
}

resource "aws_eip" "primehaven" {
  instance = aws_instance.primehaven.id
  domain   = "vpc"
  tags     = { Name = "primehaven-eip" }
}
