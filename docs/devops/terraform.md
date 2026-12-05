# 6.2 Terraform (FTW-48)

Confluence page 6.2. This file documents the Terraform code under
`infra/terraform/`: how to run it, the variables, the estimated cost and the
difference between this proposal and the original ticket text.

> **No AWS resource was created while writing this ticket.** Validation is
> limited to `terraform fmt -check -recursive`, `terraform init -backend=false`
> and `terraform validate`. `terraform plan` and `terraform apply` were **never**
> run — they would talk to AWS.

## 1. Architecture decision (read first)

This code follows the **approved architecture in 6.2 / FTW-28: EC2 + Docker
Compose** — one application host per environment running `infra/compose.qa.yaml`
and `infra/compose.prod.yaml` (local development uses `infra/compose.yaml`),
with the data tier as containers in QA and managed services in production as a
documented evolution. High availability (Multi-AZ / multiple compute nodes,
course 1.3 item 17) is **proposed / pending professor confirmation** (ADR-019),
not yet required or implemented.

The original FTW-48 ticket text proposed a different stack (**ECS + RDS +
ElastiCache + MongoDB Atlas**). That difference is recorded here as a proposal
for the `9. Decisions` section of the Confluence plan; only the approved
EC2 + Compose architecture is implemented:

| Area | Ticket text | This implementation (6.2 / FTW-28) |
| --- | --- | --- |
| Compute | ECS (Fargate tasks) | EC2 with user-data installing Docker + Compose, Elastic IP |
| PostgreSQL / Redis / Mongo | RDS + ElastiCache + Atlas provisioned by Terraform | Not provisioned here; containers in QA, managed services as a documented evolution |
| Entry traffic | ALB/NLB created by Terraform | Not in this ticket (documented evolution, 6.2 section 6.6) |
| Backups | — | S3 bucket with the lifecycle from 6.2 section 7.5 |
| Audit table | — | DynamoDB `command_audit`, schema identical to `infra/db/dynamodb/command-audit-table.json` |

**Scope of FTW-48:** network, EC2 + IAM, S3 backups, DynamoDB `command_audit`,
the DynamoDB VPC endpoint and the remote-state layout. Everything else (ALB,
NLB, Route 53, RDS, ElastiCache, Atlas, NAT) is intentionally out of scope and
left as the evolution described by 6.2.

**CMS PaaS — TODO.** The headless CMS is a PaaS decision for the team (hosted
service vs container on the EC2). Nothing is provisioned for it here; when the
choice is made, add it to `modules/compute` (container) or document the
external service in 6.2.

## 2. Layout: directories, not workspaces

```
infra/terraform/
├── backend.hcl.example        # remote state template (S3 + DynamoDB lock)
├── modules/
│   ├── network/               # VPC, 2 public + 2 private subnets, IGW,
│   │                          # optional NAT, security groups, DynamoDB endpoint
│   ├── compute/               # EC2 (AL2023, IMDSv2, encrypted EBS), Elastic IP,
│   │                          # user-data (Docker + Compose), IAM instance role
│   └── data/                  # S3 backups bucket (versioned, encrypted,
│                              # lifecycle) + DynamoDB command_audit
└── envs/
    ├── qa/                    # 10.10.0.0/16, t3.medium, 60 GB, Glacier IR @7d
    └── prod/                  # 10.20.0.0/16, m6i.large, 100 GB, IA @30 / Glacier @90
```

**Why separate directories instead of `terraform workspace`?**

- **One state per environment.** A mistake in QA can never touch PROD state;
  with workspaces both states live in the same backend prefix and switching is
  a single command away.
- **Different variables, different code paths.** QA and PROD differ in CIDRs,
  instance size, lifecycle rules and (later) in which services exist. In
  directories each env is explicit and readable; with workspaces the
  differences end up in `count`/`for_each` conditionals keyed on
  `terraform.workspace`.
- **Independent CI/deploy.** Each env directory can get its own pipeline step
  (`cd envs/qa && terraform apply`) without workspace selection logic.
- Workspaces would be the better fit for *many structurally identical*
  environments (e.g. 10 tenant stacks). FleetPulse has exactly two, and they
  are not identical — so directories win.

