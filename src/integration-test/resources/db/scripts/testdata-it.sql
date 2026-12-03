INSERT INTO access_log (id, created, municipality_id, action, source, object_type, object_id, party_id, service_id, view, client_id, sent_by, sent_by_type, reference)
VALUES
    ('a5000000-0000-0000-0000-000000000005', '2026-12-01 08:00:00.000000', '2281', 'READ', 'ELDERLY_CARE_SOL', 'DECISION', '42', '81471222-5798-11e9-ae24-57fa13b361e1', NULL, NULL, 'caremanagement', 'joe01doe', 'adAccount', NULL),
    ('a1000000-0000-0000-0000-000000000001', '2026-12-01 09:00:00.000000', '2281', 'READ', 'FAMILY_CARE', 'DECISION', '42', '81471222-5798-11e9-ae24-57fa13b361e1', '7', NULL, 'caremanagement', 'joe01doe', 'adAccount', 'ERRAND-42'),
    ('a2000000-0000-0000-0000-000000000002', '2026-12-01 10:00:00.000000', '2281', 'UPDATE', 'FAMILY_CARE', 'DECISION', '42', NULL, NULL, NULL, 'caremanagement', 'ann02doe', 'adAccount', 'ERRAND-43'),
    ('a3000000-0000-0000-0000-000000000003', '2026-12-01 11:00:00.000000', '2281', 'READ', 'FAMILY_CARE', 'SERVICE', '7', NULL, '7', 'DECISION_PROPOSAL', 'other-system', 'JOE01DOE', 'adAccount', 'ERRAND-42'),
    ('a4000000-0000-0000-0000-000000000004', '2026-12-01 12:00:00.000000', '2262', 'READ', 'FAMILY_CARE', 'DECISION', '42', NULL, NULL, NULL, 'caremanagement', 'joe01doe', 'adAccount', 'ERRAND-42');
