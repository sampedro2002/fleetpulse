output "vpc_id" {
  description = "ID of the VPC."
  value       = aws_vpc.this.id
}

output "public_subnet_ids" {
  description = "Public subnet IDs (app host lives here)."
  value       = aws_subnet.public[*].id
}

output "private_subnet_ids" {
  description = "Private subnet IDs (data tier evolution)."
  value       = aws_subnet.private[*].id
}

output "app_security_group_id" {
  description = "Security group for the application host."
  value       = aws_security_group.app.id
}

output "data_security_group_id" {
  description = "Security group for the data tier (5432/6379 from app only)."
  value       = aws_security_group.data.id
}

output "nat_gateway_id" {
  description = "NAT gateway id, null when enable_nat_gateway is false."
  value       = try(aws_nat_gateway.this[0].id, null)
}
