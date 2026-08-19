# Supabase backend archive

Read-only reference snapshot of the Supabase project ("Breadcrumbs", ref
`mxuclimdytdtynwyrqgf`) that backs this app. Not meant to run or deploy —
just here so the backend schema/logic is preserved on GitHub alongside the
Android client code, in case the Supabase project is ever lost or changed.

## Contents

- `database.types.ts` — generated TypeScript types for the full Postgres
  schema (tables, columns, relationships, and function signatures), pulled
  via `supabase gen types typescript --project-id mxuclimdytdtynwyrqgf`.
- `supabase/config.toml` — local Supabase CLI config, linked to the project.

App tables: `users`, `trips`, `trip_members`, `trip_stops`, `trip_photos`,
`friends`. Custom Postgres functions referenced by the app's RLS/authorization
logic (signatures only, not full SQL bodies): `is_trip_creator`,
`is_trip_member`, `can_read_trip`, `are_friends`, `sync_user_countries_visited`,
`update_trip_photo_metadata`, `get_trip_map_edges`, `get_trip_map_nodes`,
`get_trip_stop_segments`, `get_visible_map_edges`, `get_visible_map_nodes`,
`get_visible_stop_assignments`.

## Known gaps

- No table/row data — schema only.
- No full SQL for the custom functions above, or for any RLS policies/
  triggers — the CLI's `db pull`/`db dump` need a direct Postgres
  connection, which wasn't available. Only function *signatures* are
  captured, via the generated types.
- No Edge Functions folder — the project has none deployed as of this
  snapshot (confirmed via `supabase functions list`).

To get the full SQL later, run `supabase db pull` from this directory with
network access to the DB pooler, or `supabase db dump`.
