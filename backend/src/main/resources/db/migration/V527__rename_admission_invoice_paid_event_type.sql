UPDATE event_publication
SET event_type = replace(event_type, 'com.red_escuela.backend.billing.events.AdmissionInvoicePaidEvent', 'com.red_escuela.backend.enrollment.events.AdmissionInvoicePaidEvent'),
    listener_id = replace(listener_id, 'com.red_escuela.backend.billing.events.AdmissionInvoicePaidEvent', 'com.red_escuela.backend.enrollment.events.AdmissionInvoicePaidEvent')
WHERE event_type = 'com.red_escuela.backend.billing.events.AdmissionInvoicePaidEvent'
   OR listener_id LIKE '%com.red_escuela.backend.billing.events.AdmissionInvoicePaidEvent%';

UPDATE event_publication_dead_letter
SET event_type = replace(event_type, 'com.red_escuela.backend.billing.events.AdmissionInvoicePaidEvent', 'com.red_escuela.backend.enrollment.events.AdmissionInvoicePaidEvent'),
    listener_id = replace(listener_id, 'com.red_escuela.backend.billing.events.AdmissionInvoicePaidEvent', 'com.red_escuela.backend.enrollment.events.AdmissionInvoicePaidEvent')
WHERE event_type = 'com.red_escuela.backend.billing.events.AdmissionInvoicePaidEvent'
   OR listener_id LIKE '%com.red_escuela.backend.billing.events.AdmissionInvoicePaidEvent%';

DO $$
BEGIN
  IF to_regclass('event_publication_archive') IS NOT NULL THEN
    UPDATE event_publication_archive
    SET event_type = replace(event_type, 'com.red_escuela.backend.billing.events.AdmissionInvoicePaidEvent', 'com.red_escuela.backend.enrollment.events.AdmissionInvoicePaidEvent'),
        listener_id = replace(listener_id, 'com.red_escuela.backend.billing.events.AdmissionInvoicePaidEvent', 'com.red_escuela.backend.enrollment.events.AdmissionInvoicePaidEvent')
    WHERE event_type = 'com.red_escuela.backend.billing.events.AdmissionInvoicePaidEvent'
       OR listener_id LIKE '%com.red_escuela.backend.billing.events.AdmissionInvoicePaidEvent%';
  END IF;
END
$$;
