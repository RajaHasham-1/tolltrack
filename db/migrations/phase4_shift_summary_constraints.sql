-- Apply once to a database created from an earlier TollTrack schema.sql.
USE tolltrack;
ALTER TABLE shift_summaries
  ADD CONSTRAINT ck_shift_summary_discrepancy CHECK (discrepancy = physical_cash - expected_cash),
  ADD CONSTRAINT ck_shift_summary_status CHECK (
    (physical_cash = expected_cash AND reconciliation_status = 'MATCHED') OR
    (physical_cash <> expected_cash AND reconciliation_status = 'DISCREPANCY')
  );
