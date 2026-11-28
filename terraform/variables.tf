variable "aws_region" {
  default = "us-east-1"
}

variable "db_username" {
  default = "primehaven"
}

variable "db_password" {
  description = "RDS MySQL password"
  sensitive   = true
}

variable "mail_password" {
  description = "Gmail App Password"
  sensitive   = true
}

variable "jwt_secret" {
  default   = "PrimeHavenSuperSecretKeyForJWTAuthentication2026SecureHMACSHA256"
  sensitive = true
}

variable "docker_image_tag" {
  default = "latest"
}

variable "dockerhub_username" {
  default = "sudheeshnakodumuru"
}
