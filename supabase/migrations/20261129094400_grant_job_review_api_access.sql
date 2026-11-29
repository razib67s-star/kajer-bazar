-- The job_reviews table already has participant-only INSERT RLS and public SELECT RLS.
-- Grant only the SQL privileges needed to reach those policies through PostgREST.
grant select on table public.job_reviews to anon, authenticated;
grant insert on table public.job_reviews to authenticated;
