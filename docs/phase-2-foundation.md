# Phase 2 — Backend Foundation and Local Infrastructure

The repository is a Maven multi-module project. Shared build configuration belongs in the root parent POM. Each independently deployable service has its own application entry point and configuration.

Local development infrastructure includes PostgreSQL and Kafka. PostgreSQL creates one database per business service. Persistent volumes retain local data across container restarts.

The service-specific configuration uses environment variables for credentials. `.env.example` contains development placeholders only; never commit real credentials.
