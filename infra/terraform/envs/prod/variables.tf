variable "aws_region" {
  description = "AWS region for PROD (6.2 uses us-east-1 for the cost estimate)."
  type        = string
  default     = "us-east-1"
}

variable "admin_cidr" {
  description = "Only CIDR allowed to reach the host on SSH (22), e.g. 203.0.113.10/32. No default on purpose."
  type        = string
}

variable "gps_cidr_blocks" {
  description = "CIDRs allowed to reach TCP 5001 (GPS devices). Restrict to the operator/carrier ranges."
  type        = list(string)
  default     = ["0.0.0.0/0"]
}

variable "instance_type" {
  description = "EC2 size for PROD: 6.2 section 4 defines m6i.large (2 vCPU, 8 GB); scale to 2 replicas behind the ALB when metrics demand it."
  type        = string
  default     = "m6i.large"
}

variable "root_volume_size" {
  description = "Root EBS in GB for images, logs and container volumes."
  type        = number
  default     = 100
}
