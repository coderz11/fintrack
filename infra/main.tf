# バケット名の重複を防ぐためのランダム文字列
resource "random_id" "bucket_suffix" {
  byte_length = 4
}

# フロントエンド静的ファイル格納用 S3 バケット
resource "aws_s3_bucket" "frontend" {
  bucket = "${var.project_name}-frontend-${random_id.bucket_suffix.hex}"

  tags = {
    Project     = "FinTrack"
    Environment = "dev"
    ManagedBy   = "Terraform"
  }
}

# パブリックアクセスブロック設定（セキュアなデフォルト構成）
resource "aws_s3_bucket_public_access_block" "frontend" {
  bucket = aws_s3_bucket.frontend.id

  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}
