-- Run once on an existing database after adding RefundStatus.PROCESSING.
-- Hibernate (ddl-auto=update) created a CHECK constraint listing the old enum values
-- and never updates it, so inserting 'PROCESSING' would fail without this.
ALTER TABLE refunds DROP CONSTRAINT IF EXISTS refunds_status_check;
ALTER TABLE refunds ADD CONSTRAINT refunds_status_check
    CHECK (status IN ('COMPLETED', 'REJECTED', 'PENDING', 'PROCESSING'));
