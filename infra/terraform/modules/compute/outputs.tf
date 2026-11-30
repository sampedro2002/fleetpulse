output "instance_id" {
  description = "EC2 instance ID."
  value       = aws_instance.this.id
}

output "public_ip" {
  description = "Elastic IP of the host."
  value       = aws_eip.this.public_ip
}

output "private_ip" {
  description = "Private IP of the host."
  value       = aws_instance.this.private_ip
}

output "iam_role_arn" {
  description = "ARN of the least-privilege instance role."
  value       = aws_iam_role.instance.arn
}
