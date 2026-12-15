-- Apply once to existing installations created before Phase 6; preserves all audit data.
USE tolltrack;
ALTER TABLE audit_logs
  ADD KEY ix_audit_time (occurred_at),
  ADD KEY ix_audit_action_time (action, occurred_at);
