#!/usr/bin/env bash
set -e
awslocal s3 mb s3://interview-reference-bucket || true
awslocal sqs create-queue --queue-name interview-reference-notifications || true
