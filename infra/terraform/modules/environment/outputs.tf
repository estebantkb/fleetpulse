output "public_hostname" {
  value = var.hostnames[0]
}

output "asg_name" {
  value = aws_autoscaling_group.replicas.name
}

output "target_group_arn" {
  value = aws_lb_target_group.this.arn
}

output "rds_address" {
  value = aws_db_instance.postgres.address
}

output "redis_address" {
  value = aws_elasticache_replication_group.redis.primary_endpoint_address
}

output "vector_sync_queue_url" {
  value = aws_sqs_queue.vector_sync.url
}

output "command_audit_table" {
  value = aws_dynamodb_table.command_audit.name
}

output "ssm_env_path" {
  description = "Every parameter under this path is one line of the replicas' .env."
  value       = "${local.env_path}/"
}

output "manual_parameters" {
  description = "Parameters created with REPLACE_ME that must be filled by hand once (the Docker Hub token is optional)."
  value = [
    aws_ssm_parameter.mongodb_uri.name,
    aws_ssm_parameter.dockerhub_token.name,
  ]
}
