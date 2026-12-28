#!/usr/bin/env bash
set -euo pipefail

BROKER="${KAFKA_BOOTSTRAP_SERVER:-localhost:9092}"
TOPICS=(
  commerce.order.created
  commerce.inventory.reserved
  commerce.inventory.rejected
  commerce.payment.succeeded
  commerce.payment.failed
  commerce.inventory.committed
  commerce.inventory.released
  commerce.inventory.commit.requested
  commerce.inventory.release.requested
  commerce.inventory.commit.failed
  commerce.inventory.release.failed
  commerce.order.created.DLT
  commerce.inventory.reserved.DLT
  commerce.inventory.rejected.DLT
  commerce.payment.succeeded.DLT
  commerce.payment.failed.DLT
  commerce.inventory.committed.DLT
  commerce.inventory.released.DLT
  commerce.inventory.commit.requested.DLT
  commerce.inventory.release.requested.DLT
  commerce.inventory.commit.failed.DLT
  commerce.inventory.release.failed.DLT
)

for topic in "${TOPICS[@]}"; do
  docker exec commerceflow-kafka kafka-topics.sh \
    --bootstrap-server "$BROKER" \
    --create --if-not-exists \
    --topic "$topic" \
    --partitions 3 \
    --replication-factor 1
done

echo "CommerceFlow Kafka topics are provisioned."
