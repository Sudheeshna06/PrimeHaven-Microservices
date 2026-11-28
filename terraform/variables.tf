variable "mail_password" {
  description = "Gmail App Password for email notifications"
  sensitive   = true
  default     = ""
}

variable "jwt_secret" {
  description = "JWT signing secret"
  sensitive   = true
  default     = "PrimeHavenSuperSecretKeyForJWTAuthentication2026SecureHMACSHA256"
}
