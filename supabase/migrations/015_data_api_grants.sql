-- Supabase stops auto-granting Data API access to new public tables on 2026-10-30.
-- Prod tables already hold their grants, so this changes nothing live; it makes a
-- rebuild from migrations (new project, branch, db reset) reach the same access.
-- No anon grants: every client reads with a logged-in token and no policy targets anon.
-- Rule from here on: every migration that creates a public table grants it the same way.
grant select, insert, update, delete on
  public.officers,
  public.trips,
  public.visits,
  public.travel_legs,
  public.activities,
  public.leaves,
  public.bills,
  public.app_meta,
  public.reports,
  public.tms_errors,
  public.shared_suggestions
to authenticated, service_role;

-- rank_summary is a read-only view; 006 already grants authenticated.
grant select on public.rank_summary to service_role;
