# Compute module (FTW-48): one EC2 host per environment with an Elastic IP,
# a user-data script that installs Docker + Compose (Confluence 6.2, section
# 6.4), IMDSv2 enforced, encrypted EBS and a least-privilege IAM role.

data "aws_ami" "al2023" {
  most_recent = true
  owners      = ["amazon"]

  filter {
    name   = "name"
    values = ["al2023-ami-*-x86_64"]
  }

  filter {
    name   = "architecture"
    values = ["x86_64"]
  }

  filter {
    name   = "virtualization-type"
    values = ["hvm"]
  }

  filter {
    name   = "state"
    values = ["available"]
  }
}

# -----------------------------------------------------------------------------
# IAM: instance profile with the minimum permissions. SSM Session Manager is
# the preferred access path (6.2 checklist: no open SSH to the internet); the
# admin_cidr SSH rule stays as a fallback.
# -----------------------------------------------------------------------------

resource "aws_iam_role" "instance" {
  name_prefix = "${var.name_prefix}-instance-"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Principal = { Service = "ec2.amazonaws.com" }
      Action    = "sts:AssumeRole"
    }]
  })

  tags = var.tags
}

# SSM Session Manager (no bastion, no open SSH).
resource "aws_iam_role_policy_attachment" "ssm" {
  role       = aws_iam_role.instance.name
  policy_arn = "arn:aws:iam::aws:policy/AmazonSSMManagedInstanceCore"
}

# Least privilege: backups bucket, CloudWatch logs and the secret/parameter
# namespaces used by FleetPulse. No values are stored in the repo; the secrets
# themselves are created by hand in Secrets Manager / SSM (see
# docs/devops/terraform.md).
resource "aws_iam_role_policy" "minimum" {
  name = "fleetpulse-minimum"
  role = aws_iam_role.instance.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid      = "BackupBucket"
        Effect   = "Allow"
        Action   = ["s3:GetObject", "s3:PutObject"]
        Resource = ["${var.backup_bucket_arn}/*"]
      },
      {
        Sid      = "BackupBucketList"
        Effect   = "Allow"
        Action   = ["s3:ListBucket"]
        Resource = [var.backup_bucket_arn]
      },
      {
        Sid    = "Logs"
        Effect = "Allow"
        Action = [
          "logs:CreateLogGroup",
          "logs:CreateLogStream",
          "logs:PutLogEvents"
        ]
        Resource = "arn:aws:logs:*:*:log-group:/fleetpulse/*"
      },
      {
        Sid      = "Secrets"
        Effect   = "Allow"
        Action   = ["secretsmanager:GetSecretValue"]
        Resource = "arn:aws:secretsmanager:*:*:secret:fleetpulse-*"
      },
      {
        Sid      = "Parameters"
        Effect   = "Allow"
        Action   = ["ssm:GetParameter", "ssm:GetParameters"]
        Resource = "arn:aws:ssm:*:*:parameter/fleetpulse/*"
      }
    ]
  })
}

resource "aws_iam_instance_profile" "instance" {
  name_prefix = "${var.name_prefix}-instance-"
  role        = aws_iam_role.instance.name
  tags        = var.tags
}

# -----------------------------------------------------------------------------
# EC2 + Elastic IP
# -----------------------------------------------------------------------------

resource "aws_instance" "this" {
  ami           = data.aws_ami.al2023.id
  instance_type = var.instance_type
  subnet_id     = var.subnet_id

  vpc_security_group_ids = var.security_group_ids
  iam_instance_profile   = aws_iam_instance_profile.instance.name

  user_data                   = templatefile("${path.module}/user_data.sh", { environment = var.environment })
  user_data_replace_on_change = true

  # IMDSv2 mandatory (6.2 security checklist).
  metadata_options {
    http_endpoint = "enabled"
    http_tokens   = "required"
  }

  root_block_device {
    volume_size           = var.root_volume_size
    volume_type           = "gp3"
    encrypted             = true
    delete_on_termination = true
  }

  tags = merge(var.tags, { Name = "${var.name_prefix}-app" })
}

resource "aws_eip" "this" {
  domain   = "vpc"
  instance = aws_instance.this.id

  tags = merge(var.tags, { Name = "${var.name_prefix}-app" })
}
