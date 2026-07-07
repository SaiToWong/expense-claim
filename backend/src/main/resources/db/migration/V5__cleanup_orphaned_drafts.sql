-- Remove orphaned draft claims and related records from prior E2E testing.

delete from claim_field_suggestion
where claim_id in (select id from claim where status = 'DRAFT');

delete from claim_analysis_task
where claim_id in (select id from claim where status = 'DRAFT');

delete from claim_analysis_run
where claim_id in (select id from claim where status = 'DRAFT');

delete from claim_attachment
where claim_id in (select id from claim where status = 'DRAFT');

delete from claim_action_log
where claim_id in (select id from claim where status = 'DRAFT');

delete from claim
where status = 'DRAFT';
