# QA environment (branch `test`). Single public EC2 + Caddy per Confluence 6.2:
# one host, data as containers, no ALB/NLB/NAT yet.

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
      Environment = "qa"
      ManagedBy   = "terraform"
      Ticket      = "FTW-48"
    }
  }
}

module "network" {
  source = "../../modules/network"

  region               = var.aws_region
  name_prefix          = "fleetpulse-qa"
  vpc_cidr             = "10.10.0.0/16"
  public_subnet_cidrs  = ["10.10.1.0/24", "10.10.2.0/24"]
  private_subnet_cidrs = ["10.10.11.0/24", "10.10.12.0/24"]

  admin_cidr         = var.admin_cidr
  gps_cidr_blocks    = var.gps_cidr_blocks
  enable_nat_gateway = false
}

module "data" {
  source = "../../modules/data"

  name_prefix            = "fleetpulse-qa"
  backup_bucket_prefix   = "fleetpulse-qa-backups-"
  backup_expiration_days = 30

  # 6.2 section 7.5: QA transitions to Glacier Instant Retrieval at 7 days.
  backup_transitions = [
    { days = 7, storage_class = "GLACIER_IR" }
  ]

  # Same account/region as PROD? Override here, e.g. "command_audit_qa".
  command_audit_table_name = "command_audit"
}

module "compute" {
  source = "../../modules/compute"

  name_prefix        = "fleetpulse-qa"
  environment        = "qa"
  subnet_id          = module.network.public_subnet_ids[0]
  security_group_ids = [module.network.app_security_group_id]
  instance_type      = var.instance_type
  root_volume_size   = var.root_volume_size

  backup_bucket_arn = module.data.backup_bucket_arn
}
