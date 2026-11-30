variable "name_prefix" {
  description = "Prefix for resource names, e.g. fleetpulse-qa."
  type        = string
}

variable "backup_bucket_prefix" {
  description = "S3 bucket prefix for backups; S3 appends a random suffix."
  type        = string
}

variable "backup_transitions" {
  description = "Lifecycle transitions: list of { days, storage_class } (Confluence 6.2 section 7.5)."
  type = list(object({
    days          = number
    storage_class = string
  }))
  default = []
}

variable "backup_expiration_days" {
  description = "Days after which backup objects expire."
  type        = number
}

variable "command_audit_table_name" {
  description = "DynamoDB table name; schema always matches infra/db/dynamodb/command-audit-table.json."
  type        = string
  default     = "command_audit"
}

variable "tags" {
  description = "Extra tags merged into every resource."
  type        = map(string)
  default     = {}
}
