variable "aws_region" {
  type    = string
  default = "us-east-1"
}

variable "state_bucket" {
  description = "Same bucket as backend.hcl; used to read the envs/shared state."
  type        = string
}

variable "git_branch" {
  description = "Branch the replicas deploy."
  type        = string
  default     = "test"
}

variable "replicas" {
  description = "EC2 replicas, one per AZ with 3."
  type        = number
  default     = 3
}

variable "instance_type" {
  type    = string
  default = "t3.medium"
}

variable "asg_health_check_type" {
  description = "EC2 until MONGODB_URI and the Docker Hub token are filled in SSM, then ELB."
  type        = string
  default     = "EC2"
}

variable "dockerhub_username" {
  type    = string
  default = "bnsampedro"
}

variable "images" {
  description = "Moving tags pushed by .github/workflows/deploy.yml on every push to test. Backend images go to bnsampedro/fleetpulsebackend and the fleet app to bnsampedro/fleetpulsefrontend."
  type        = map(string)
  default = {
    CORE_API_IMAGE    = "docker.io/bnsampedro/fleetpulsebackend:core-api-qa"
    GPS_GATEWAY_IMAGE = "docker.io/bnsampedro/fleetpulsebackend:gps-gateway-qa"
    API_GATEWAY_IMAGE = "docker.io/bnsampedro/fleetpulsebackend:api-gateway-qa"
    ASSISTANT_IMAGE   = "docker.io/bnsampedro/fleetpulsebackend:assistant-qa"
    FLEET_APP_IMAGE   = "docker.io/bnsampedro/fleetpulsefrontend:fleet-app-qa"
  }
}

variable "extra_env" {
  type    = map(string)
  default = { RETENTION_DAYS_OVERRIDE = "14" }
}

variable "db_instance_class" {
  type    = string
  default = "db.t3.micro"
}

variable "db_multi_az" {
  type    = bool
  default = false
}

variable "deletion_protection" {
  type    = bool
  default = false
}

variable "redis_node_type" {
  type    = string
  default = "cache.t3.micro"
}

variable "redis_replicas" {
  type    = number
  default = 0
}

variable "dynamodb_pitr" {
  type    = bool
  default = false
}

variable "mongo_mode" {
  description = "ec2 (MongoDB instance created by Terraform) or atlas (atlas_mongodb_uri)."
  type        = string
  default     = "ec2"
}

variable "atlas_mongodb_uri" {
  description = "Only with mongo_mode = atlas. Set it in terraform.tfvars (git-ignored), never in this file."
  type        = string
  default     = ""
  sensitive   = true
}
