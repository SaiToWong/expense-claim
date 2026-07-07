alter table claim add column if not exists approved_snapshot_json text;
alter table claim add column if not exists voucher_json text;
alter table claim add column if not exists return_comment text;
alter table claim add column if not exists approved_at timestamp with time zone;
alter table claim add column if not exists completed_at timestamp with time zone;
alter table claim add column if not exists approved_by varchar(100);
alter table claim add column if not exists completed_by varchar(100);
