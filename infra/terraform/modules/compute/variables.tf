variable "name_prefix" {
  description = "Prefix for resource names, e.g. fleetpulse-qa."
  type        = string
}

variable "environment" {
  description = "Environment marker written by user-data (qa / prod)."
  type        = string
}

variable "subnet_id" {
  description = "Subnet for the instance (public subnet in this architecture)."
  type        = string
}

variable "security_group_ids" {
  description = "Security groups attached to the instance."
  type        = list(string)
}

variable "instance_type" {
  description = "EC2 instance type. 6.2: t3.medium in QA, m6i.large in PROD."
  type        = string
}

variable "root_volume_size" {
  description = "Root EBS size in GB (gp3, encrypted)."
  type        = number
}

variable "backup_bucket_arn" {
  description = "ARN of the S3 backups bucket; the instance role may read/write it."
  type        = string
}

variable "tags" {
  description = "Extra tags merged into every resource."
  type        = map(string)
  default     = {}
}
