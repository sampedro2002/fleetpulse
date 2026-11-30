variable "aws_region" {
  description = "AWS region for QA (6.2 uses us-east-1 for the cost estimate)."
  type        = string
  default     = "us-east-1"
}

variable "admin_cidr" {
  description = "Only CIDR allowed to reach the host on SSH (22), e.g. 203.0.113.10/32. No default on purpose."
  type        = string
}

variable "gps_cidr_blocks" {
  description = "CIDRs allowed to reach TCP 5001 (GPS devices)."
  type        = list(string)
  default     = ["0.0.0.0/0"]
}

variable "instance_type" {
  description = "EC2 size for QA: 6.2 section 4 defines 1 x t3.medium (2 vCPU, 4 GB)."
  type        = string
  default     = "t3.medium"
}

variable "root_volume_size" {
  description = "Root EBS in GB; 6.2 section 8.3 budgets 60 GB for QA."
  type        = number
  default     = 60
}
