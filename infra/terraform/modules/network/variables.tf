variable "region" {
  description = "AWS region; used to build the DynamoDB gateway endpoint service name."
  type        = string
}

variable "name_prefix" {
  description = "Prefix for resource names, e.g. fleetpulse-qa."
  type        = string
}

variable "vpc_cidr" {
  description = "VPC CIDR. 6.2: 10.10.0.0/16 in QA, 10.20.0.0/16 in PROD."
  type        = string
}

variable "public_subnet_cidrs" {
  description = "Two public subnet CIDRs in different AZs."
  type        = list(string)
}

variable "private_subnet_cidrs" {
  description = "Two private subnet CIDRs in different AZs (data tier)."
  type        = list(string)
}

variable "admin_cidr" {
  description = "Only CIDR allowed to reach the host on SSH (22). Required; no default on purpose."
  type        = string
}

variable "gps_cidr_blocks" {
  description = "CIDRs allowed to reach TCP 5001 (GPS devices). Restrict to operator ranges before production."
  type        = list(string)
  default     = ["0.0.0.0/0"]
}

variable "enable_nat_gateway" {
  description = "Create a NAT gateway for the private subnets. Off until something runs in a private subnet."
  type        = bool
  default     = false
}

variable "tags" {
  description = "Extra tags merged into every resource."
  type        = map(string)
  default     = {}
}
