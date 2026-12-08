-- Outsy existing-project repair: table privileges for the authenticated Android app.
-- Safe to run on the existing project. Does not drop tables or delete data.
grant usage on schema public to authenticated;
grant select, insert, update on table public.profiles to authenticated;
grant select on table public.categories, public.interests to authenticated;
grant select, insert, update on table public.activities to authenticated;
grant select, insert, delete on table public.activity_members to authenticated;
grant select, insert, update on table public.join_requests to authenticated;
grant select, insert, delete on table public.saved_activities to authenticated;
grant select, insert, update on table public.notifications to authenticated;
grant insert on table public.feedback to authenticated;
grant insert on table public.reports to authenticated;
