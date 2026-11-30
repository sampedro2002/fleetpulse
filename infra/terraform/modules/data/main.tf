# Data module (FTW-48): S3 bucket for PostgreSQL/MongoDB backups with the
# retention policy from Confluence 6.2 (section 7.5), plus the DynamoDB
# `command_audit` table whose schema must match
# `infra/db/dynamodb/command-audit-table.json` from the FTW-5 branch
# (PK/SK + GSI1, PAY_PER_REQUEST).

# -----------------------------------------------------------------------------
# S3 backups bucket
# -----------------------------------------------------------------------------

resource "aws_s3_bucket" "backups" {
  # bucket_prefix lets S3 append a random suffix so the name stays globally
  # unique across accounts without hardcoding one here.
  bucket_prefix = var.backup_bucket_prefix
  force_destroy = false

  tags = merge(var.tags, { Name = "${var.name_prefix}-backups" })
}

resource "aws_s3_bucket_versioning" "backups" {
  bucket = aws_s3_bucket.backups.id

  versioning_configuration {
    status = "Enabled"
  }
}

resource "aws_s3_bucket_server_side_encryption_configuration" "backups" {
  bucket = aws_s3_bucket.backups.id

  rule {
    apply_server_side_encryption_by_default {
      sse_algorithm     = "aws:kms"
      kms_master_key_id = "alias/aws/s3"
    }
  }
}

resource "aws_s3_bucket_public_access_block" "backups" {
  bucket = aws_s3_bucket.backups.id

  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

# Lifecycle straight from 6.2 section 7.5:
#   QA   : transition to Glacier Instant Retrieval at 7 days, expire at 30.
#   PROD : Standard-IA at 30, Glacier at 90, expire at 365.
resource "aws_s3_bucket_lifecycle_configuration" "backups" {
  bucket = aws_s3_bucket.backups.id

  rule {
    id     = "backup-retention"
    status = "Enabled"

    filter {}

    dynamic "transition" {
      for_each = var.backup_transitions

      content {
        days          = transition.value.days
        storage_class = transition.value.storage_class
      }
    }

    expiration {
      days = var.backup_expiration_days
    }
  }
}

# -----------------------------------------------------------------------------
# DynamoDB `command_audit`
#
# Schema is an exact copy of infra/db/dynamodb/command-audit-table.json:
#   - hash key PK (S), range key SK (S)
#   - GSI1 over GSI1PK (S) / GSI1SK (S), projection ALL
#   - PAY_PER_REQUEST (no provisioned throughput)
# If QA and PROD share one AWS account/region, override the table name in one
# of the environments (e.g. command_audit_qa); only the name changes, never
# the schema.
# -----------------------------------------------------------------------------

resource "aws_dynamodb_table" "command_audit" {
  name         = var.command_audit_table_name
  billing_mode = "PAY_PER_REQUEST"

  # Table-level keys: hash_key/range_key are still the supported syntax in
  # provider 6.74 (key_schema lands at table level in a later release).
  # The schema is identical to infra/db/dynamodb/command-audit-table.json:
  # PK (HASH) + SK (RANGE).
  hash_key  = "PK"
  range_key = "SK"

  attribute {
    name = "PK"
    type = "S"
  }

  attribute {
    name = "SK"
    type = "S"
  }

  attribute {
    name = "GSI1PK"
    type = "S"
  }

  attribute {
    name = "GSI1SK"
    type = "S"
  }

  global_secondary_index {
    name = "GSI1"

    key_schema {
      attribute_name = "GSI1PK"
      key_type       = "HASH"
    }

    key_schema {
      attribute_name = "GSI1SK"
      key_type       = "RANGE"
    }

    projection_type = "ALL"
  }

  tags = merge(var.tags, { Name = var.command_audit_table_name })
}