## 3. What each environment creates

| Resource | Module | QA | PROD |
| --- | --- | --- | --- |
| VPC | network | `10.10.0.0/16` | `10.20.0.0/16` |
| Public subnets (2 AZ) | network | `10.10.1.0/24`, `10.10.2.0/24` | `10.20.1.0/24`, `10.20.2.0/24` |
| Private subnets (2 AZ, data tier) | network | `10.10.11.0/24`, `10.10.12.0/24` | `10.20.11.0/24`, `10.20.12.0/24` |
| NAT gateway | network | off (`enable_nat_gateway = false`) | off until something runs privately |
| Security groups | network | `app`: 80/443 + 5001 open, SSH only from `admin_cidr`; `data`: 5432/6379 from `app` only | same |
| DynamoDB VPC endpoint | network | gateway endpoint on all route tables | same |
| EC2 + Elastic IP | compute | `t3.medium`, 60 GB gp3 | `m6i.large`, 100 GB gp3 |
| user-data | compute | installs Docker Engine + Compose v2, writes `/opt/fleetpulse/ENVIRONMENT` | same |
| IAM instance role | compute | SSM Session Manager + CloudWatch logs + S3 backups + `fleetpulse-*` secrets/parameters only | same |
| S3 backups bucket | data | versioned, SSE-KMS, public access blocked, Glacier IR @7d, expire @30d | IA @30d, Glacier @90d, expire @365d |
| DynamoDB `command_audit` | data | PAY_PER_REQUEST, PK/SK + GSI1 (ALL) | same |

Security details (6.2 section 3.1 and 8.2): IMDSv2 mandatory, EBS encrypted,
no secret values in the repo (only placeholder names), SSH locked to
`var.admin_cidr`, SSM Session Manager preferred over SSH.

## 4. Running it

### 4.1 Safe checks (no AWS credentials needed)

```bash
terraform fmt -check -recursive infra/terraform   # formatting
cd infra/terraform/envs/qa
terraform init -backend=false                     # download providers only
terraform validate                                # schema + type check
# repeat in envs/prod
```

### 4.2 Real usage (after review, with credentials)

1. **Bootstrap the remote state once** (bucket + lock table; not managed by
   this code because it cannot manage its own state):

   ```bash
   aws s3api create-bucket --bucket fleetpulse-terraform-state-<account-id> \
     --region us-east-1
   aws s3api put-bucket-versioning --bucket fleetpulse-terraform-state-<account-id> \
     --versioning-configuration Status=Enabled
   aws dynamodb create-table --table-name fleetpulse-terraform-locks \
     --attribute-definitions AttributeName=LockID,AttributeType=S \
     --key-schema AttributeName=LockID,KeyType=HASH \
     --billing-mode PAY_PER_REQUEST
   ```

2. **Configure the backend** (never commit the filled file):

   ```bash
   cd infra/terraform
   cp backend.hcl.example backend.hcl   # edit bucket/region/key
   cd envs/qa
   terraform init -backend-config=../../backend.hcl
   ```

   Each environment must use a **different `key`** (`fleetpulse/qa/...` vs
   `fleetpulse/prod/...`) so they never share a state file.

3. **Variables**: copy `terraform.tfvars.example` → `terraform.tfvars`
   (git-ignored) and set `admin_cidr` (required, no default on purpose).
   Then `terraform plan` (review!), `terraform apply`.

### 4.3 Variables

| Name | Where | Default | Meaning |
| --- | --- | --- | --- |
| `aws_region` | envs | `us-east-1` | Region (6.2 uses us-east-1 for the estimate) |
| `admin_cidr` | envs | *none, required* | Only CIDR allowed on SSH 22 |
| `gps_cidr_blocks` | envs | `["0.0.0.0/0"]` | CIDRs allowed on TCP 5001; restrict to the operator ranges |
| `instance_type` | envs | `t3.medium` / `m6i.large` | EC2 size (6.2 section 4) |
| `root_volume_size` | envs | `60` / `100` | Root EBS GB (gp3, encrypted) |
| `vpc_cidr`, subnet CIDRs | envs (hardcoded) | 6.2 values | Keep them in the env file, they are part of the environment definition |
| `enable_nat_gateway` | network | `false` | Flip when a service runs in a private subnet |
| `backup_transitions`, `backup_expiration_days` | data (hardcoded per env) | 6.2 section 7.5 | S3 lifecycle |
| `command_audit_table_name` | data | `command_audit` | Override if QA and PROD share one AWS account/region |

