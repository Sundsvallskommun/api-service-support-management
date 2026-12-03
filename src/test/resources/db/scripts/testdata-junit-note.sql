-- Four notes on one errand, two of them created at the same moment, and one note on another errand of the same
-- namespace. The participants of note-1 are inserted out of their order.
INSERT INTO note(id, errand_id, municipality_id, namespace, role, party_id, subject, body, category, created, created_by, version)
VALUES ('note-1', 'ERRAND_ID-1', '2281', 'NAMESPACE.1', 'FIRST_LINE_SUPPORT', '11111111-1111-1111-1111-111111111111', 'subject-1', 'body-1', 'PHONE_CALL', '2026-01-01 10:00:00.000', 'joe01doe', 0),
       ('note-2', 'ERRAND_ID-1', '2281', 'NAMESPACE.1', 'CASEWORKER', '22222222-2222-2222-2222-222222222222', 'subject-2', 'body-2', 'MEETING', '2026-01-02 10:00:00.000', 'joe01doe', 0),
       ('note-3b', 'ERRAND_ID-1', '2281', 'NAMESPACE.1', 'FIRST_LINE_SUPPORT', '11111111-1111-1111-1111-111111111111', 'subject-3b', 'body-3b', null, '2026-01-03 10:00:00.000', 'joe01doe', 0),
       ('note-3a', 'ERRAND_ID-1', '2281', 'NAMESPACE.1', 'FIRST_LINE_SUPPORT', null, 'subject-3a', 'body-3a', 'PHONE_CALL', '2026-01-03 10:00:00.000', 'joe01doe', 0),
       ('note-other-errand', 'ERRAND_ID-2', '2281', 'NAMESPACE.1', 'FIRST_LINE_SUPPORT', '11111111-1111-1111-1111-111111111111', 'subject', 'body', 'PHONE_CALL', '2026-01-04 10:00:00.000', 'joe01doe', 0);

INSERT INTO note_participant(note_id, participant_order, name, organization_name, external_id_type, external_id, role)
VALUES ('note-1', 2, 'Third', null, null, null, null),
       ('note-1', 0, 'First', 'Miljökontoret', 'EMPLOYEE_ID', 'fir01st', 'Inspector'),
       ('note-1', 1, 'Second', null, null, null, null),
       ('note-other-errand', 0, 'Other', null, null, null, null);
