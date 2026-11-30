-- Allow authenticated workers to submit and read their own verification requests.
-- Row-level security policies restrict workers to their own rows and admins to review/update requests.
grant select, insert, update on public.worker_verification_requests to authenticated;
