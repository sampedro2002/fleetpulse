# PROD environment (branch `main`). Confluence 6.2: VPC 10.20.0.0/16, app host
# with Docker Compose behind the ALB/NLB entry points. This ticket provisions
# the network, the EC2 host, the backups bucket and DynamoDB; the managed data
# services (RDS, ElastiCache, Atlas) and the ALB/NLB are the documented
# evolution, not part of FTW-48.

terraform {
  required_version = ">= 1.6.0"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = ">= 5.0, < 7.0"
    }
  }

  # Remote state (S3 + DynamoDB lock). Copy backend.hcl.example to
  # infra/terraform/backend.hcl and run:
  #   terraform init -backend-config=../../backend.hcl
  backend "s3" {}
}

provider "aws" {
  region = var.aws_region

  default_tags {
    tags = {
      Project     = "fleetpulse"
      Environment = "prod"
      ManagedBy   = "terraform"
      Ticket      = "FTW-48"
    }
  }
}

module "network" {
  source = "../../modules/network"

  region               = var.aws_region
  name_prefix          = "fleetpulse-prod"
  vpc_cidr             = "10.20.0.0/16"
  public_subnet_cidrs  = ["10.20.1.0/24", "10.20.2.0/24"]
  private_subnet_cidrs = ["10.20.11.0/24", "10.20.12.0/24"]

  admin_cidr         = var.admin_cidr
  gps_cidr_blocks    = var.gps_cidr_blocks
  enable_nat_gateway = false # flip to true when a service runs in a private subnet
}

module "data" {
  source = "../../modules/data"

  name_prefix            = "fleetpulse-prod"
  backup_bucket_prefix   = "fleetpulse-prod-backups-"
  backup_expiration_days = 365

  # 6.2 section 7.5: Standard-IA at 30 days, Glacier at 90, expire at 365.
  backup_transitions = [
    { days = 30, storage_class = "STANDARD_IA" },
    { days = 90, storage_class = "GLACIER" }
  ]

  # Same account/region as QA? Override here instead of in QA.
  command_audit_table_name = "command_audit"
}

module "compute" {
  source = "../../modules/compute"

  name_prefix        = "fleetpulse-prod"
  environment        = "prod"
  subnet_id          = module.network.public_subnet_ids[0]
  security_group_ids = [module.network.app_security_group_id]
  instance_type      = var.instance_type
  root_volume_size   = var.root_volume_size

  backup_bucket_arn = module.data.backup_bucket_arn
}
