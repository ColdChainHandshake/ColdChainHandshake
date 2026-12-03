-- Phase 6 branch review: location retention (0005) counted a trip as ended only at ACCEPTED or REPLACEMENT_REQUESTED.
-- A receiver who records FAIL or UNKNOWN at delivery takes custody of a QUARANTINED shipment, which never becomes
-- ACCEPTED, so its route stayed readable by the sender for ever and was never purged. The trip has ended when the
-- shipment is finished, or when the latest custody move is to a member with the receiver role. A shipment
-- quarantined on the road, with a courier holding it, still counts as on the move (Gate 5 review S6).
--
-- The function keeps its name, arguments and grants (none to any client role), so nothing else changes.

create or replace function private.trip_ended_at(p_shipment_id text) returns timestamptz
language sql stable set search_path = '' as $$
  with latest as (
    select e.to_user, e.server_time
    from public.custody_events e
    where e.shipment_id = p_shipment_id
    order by e.leg desc
    limit 1
  )
  select case
    when s.status in ('ACCEPTED', 'REPLACEMENT_REQUESTED') then (select l.server_time from latest l)
    when exists (
      select 1 from latest l
      join public.shipment_members m
        on m.shipment_id = p_shipment_id and m.user_id = l.to_user and m.role = 'receiver'
    ) then (select l.server_time from latest l)
  end
  from public.shipments s
  where s.id = p_shipment_id
$$;
