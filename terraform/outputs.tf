output "deployment_url" {
  description = "PrimeHaven API Gateway URL"
  value       = "http://${aws_lb.primehaven.dns_name}/swagger-ui.html"
}

output "rds_endpoint" {
  description = "RDS MySQL endpoint"
  value       = aws_db_instance.primehaven.endpoint
}

output "ecs_cluster_name" {
  description = "ECS Cluster name"
  value       = aws_ecs_cluster.primehaven.name
}
