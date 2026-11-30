output "backup_bucket_name" {
  description = "Name of the S3 backups bucket."
  value       = aws_s3_bucket.backups.bucket
}

output "backup_bucket_arn" {
  description = "ARN of the S3 backups bucket."
  value       = aws_s3_bucket.backups.arn
}

output "command_audit_table_name" {
  description = "Name of the command_audit DynamoDB table."
  value       = aws_dynamodb_table.command_audit.name
}

output "command_audit_table_arn" {
  description = "ARN of the command_audit DynamoDB table."
  value       = aws_dynamodb_table.command_audit.arn
}
