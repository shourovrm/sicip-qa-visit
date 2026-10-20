-- anon = holder of the publishable key, which ships inside the APK and the web page.
-- No client reads tables before login, so anon needs no table access; RLS was the
-- only barrier, this adds a second one if a future table forgets its policies.
revoke all on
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
  public.shared_suggestions,
  public.rank_summary
from anon;

-- stop tables created later by postgres from picking up anon access automatically
alter default privileges for role postgres in schema public revoke all on tables from anon;
