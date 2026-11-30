output "vpc_id" {
  description = "QA VPC."
  value       = module.network.vpc_id
}

output "instance_public_ip" {
  description = "Elastic IP of the QA host."
  value       = module.compute.public_ip
}

output "backup_bucket" {
  description = "S3 bucket holding QA backups."
  value       = module.data.backup_bucket_name
}

output "command_audit_table" {
  description = "DynamoDB command_audit table (QA)."
  value       = module.data.command_audit_table_name
}
