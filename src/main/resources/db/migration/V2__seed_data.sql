INSERT INTO users (id, full_name, email, password_hash, role, enabled, created_at) VALUES
    ('8f2b1c4e-1a3d-4f5b-9c7e-0d1a2b3c4d5e',
     'Carolina Mesa',
     'comercial@fya.com',
     '$2a$10$2lHth0R8LQfYHfbOTbInYuXPNibOyMbHeiLpqoPSmRQ2f6Rz03rTa',
     'COMMERCIAL', TRUE, NOW()),
    ('1c9d8e7f-6a5b-4c3d-2e1f-0a9b8c7d6e5f',
     'Direccion de Innovacion',
     'admin@fya.com',
     '$2a$10$FJsbzNx3YtOepWYPf5wrkui.QR9BkDr95wHkTrCPCVq8DkRYL7.bS',
     'ADMIN', TRUE, NOW());

INSERT INTO credits (
    id, client_name, client_document, amount, interest_rate, term_months,
    commercial_name, status, notification_status, created_at
) VALUES
    ('a1000000-0000-4000-8000-000000000001', 'Pepito Perez',      '1010200300',  7800000.00, 2.00, 10, 'Carolina Mesa',    'ACTIVE',  'SENT', NOW() - INTERVAL '1 day'),
    ('a1000000-0000-4000-8000-000000000002', 'Maria Perez',       '1010208219', 12500000.00, 2.00,  5, 'Andres Quintero',  'ACTIVE',  'SENT', NOW() - INTERVAL '2 day'),
    ('a1000000-0000-4000-8000-000000000003', 'Antonio Rodriguez', '1010216138', 10312673.00, 2.00,  5, 'Laura Beltran',    'ACTIVE',  'SENT', NOW() - INTERVAL '3 day'),
    ('a1000000-0000-4000-8000-000000000004', 'Giselle Lopez',     '1010224057',  8628510.00, 2.00, 12, 'Julian Ospina',    'ACTIVE',  'SENT', NOW() - INTERVAL '4 day'),
    ('a1000000-0000-4000-8000-000000000005', 'Martha Perez',      '1010231976',  5889085.00, 2.00, 24, 'Carolina Mesa',    'ACTIVE',  'SENT', NOW() - INTERVAL '5 day'),
    ('a1000000-0000-4000-8000-000000000006', 'Isaac Llanos',      '1010239895', 14793565.00, 2.00, 48, 'Andres Quintero',  'PENDING', 'SENT', NOW() - INTERVAL '6 day'),
    ('a1000000-0000-4000-8000-000000000007', 'Teresa Gutierrez',  '1010247814',  8072348.00, 2.00, 50, 'Laura Beltran',    'ACTIVE',  'SENT', NOW() - INTERVAL '7 day'),
    ('a1000000-0000-4000-8000-000000000008', 'Isabel Llanos',     '1010255733',  5143860.00, 2.00, 60, 'Julian Ospina',    'ACTIVE',  'SENT', NOW() - INTERVAL '8 day'),
    ('a1000000-0000-4000-8000-000000000009', 'Paola Tao',         '1010263652', 12881963.00, 2.00, 24, 'Carolina Mesa',    'ACTIVE',  'SENT', NOW() - INTERVAL '9 day'),
    ('a1000000-0000-4000-8000-000000000010', 'Wendy Moscoso',     '1010271571', 13484682.00, 2.00, 40, 'Andres Quintero',  'ACTIVE',  'SENT', NOW() - INTERVAL '10 day');
