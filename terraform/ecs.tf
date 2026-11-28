# ── ECS Cluster ───────────────────────────────────────
resource "aws_ecs_cluster" "primehaven" {
  name = "primehaven-cluster"
}

resource "aws_iam_role" "ecs_task_execution" {
  name = "primehaven-ecs-execution-role"
  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Action    = "sts:AssumeRole"
      Effect    = "Allow"
      Principal = { Service = "ecs-tasks.amazonaws.com" }
    }]
  })
}

resource "aws_iam_role_policy_attachment" "ecs_execution" {
  role       = aws_iam_role.ecs_task_execution.name
  policy_arn = "arn:aws:iam::aws:policy/service-role/AmazonECSTaskExecutionRolePolicy"
}

locals {
  db_url_base = "jdbc:mysql://${aws_db_instance.primehaven.endpoint}"
  common_env = [
    { name = "JWT_SECRET",  value = var.jwt_secret },
    { name = "EUREKA_CLIENT_SERVICEURL_DEFAULTZONE",
      value = "http://${aws_lb.primehaven.dns_name}:8761/eureka/" }
  ]
  services = {
    eureka   = { port = 8761, image = "eureka-server",    db = null }
    auth     = { port = 8082, image = "auth-service",     db = "primehaven_auth" }
    property = { port = 8081, image = "property-service", db = "primehaven_property" }
    inquiry  = { port = 8083, image = "inquiry-service",  db = "primehaven_inquiry" }
    visit    = { port = 8084, image = "visit-service",    db = "primehaven_visit" }
    payment  = { port = 8086, image = "payment-service",  db = "primehaven_payment" }
    gateway  = { port = 8080, image = "api-gateway",      db = null }
  }
}

resource "aws_ecs_task_definition" "services" {
  for_each                 = local.services
  family                   = "primehaven-${each.key}"
  network_mode             = "awsvpc"
  requires_compatibilities = ["FARGATE"]
  cpu                      = "512"
  memory                   = "1024"
  execution_role_arn       = aws_iam_role.ecs_task_execution.arn

  container_definitions = jsonencode([{
    name      = "primehaven-${each.key}"
    image     = "${var.dockerhub_username}/primehaven-${each.value.image}:${var.docker_image_tag}"
    essential = true
    portMappings = [{ containerPort = each.value.port, protocol = "tcp" }]
    environment = concat(local.common_env, each.value.db != null ? [
      { name = "SPRING_DATASOURCE_URL",
        value = "${local.db_url_base}/${each.value.db}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC" },
      { name = "SPRING_DATASOURCE_USERNAME", value = var.db_username },
      { name = "SPRING_DATASOURCE_PASSWORD", value = var.db_password }
    ] : [], each.key == "payment" ? [
      { name = "MAIL_USERNAME", value = "2400032271cse1@gmail.com" },
      { name = "MAIL_PASSWORD", value = var.mail_password }
    ] : [])
    logConfiguration = {
      logDriver = "awslogs"
      options = {
        "awslogs-group"         = "/ecs/primehaven"
        "awslogs-region"        = var.aws_region
        "awslogs-stream-prefix" = each.key
      }
    }
  }])
}

resource "aws_cloudwatch_log_group" "primehaven" {
  name              = "/ecs/primehaven"
  retention_in_days = 7
}

resource "aws_ecs_service" "services" {
  for_each        = local.services
  name            = "primehaven-${each.key}"
  cluster         = aws_ecs_cluster.primehaven.id
  task_definition = aws_ecs_task_definition.services[each.key].arn
  desired_count   = 1
  launch_type     = "FARGATE"

  network_configuration {
    subnets          = [aws_subnet.public_a.id, aws_subnet.public_b.id]
    security_groups  = [aws_security_group.ecs.id]
    assign_public_ip = true
  }

  dynamic "load_balancer" {
    for_each = each.key == "gateway" ? [1] : []
    content {
      target_group_arn = aws_lb_target_group.gateway.arn
      container_name   = "primehaven-gateway"
      container_port   = 8080
    }
  }

  depends_on = [aws_lb_listener.http]
}