### 4.4 Secrets

No secret value exists in this repository. The instance role may read only
`arn:aws:secretsmanager:*:*:secret:fleetpulse-*` and
`arn:aws:ssm:*:*:parameter/fleetpulse/*`; create the actual values by hand in
Secrets Manager or SSM Parameter Store following that naming convention
(`fleetpulse/<env>/<name>`). The `.env` files used by Docker Compose stay on
the host with mode `600`, generated from `infra/.env.example` (see 6.2 section 6.4).

### 4.5 DynamoDB `command_audit`

The table in `modules/data` is a one-to-one translation of
`infra/db/dynamodb/command-audit-table.json` (FTW-5 branch):

- `PK` (S, HASH) + `SK` (S, RANGE)
- `GSI1` over `GSI1PK` (S, HASH) / `GSI1SK` (S, RANGE), projection `ALL`
- `BillingMode: PAY_PER_REQUEST`

If QA and PROD are applied into the same AWS account and region, DynamoDB
names collide: change `command_audit_table_name` in **one** of the two
`envs/*/main.tf` files (e.g. `command_audit_qa`). Only the name changes — the
schema must keep matching the JSON template.

## 5. Estimated monthly cost

Reuses the 6.2 table (order of magnitude, us-east-1, no discounts):

| Environment | Components (6.2) | Range $/month |
| --- | --- | --- |
| QA | 1 EC2 `t3.medium`, EBS 60 GB, EIP, S3, CloudWatch | **40 – 80** |
| PROD | ALB, NLB, 2 × EC2 `m6i.large`, RDS Multi-AZ, ElastiCache, Atlas M10, NAT, S3, CloudWatch | **400 – 900** |

What **this Terraform** actually creates today (subset of the above):

| Item | QA | PROD | Basis |
| --- | --- | --- | --- |
| EC2 `t3.medium` / `m6i.large` | ~30 | ~70 | On-demand, 730 h |
| EBS gp3 60 / 100 GB | ~5 | ~8 | $0.08/GB-month |
| Elastic IP | 0 while attached | 0 while attached | Free when bound to a running instance |
| S3 backups (20 / 200 GB) | ~0.5 – 1 | ~5 – 10 | 6.2 range |
| DynamoDB `command_audit` | ~0 | ~0 | On-demand, audit volume |
| VPC gateway endpoint | 0 | 0 | Free |
| NAT gateway | 0 (disabled) | 0 (disabled) | ~$32/month when enabled — that is why it stays off |
| **Subtotal of FTW-48 resources** | **~35 – 45** | **~85 – 100** | Sum of the rows above |

The full environment ranges include services that are **not** provisioned by
this ticket (ALB/NLB, RDS, ElastiCache, Atlas, NAT) and belong to the 6.2
evolution. If the team later moves to the ECS variant described in
`docs/devops/6.2-infrastructure.md`, that document's Fargate table applies
instead (~245 – 300 QA, ~1,090 – 1,330 PROD).

## 6. Validation already run

```text
terraform fmt -check -recursive infra/terraform   -> exit 0
cd envs/qa  : terraform init -backend=false       -> exit 0 (aws provider 6.74.0)
              terraform validate                  -> Success! The configuration is valid.
cd envs/prod: terraform init -backend=false       -> exit 0
              terraform validate                  -> Success! The configuration is valid.
```

No `plan`, no `apply`, nothing sent to AWS.

## 7. References

- Confluence 6.2 (`fleetpulse-docs-confluence/infra/6.2-infra-aws.md`) —
  approved EC2 + Compose architecture, Security Groups, backups, costs.
- `docs/devops/6.2-infrastructure.md` — ECS/Fargate variant and its cost
  table (evolution path).
- `infra/db/dynamodb/command-audit-table.json` (FTW-5 branch) — schema that
  `command_audit` must match.
- Terraform AWS provider: https://registry.terraform.io/providers/hashicorp/aws
