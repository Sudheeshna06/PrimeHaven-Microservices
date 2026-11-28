output "deployment_url" {
  description = "PrimeHaven Swagger UI URL"
  value       = "http://${aws_eip.primehaven.public_ip}:8080/swagger-ui.html"
}

output "eureka_dashboard" {
  description = "Eureka Service Registry"
  value       = "http://${aws_eip.primehaven.public_ip}:8761"
}

output "public_ip" {
  value = aws_eip.primehaven.public_ip
}

output "ssh_command" {
  value = "ssh -i primehaven-key.pem ec2-user@${aws_eip.primehaven.public_ip}"
}
