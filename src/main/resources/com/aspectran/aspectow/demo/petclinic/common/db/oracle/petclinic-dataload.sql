INSERT INTO vets VALUES (BASE_ENTITY_ID_SEQ.nextval, 'James', 'Carter');
INSERT INTO vets VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Helen', 'Leary');
INSERT INTO vets VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Linda', 'Douglas');
INSERT INTO vets VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Rafael', 'Ortega');
INSERT INTO vets VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Henry', 'Stevens');
INSERT INTO vets VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Sharon', 'Jenkins');

INSERT INTO specialties VALUES (BASE_ENTITY_ID_SEQ.nextval, 'radiology');
INSERT INTO specialties VALUES (BASE_ENTITY_ID_SEQ.nextval, 'surgery');
INSERT INTO specialties VALUES (BASE_ENTITY_ID_SEQ.nextval, 'dentistry');

INSERT INTO vet_specialties VALUES (
    (SELECT id FROM vets WHERE first_name = 'Helen' AND last_name = 'Leary'),
    (SELECT id FROM specialties WHERE name = 'radiology')
);
INSERT INTO vet_specialties VALUES (
    (SELECT id FROM vets WHERE first_name = 'Linda' AND last_name = 'Douglas'),
    (SELECT id FROM specialties WHERE name = 'surgery')
);
INSERT INTO vet_specialties VALUES (
    (SELECT id FROM vets WHERE first_name = 'Linda' AND last_name = 'Douglas'),
    (SELECT id FROM specialties WHERE name = 'dentistry')
);
INSERT INTO vet_specialties VALUES (
    (SELECT id FROM vets WHERE first_name = 'Rafael' AND last_name = 'Ortega'),
    (SELECT id FROM specialties WHERE name = 'surgery')
);
INSERT INTO vet_specialties VALUES (
    (SELECT id FROM vets WHERE first_name = 'Henry' AND last_name = 'Stevens'),
    (SELECT id FROM specialties WHERE name = 'radiology')
);

INSERT INTO types VALUES (BASE_ENTITY_ID_SEQ.nextval, 'cat');
INSERT INTO types VALUES (BASE_ENTITY_ID_SEQ.nextval, 'dog');
INSERT INTO types VALUES (BASE_ENTITY_ID_SEQ.nextval, 'lizard');
INSERT INTO types VALUES (BASE_ENTITY_ID_SEQ.nextval, 'snake');
INSERT INTO types VALUES (BASE_ENTITY_ID_SEQ.nextval, 'bird');
INSERT INTO types VALUES (BASE_ENTITY_ID_SEQ.nextval, 'hamster');

INSERT INTO owners (id, first_name, last_name, address, city, telephone, email) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'George', 'Franklin', '110 W. Liberty St.', 'Madison', '6085551023', 'george.franklin@example.com');
INSERT INTO owners (id, first_name, last_name, address, city, telephone, email) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Betty', 'Davis', '638 Cardinal Ave.', 'Sun Prairie', '6085551749', 'betty.davis@example.com');
INSERT INTO owners (id, first_name, last_name, address, city, telephone, email) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Eduardo', 'Rodriquez', '2693 Commerce St.', 'McFarland', '6085558763', 'eduardo.rodriquez@example.com');
INSERT INTO owners (id, first_name, last_name, address, city, telephone, email) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Harold', 'Davis', '563 Friendly St.', 'Windsor', '6085553198', 'harold.davis@example.com');
INSERT INTO owners (id, first_name, last_name, address, city, telephone, email) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Peter', 'McTavish', '2387 S. Fair Way', 'Madison', '6085552765', 'peter.mctavish@example.com');
INSERT INTO owners (id, first_name, last_name, address, city, telephone, email) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Jean', 'Coleman', '105 N. Lake St.', 'Monona', '6085552654', 'jean.coleman@example.com');
INSERT INTO owners (id, first_name, last_name, address, city, telephone, email) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Jeff', 'Black', '1450 Oak Blvd.', 'Monona', '6085555387', 'jeff.black@example.com');
INSERT INTO owners (id, first_name, last_name, address, city, telephone, email) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Maria', 'Escobito', '345 Maple St.', 'Madison', '6085557683', 'maria.escobito@example.com');
INSERT INTO owners (id, first_name, last_name, address, city, telephone, email) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'David', 'Schroeder', '2749 Blackhawk Trail', 'Madison', '6085559435', 'david.schroeder@example.com');
INSERT INTO owners (id, first_name, last_name, address, city, telephone, email) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Carlos', 'Estaban', '2335 Independence La.', 'Waunakee', '6085555487', 'carlos.estaban@example.com');

INSERT INTO pets (id, name, birth_date, type_id, owner_id, breed, gender, neutered, microchip_no, weight_kg, allergies) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Leo', TO_DATE('2010-09-07', 'YYYY-MM-DD'), (SELECT id FROM types WHERE name = 'cat'), (SELECT id FROM owners WHERE first_name = 'George' AND last_name = 'Franklin'), 'Domestic Shorthair', 'MALE', 1, 'MC-2010-1001', 4.85, NULL);
INSERT INTO pets (id, name, birth_date, type_id, owner_id, breed, gender, neutered, microchip_no, weight_kg, allergies) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Basil', TO_DATE('2012-08-06', 'YYYY-MM-DD'), (SELECT id FROM types WHERE name = 'bird'), (SELECT id FROM owners WHERE first_name = 'Betty' AND last_name = 'Davis'), 'Cockatiel', 'MALE', 0, NULL, 0.11, NULL);
INSERT INTO pets (id, name, birth_date, type_id, owner_id, breed, gender, neutered, microchip_no, weight_kg, allergies) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Rosy', TO_DATE('2011-04-17', 'YYYY-MM-DD'), (SELECT id FROM types WHERE name = 'dog'), (SELECT id FROM owners WHERE first_name = 'Eduardo' AND last_name = 'Rodriquez'), 'Beagle', 'FEMALE', 1, 'MC-2011-2001', 11.40, 'Chicken protein');
INSERT INTO pets (id, name, birth_date, type_id, owner_id, breed, gender, neutered, microchip_no, weight_kg, allergies) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Jewel', TO_DATE('2010-03-07', 'YYYY-MM-DD'), (SELECT id FROM types WHERE name = 'dog'), (SELECT id FROM owners WHERE first_name = 'Eduardo' AND last_name = 'Rodriquez'), 'Cocker Spaniel', 'FEMALE', 1, 'MC-2010-2002', 12.60, NULL);
INSERT INTO pets (id, name, birth_date, type_id, owner_id, breed, gender, neutered, microchip_no, weight_kg, allergies) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Iggy', TO_DATE('2010-11-30', 'YYYY-MM-DD'), (SELECT id FROM types WHERE name = 'lizard'), (SELECT id FROM owners WHERE first_name = 'Harold' AND last_name = 'Davis'), 'Green Iguana', 'MALE', 0, NULL, 1.35, NULL);
INSERT INTO pets (id, name, birth_date, type_id, owner_id, breed, gender, neutered, microchip_no, weight_kg, allergies) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'George', TO_DATE('2010-01-20', 'YYYY-MM-DD'), (SELECT id FROM types WHERE name = 'snake'), (SELECT id FROM owners WHERE first_name = 'Peter' AND last_name = 'McTavish'), 'Corn Snake', 'MALE', 0, NULL, 0.72, NULL);
INSERT INTO pets (id, name, birth_date, type_id, owner_id, breed, gender, neutered, microchip_no, weight_kg, allergies) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Samantha', TO_DATE('2012-09-04', 'YYYY-MM-DD'), (SELECT id FROM types WHERE name = 'cat'), (SELECT id FROM owners WHERE first_name = 'Jean' AND last_name = 'Coleman'), 'Russian Blue', 'FEMALE', 1, 'MC-2012-3001', 4.10, 'Penicillin');
INSERT INTO pets (id, name, birth_date, type_id, owner_id, breed, gender, neutered, microchip_no, weight_kg, allergies) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Max', TO_DATE('2012-09-04', 'YYYY-MM-DD'), (SELECT id FROM types WHERE name = 'cat'), (SELECT id FROM owners WHERE first_name = 'Jean' AND last_name = 'Coleman'), 'British Shorthair', 'MALE', 1, 'MC-2012-3002', 5.30, NULL);
INSERT INTO pets (id, name, birth_date, type_id, owner_id, breed, gender, neutered, microchip_no, weight_kg, allergies) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Lucky', TO_DATE('2011-08-06', 'YYYY-MM-DD'), (SELECT id FROM types WHERE name = 'bird'), (SELECT id FROM owners WHERE first_name = 'Jeff' AND last_name = 'Black'), 'Budgerigar', 'UNKNOWN', 0, NULL, 0.04, NULL);
INSERT INTO pets (id, name, birth_date, type_id, owner_id, breed, gender, neutered, microchip_no, weight_kg, allergies) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Mulligan', TO_DATE('2007-02-24', 'YYYY-MM-DD'), (SELECT id FROM types WHERE name = 'dog'), (SELECT id FROM owners WHERE first_name = 'Maria' AND last_name = 'Escobito'), 'Golden Retriever', 'MALE', 1, 'MC-2007-4001', 29.50, 'Beef');
INSERT INTO pets (id, name, birth_date, type_id, owner_id, breed, gender, neutered, microchip_no, weight_kg, allergies) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Freddy', TO_DATE('2010-03-09', 'YYYY-MM-DD'), (SELECT id FROM types WHERE name = 'bird'), (SELECT id FROM owners WHERE first_name = 'David' AND last_name = 'Schroeder'), 'African Grey', 'MALE', 0, NULL, 0.45, NULL);
INSERT INTO pets (id, name, birth_date, type_id, owner_id, breed, gender, neutered, microchip_no, weight_kg, allergies) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Lucky', TO_DATE('2010-06-24', 'YYYY-MM-DD'), (SELECT id FROM types WHERE name = 'dog'), (SELECT id FROM owners WHERE first_name = 'David' AND last_name = 'Schroeder'), 'Border Collie', 'FEMALE', 1, 'MC-2010-5001', 18.20, NULL);
INSERT INTO pets (id, name, birth_date, type_id, owner_id, breed, gender, neutered, microchip_no, weight_kg, allergies) VALUES (BASE_ENTITY_ID_SEQ.nextval, 'Sly', TO_DATE('2012-06-08', 'YYYY-MM-DD'), (SELECT id FROM types WHERE name = 'cat'), (SELECT id FROM owners WHERE first_name = 'Carlos' AND last_name = 'Estaban'), 'Siamese', 'MALE', 1, 'MC-2012-6001', 3.90, NULL);

INSERT INTO medical_services VALUES (BASE_ENTITY_ID_SEQ.nextval, 'CONS-GEN', 'General Consultation', 'CONSULTATION', NULL, 35.00, 20, NULL, 'Routine physical examination and general veterinary consultation.', 1);
INSERT INTO medical_services VALUES (BASE_ENTITY_ID_SEQ.nextval, 'CONS-FOLL', 'Follow-up Consultation', 'CONSULTATION', NULL, 20.00, 15, NULL, 'Post-treatment checkup and recovery progress evaluation.', 1);
INSERT INTO medical_services VALUES (BASE_ENTITY_ID_SEQ.nextval, 'CONS-EMER', 'Emergency Triage & Care', 'CONSULTATION', NULL, 75.00, 30, NULL, 'Urgent assessment and stabilization for acute symptoms or trauma.', 1);
INSERT INTO medical_services VALUES (BASE_ENTITY_ID_SEQ.nextval, 'VAC-RAB', 'Rabies Vaccination', 'VACCINATION', NULL, 30.00, 15, 365, 'Core annual rabies immunization with certificate issuance.', 1);
INSERT INTO medical_services VALUES (BASE_ENTITY_ID_SEQ.nextval, 'VAC-DHPPL', 'Canine DHPPL Core Vaccine', 'VACCINATION', NULL, 45.00, 15, 365, 'Protection against distemper, hepatitis, parvovirus, parainfluenza, and leptospirosis.', 1);
INSERT INTO medical_services VALUES (BASE_ENTITY_ID_SEQ.nextval, 'VAC-FVRCP', 'Feline FVRCP Core Vaccine', 'VACCINATION', NULL, 42.00, 15, 365, 'Core feline vaccination against rhinotracheitis, calicivirus, and panleukopenia.', 1);
INSERT INTO medical_services VALUES (BASE_ENTITY_ID_SEQ.nextval, 'VAC-HEART', 'Heartworm Prevention', 'VACCINATION', NULL, 38.00, 15, 30, 'Monthly heartworm and internal parasite preventive treatment.', 1);
INSERT INTO medical_services VALUES (BASE_ENTITY_ID_SEQ.nextval, 'DIAG-CBC', 'Complete Blood Count (CBC)', 'DIAGNOSTIC', NULL, 55.00, 20, NULL, 'Comprehensive hematology panel evaluating blood cells and platelets.', 1);
INSERT INTO medical_services VALUES (BASE_ENTITY_ID_SEQ.nextval, 'DIAG-XRAY', 'Digital Radiography (X-Ray)', 'DIAGNOSTIC', (SELECT id FROM specialties WHERE name = 'radiology'), 110.00, 30, NULL, 'High-resolution digital X-ray imaging with radiologist interpretation.', 1);
INSERT INTO medical_services VALUES (BASE_ENTITY_ID_SEQ.nextval, 'DIAG-US', 'Abdominal Ultrasound', 'DIAGNOSTIC', (SELECT id FROM specialties WHERE name = 'radiology'), 145.00, 40, NULL, 'Non-invasive diagnostic ultrasound examination of abdominal organs.', 1);
INSERT INTO medical_services VALUES (BASE_ENTITY_ID_SEQ.nextval, 'DENT-SCAL', 'Ultrasonic Dental Scaling', 'DENTAL', (SELECT id FROM specialties WHERE name = 'dentistry'), 180.00, 60, NULL, 'Full periodontal cleaning, scaling, and polishing under monitored anesthesia.', 1);
INSERT INTO medical_services VALUES (BASE_ENTITY_ID_SEQ.nextval, 'DENT-EXTR', 'Simple Tooth Extraction', 'DENTAL', (SELECT id FROM specialties WHERE name = 'dentistry'), 95.00, 30, NULL, 'Targeted extraction of fractured or diseased teeth with local nerve block.', 1);
INSERT INTO medical_services VALUES (BASE_ENTITY_ID_SEQ.nextval, 'SURG-NEUT', 'Spay / Neuter Surgery', 'SURGERY', (SELECT id FROM specialties WHERE name = 'surgery'), 240.00, 90, NULL, 'Elective sterilization surgery including pre-op exam and pain management.', 1);
INSERT INTO medical_services VALUES (BASE_ENTITY_ID_SEQ.nextval, 'SURG-SOFT', 'Minor Soft Tissue Surgery', 'SURGERY', (SELECT id FROM specialties WHERE name = 'surgery'), 320.00, 90, NULL, 'Lump removal, wound repair, or minor soft tissue surgical procedure.', 1);
INSERT INTO medical_services VALUES (BASE_ENTITY_ID_SEQ.nextval, 'MED-PRESC', 'Prescription Medication Pack', 'MEDICATION', NULL, 25.00, 10, NULL, 'Dispensed 7-day oral medication course with dosage instructions.', 1);

INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'James' AND last_name = 'Carter'), 1, '09:00', '18:00', '12:00', '13:00', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'James' AND last_name = 'Carter'), 2, '09:00', '18:00', '12:00', '13:00', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'James' AND last_name = 'Carter'), 3, '09:00', '18:00', '12:00', '13:00', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'James' AND last_name = 'Carter'), 4, '09:00', '18:00', '12:00', '13:00', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'James' AND last_name = 'Carter'), 5, '09:00', '18:00', '12:00', '13:00', 30, 1);

INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Helen' AND last_name = 'Leary'), 1, '09:00', '17:00', '12:30', '13:30', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Helen' AND last_name = 'Leary'), 2, '09:00', '17:00', '12:30', '13:30', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Helen' AND last_name = 'Leary'), 4, '09:00', '17:00', '12:30', '13:30', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Helen' AND last_name = 'Leary'), 5, '09:00', '17:00', '12:30', '13:30', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Helen' AND last_name = 'Leary'), 6, '09:00', '14:00', NULL, NULL, 30, 1);

INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Linda' AND last_name = 'Douglas'), 1, '09:30', '18:30', '13:00', '14:00', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Linda' AND last_name = 'Douglas'), 2, '09:30', '18:30', '13:00', '14:00', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Linda' AND last_name = 'Douglas'), 3, '09:30', '18:30', '13:00', '14:00', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Linda' AND last_name = 'Douglas'), 4, '09:30', '18:30', '13:00', '14:00', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Linda' AND last_name = 'Douglas'), 5, '09:30', '18:30', '13:00', '14:00', 30, 1);

INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Rafael' AND last_name = 'Ortega'), 2, '09:00', '18:00', '12:00', '13:00', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Rafael' AND last_name = 'Ortega'), 3, '09:00', '18:00', '12:00', '13:00', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Rafael' AND last_name = 'Ortega'), 4, '09:00', '18:00', '12:00', '13:00', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Rafael' AND last_name = 'Ortega'), 5, '09:00', '18:00', '12:00', '13:00', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Rafael' AND last_name = 'Ortega'), 6, '09:00', '15:00', NULL, NULL, 30, 1);

INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Henry' AND last_name = 'Stevens'), 1, '10:00', '18:00', '13:00', '14:00', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Henry' AND last_name = 'Stevens'), 3, '10:00', '18:00', '13:00', '14:00', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Henry' AND last_name = 'Stevens'), 5, '10:00', '18:00', '13:00', '14:00', 30, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Henry' AND last_name = 'Stevens'), 6, '09:00', '14:00', NULL, NULL, 30, 1);

INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Sharon' AND last_name = 'Jenkins'), 1, '09:00', '17:00', '12:00', '13:00', 20, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Sharon' AND last_name = 'Jenkins'), 2, '09:00', '17:00', '12:00', '13:00', 20, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Sharon' AND last_name = 'Jenkins'), 3, '09:00', '17:00', '12:00', '13:00', 20, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Sharon' AND last_name = 'Jenkins'), 4, '09:00', '17:00', '12:00', '13:00', 20, 1);
INSERT INTO vet_schedules VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM vets WHERE first_name = 'Sharon' AND last_name = 'Jenkins'), 5, '09:00', '17:00', '12:00', '13:00', 20, 1);

INSERT INTO clinic_users (id, username, password_hash, display_name, email, role, owner_id, vet_id, enabled, created_at, last_login_at)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'george', 'pbkdf2$10000$706574636c696e69632d64656d6f2d73$eb420181f4bbef1696e1a05f08926c516252ba55a3e19c72919c334d940e772e', 'George Franklin', 'george.franklin@example.com', 'OWNER', (SELECT id FROM owners WHERE first_name = 'George' AND last_name = 'Franklin'), NULL, 1, CURRENT_TIMESTAMP, NULL);
INSERT INTO clinic_users (id, username, password_hash, display_name, email, role, owner_id, vet_id, enabled, created_at, last_login_at)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'betty', 'pbkdf2$10000$706574636c696e69632d64656d6f2d73$eb420181f4bbef1696e1a05f08926c516252ba55a3e19c72919c334d940e772e', 'Betty Davis', 'betty.davis@example.com', 'OWNER', (SELECT id FROM owners WHERE first_name = 'Betty' AND last_name = 'Davis'), NULL, 1, CURRENT_TIMESTAMP, NULL);
INSERT INTO clinic_users (id, username, password_hash, display_name, email, role, owner_id, vet_id, enabled, created_at, last_login_at)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'jean', 'pbkdf2$10000$706574636c696e69632d64656d6f2d73$eb420181f4bbef1696e1a05f08926c516252ba55a3e19c72919c334d940e772e', 'Jean Coleman', 'jean.coleman@example.com', 'OWNER', (SELECT id FROM owners WHERE first_name = 'Jean' AND last_name = 'Coleman'), NULL, 1, CURRENT_TIMESTAMP, NULL);
INSERT INTO clinic_users (id, username, password_hash, display_name, email, role, owner_id, vet_id, enabled, created_at, last_login_at)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'james', 'pbkdf2$10000$706574636c696e69632d64656d6f2d73$eb420181f4bbef1696e1a05f08926c516252ba55a3e19c72919c334d940e772e', 'Dr. James Carter', 'james.carter@petclinic.example.com', 'VET', NULL, (SELECT id FROM vets WHERE first_name = 'James' AND last_name = 'Carter'), 1, CURRENT_TIMESTAMP, NULL);
INSERT INTO clinic_users (id, username, password_hash, display_name, email, role, owner_id, vet_id, enabled, created_at, last_login_at)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'helen', 'pbkdf2$10000$706574636c696e69632d64656d6f2d73$eb420181f4bbef1696e1a05f08926c516252ba55a3e19c72919c334d940e772e', 'Dr. Helen Leary', 'helen.leary@petclinic.example.com', 'VET', NULL, (SELECT id FROM vets WHERE first_name = 'Helen' AND last_name = 'Leary'), 1, CURRENT_TIMESTAMP, NULL);
INSERT INTO clinic_users (id, username, password_hash, display_name, email, role, owner_id, vet_id, enabled, created_at, last_login_at)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'linda', 'pbkdf2$10000$706574636c696e69632d64656d6f2d73$eb420181f4bbef1696e1a05f08926c516252ba55a3e19c72919c334d940e772e', 'Dr. Linda Douglas', 'linda.douglas@petclinic.example.com', 'VET', NULL, (SELECT id FROM vets WHERE first_name = 'Linda' AND last_name = 'Douglas'), 1, CURRENT_TIMESTAMP, NULL);
INSERT INTO clinic_users (id, username, password_hash, display_name, email, role, owner_id, vet_id, enabled, created_at, last_login_at)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'admin', 'pbkdf2$10000$706574636c696e69632d64656d6f2d73$eb420181f4bbef1696e1a05f08926c516252ba55a3e19c72919c334d940e772e', 'Clinic Manager', 'admin@petclinic.example.com', 'ADMIN', NULL, NULL, 1, CURRENT_TIMESTAMP, NULL);

INSERT INTO vaccinations (id, pet_id, visit_id, service_id, vet_id, vaccine_name, administered_date, next_due_date, lot_number, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM pets WHERE name = 'Leo'), NULL, (SELECT id FROM medical_services WHERE code = 'VAC-RAB'), (SELECT id FROM vets WHERE first_name = 'James' AND last_name = 'Carter'), 'Rabies Vaccination', TRUNC(SYSDATE) - 345, TRUNC(SYSDATE) + 20, 'RAB-2026-A1', 'Annual rabies booster due soon.');
INSERT INTO vaccinations (id, pet_id, visit_id, service_id, vet_id, vaccine_name, administered_date, next_due_date, lot_number, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM pets WHERE name = 'Leo'), NULL, (SELECT id FROM medical_services WHERE code = 'VAC-FVRCP'), (SELECT id FROM vets WHERE first_name = 'James' AND last_name = 'Carter'), 'Feline FVRCP Core Vaccine', TRUNC(SYSDATE) - 120, TRUNC(SYSDATE) + 245, 'FVR-2026-B3', 'Tolerated well without adverse reaction.');
INSERT INTO vaccinations (id, pet_id, visit_id, service_id, vet_id, vaccine_name, administered_date, next_due_date, lot_number, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM pets WHERE name = 'Samantha'), NULL, (SELECT id FROM medical_services WHERE code = 'VAC-RAB'), (SELECT id FROM vets WHERE first_name = 'Helen' AND last_name = 'Leary'), 'Rabies Vaccination', TRUNC(SYSDATE) - 380, TRUNC(SYSDATE) - 15, 'RAB-2025-C9', 'Annual booster overdue.');
INSERT INTO vaccinations (id, pet_id, visit_id, service_id, vet_id, vaccine_name, administered_date, next_due_date, lot_number, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM pets WHERE name = 'Max'), NULL, (SELECT id FROM medical_services WHERE code = 'VAC-FVRCP'), (SELECT id FROM vets WHERE first_name = 'Helen' AND last_name = 'Leary'), 'Feline FVRCP Core Vaccine', TRUNC(SYSDATE) - 60, TRUNC(SYSDATE) + 305, 'FVR-2026-D2', 'Up to date.');
INSERT INTO vaccinations (id, pet_id, visit_id, service_id, vet_id, vaccine_name, administered_date, next_due_date, lot_number, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM pets WHERE name = 'Rosy'), NULL, (SELECT id FROM medical_services WHERE code = 'VAC-DHPPL'), (SELECT id FROM vets WHERE first_name = 'Linda' AND last_name = 'Douglas'), 'Canine DHPPL Core Vaccine', TRUNC(SYSDATE) - 350, TRUNC(SYSDATE) + 15, 'DHP-2026-E4', 'Reminder scheduled for annual booster.');
INSERT INTO vaccinations (id, pet_id, visit_id, service_id, vet_id, vaccine_name, administered_date, next_due_date, lot_number, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM pets WHERE name = 'Rosy'), NULL, (SELECT id FROM medical_services WHERE code = 'VAC-HEART'), (SELECT id FROM vets WHERE first_name = 'Linda' AND last_name = 'Douglas'), 'Heartworm Prevention', TRUNC(SYSDATE) - 22, TRUNC(SYSDATE) + 8, 'HRT-2026-F1', 'Monthly chewable dose.');

INSERT INTO appointments (id, appointment_no, owner_id, pet_id, vet_id, service_id, appointment_date, appointment_time, status, reason, urgent, notes, active_slot_key, version, created_at, updated_at)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'APT-SEED-0001',
        (SELECT id FROM owners WHERE first_name = 'George' AND last_name = 'Franklin'),
        (SELECT id FROM pets WHERE name = 'Leo'),
        (SELECT id FROM vets WHERE first_name = 'James' AND last_name = 'Carter'),
        (SELECT id FROM medical_services WHERE code = 'CONS-GEN'),
        TRUNC(SYSDATE) - 3, '10:00', 'COMPLETED', 'Routine wellness check and coat inspection.', 0, 'Completed without issues.', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO appointments (id, appointment_no, owner_id, pet_id, vet_id, service_id, appointment_date, appointment_time, status, reason, urgent, notes, active_slot_key, version, created_at, updated_at)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'APT-SEED-0002',
        (SELECT id FROM owners WHERE first_name = 'Eduardo' AND last_name = 'Rodriquez'),
        (SELECT id FROM pets WHERE name = 'Jewel'),
        (SELECT id FROM vets WHERE first_name = 'Rafael' AND last_name = 'Ortega'),
        (SELECT id FROM medical_services WHERE code = 'CONS-FOLL'),
        TRUNC(SYSDATE) - 1, '15:00', 'COMPLETED', 'Post-checkup follow-up visit.', 0, 'Recovering smoothly.', NULL, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO appointments (id, appointment_no, owner_id, pet_id, vet_id, service_id, appointment_date, appointment_time, status, reason, urgent, notes, active_slot_key, version, created_at, updated_at)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'APT-SEED-0003',
        (SELECT id FROM owners WHERE first_name = 'George' AND last_name = 'Franklin'),
        (SELECT id FROM pets WHERE name = 'Leo'),
        (SELECT id FROM vets WHERE first_name = 'James' AND last_name = 'Carter'),
        (SELECT id FROM medical_services WHERE code = 'VAC-RAB'),
        TRUNC(SYSDATE), '09:30', 'CHECKED_IN', 'Annual rabies booster vaccination due soon.', 0, 'Checked in at front desk.',
        (SELECT id FROM vets WHERE first_name = 'James' AND last_name = 'Carter') || '#' || TO_CHAR(TRUNC(SYSDATE), 'YYYY-MM-DD') || '#09:30', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO appointments (id, appointment_no, owner_id, pet_id, vet_id, service_id, appointment_date, appointment_time, status, reason, urgent, notes, active_slot_key, version, created_at, updated_at)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'APT-SEED-0004',
        (SELECT id FROM owners WHERE first_name = 'Eduardo' AND last_name = 'Rodriquez'),
        (SELECT id FROM pets WHERE name = 'Rosy'),
        (SELECT id FROM vets WHERE first_name = 'Linda' AND last_name = 'Douglas'),
        (SELECT id FROM medical_services WHERE code = 'DENT-SCAL'),
        TRUNC(SYSDATE), '10:30', 'CONFIRMED', 'Mild tartar buildup and bad breath.', 0, 'Fasting since midnight confirmed.',
        (SELECT id FROM vets WHERE first_name = 'Linda' AND last_name = 'Douglas') || '#' || TO_CHAR(TRUNC(SYSDATE), 'YYYY-MM-DD') || '#10:30', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO appointments (id, appointment_no, owner_id, pet_id, vet_id, service_id, appointment_date, appointment_time, status, reason, urgent, notes, active_slot_key, version, created_at, updated_at)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'APT-SEED-0005',
        (SELECT id FROM owners WHERE first_name = 'Jean' AND last_name = 'Coleman'),
        (SELECT id FROM pets WHERE name = 'Samantha'),
        (SELECT id FROM vets WHERE first_name = 'Helen' AND last_name = 'Leary'),
        (SELECT id FROM medical_services WHERE code = 'DIAG-XRAY'),
        TRUNC(SYSDATE), '11:00', 'REQUESTED', 'Limping slightly on right hind leg since yesterday.', 1, 'Needs priority triage review.',
        (SELECT id FROM vets WHERE first_name = 'Helen' AND last_name = 'Leary') || '#' || TO_CHAR(TRUNC(SYSDATE), 'YYYY-MM-DD') || '#11:00', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO appointments (id, appointment_no, owner_id, pet_id, vet_id, service_id, appointment_date, appointment_time, status, reason, urgent, notes, active_slot_key, version, created_at, updated_at)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'APT-SEED-0006',
        (SELECT id FROM owners WHERE first_name = 'Jean' AND last_name = 'Coleman'),
        (SELECT id FROM pets WHERE name = 'Max'),
        (SELECT id FROM vets WHERE first_name = 'Helen' AND last_name = 'Leary'),
        (SELECT id FROM medical_services WHERE code = 'CONS-GEN'),
        TRUNC(SYSDATE), '14:00', 'CONFIRMED', 'Mild sneezing and appetite check.', 0, NULL,
        (SELECT id FROM vets WHERE first_name = 'Helen' AND last_name = 'Leary') || '#' || TO_CHAR(TRUNC(SYSDATE), 'YYYY-MM-DD') || '#14:00', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO appointments (id, appointment_no, owner_id, pet_id, vet_id, service_id, appointment_date, appointment_time, status, reason, urgent, notes, active_slot_key, version, created_at, updated_at)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'APT-SEED-0007',
        (SELECT id FROM owners WHERE first_name = 'Betty' AND last_name = 'Davis'),
        (SELECT id FROM pets WHERE name = 'Basil'),
        (SELECT id FROM vets WHERE first_name = 'James' AND last_name = 'Carter'),
        (SELECT id FROM medical_services WHERE code = 'CONS-GEN'),
        TRUNC(SYSDATE) + 2, '11:00', 'CONFIRMED', 'Beak & wing wellness examination.', 0, NULL,
        (SELECT id FROM vets WHERE first_name = 'James' AND last_name = 'Carter') || '#' || TO_CHAR(TRUNC(SYSDATE) + 2, 'YYYY-MM-DD') || '#11:00', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);
INSERT INTO appointments (id, appointment_no, owner_id, pet_id, vet_id, service_id, appointment_date, appointment_time, status, reason, urgent, notes, active_slot_key, version, created_at, updated_at)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'APT-SEED-0008',
        (SELECT id FROM owners WHERE first_name = 'George' AND last_name = 'Franklin'),
        (SELECT id FROM pets WHERE name = 'Leo'),
        (SELECT id FROM vets WHERE first_name = 'Helen' AND last_name = 'Leary'),
        (SELECT id FROM medical_services WHERE code = 'DIAG-US'),
        TRUNC(SYSDATE) + 5, '10:00', 'REQUESTED', 'Senior wellness abdominal ultrasound check.', 0, NULL,
        (SELECT id FROM vets WHERE first_name = 'Helen' AND last_name = 'Leary') || '#' || TO_CHAR(TRUNC(SYSDATE) + 5, 'YYYY-MM-DD') || '#10:00', 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

INSERT INTO visits (id, pet_id, vet_id, appointment_id, visit_date, visit_type, weight_kg, temperature_c, chief_complaint, diagnosis, description, prescription_notes, follow_up_date)
VALUES (BASE_ENTITY_ID_SEQ.nextval,
        (SELECT id FROM pets WHERE name = 'Samantha'),
        (SELECT id FROM vets WHERE first_name = 'James' AND last_name = 'Carter'),
        NULL, TO_DATE('2013-01-01', 'YYYY-MM-DD'), 'VACCINATION', 4.00, 38.5, 'Annual rabies immunization', 'Healthy for vaccination', 'rabies shot', 'Monitor injection site for 24 hours.', NULL);
INSERT INTO visits (id, pet_id, vet_id, appointment_id, visit_date, visit_type, weight_kg, temperature_c, chief_complaint, diagnosis, description, prescription_notes, follow_up_date)
VALUES (BASE_ENTITY_ID_SEQ.nextval,
        (SELECT id FROM pets WHERE name = 'Max'),
        (SELECT id FROM vets WHERE first_name = 'Helen' AND last_name = 'Leary'),
        NULL, TO_DATE('2013-01-02', 'YYYY-MM-DD'), 'VACCINATION', 5.10, 38.6, 'Annual rabies immunization', 'Healthy for vaccination', 'rabies shot', NULL, NULL);
INSERT INTO visits (id, pet_id, vet_id, appointment_id, visit_date, visit_type, weight_kg, temperature_c, chief_complaint, diagnosis, description, prescription_notes, follow_up_date)
VALUES (BASE_ENTITY_ID_SEQ.nextval,
        (SELECT id FROM pets WHERE name = 'Max'),
        (SELECT id FROM vets WHERE first_name = 'Rafael' AND last_name = 'Ortega'),
        NULL, TO_DATE('2013-01-03', 'YYYY-MM-DD'), 'SURGERY', 5.20, 38.4, 'Elective neutering procedure', 'Pre-op labs normal', 'neutered', 'Wear Elizabethan collar for 10 days.', TO_DATE('2013-01-13', 'YYYY-MM-DD'));
INSERT INTO visits (id, pet_id, vet_id, appointment_id, visit_date, visit_type, weight_kg, temperature_c, chief_complaint, diagnosis, description, prescription_notes, follow_up_date)
VALUES (BASE_ENTITY_ID_SEQ.nextval,
        (SELECT id FROM pets WHERE name = 'Samantha'),
        (SELECT id FROM vets WHERE first_name = 'Linda' AND last_name = 'Douglas'),
        NULL, TO_DATE('2013-01-04', 'YYYY-MM-DD'), 'SURGERY', 4.10, 38.3, 'Elective spay procedure', 'Pre-op physical cleared', 'spayed', 'Limit jumping and running for 10 days.', TO_DATE('2013-01-14', 'YYYY-MM-DD'));
INSERT INTO visits (id, pet_id, vet_id, appointment_id, visit_date, visit_type, weight_kg, temperature_c, chief_complaint, diagnosis, description, prescription_notes, follow_up_date)
VALUES (BASE_ENTITY_ID_SEQ.nextval,
        (SELECT id FROM pets WHERE name = 'Leo'),
        (SELECT id FROM vets WHERE first_name = 'James' AND last_name = 'Carter'),
        (SELECT id FROM appointments WHERE appointment_no = 'APT-SEED-0001'),
        TRUNC(SYSDATE) - 3, 'CHECKUP', 4.85, 38.4,
        'Routine wellness check and coat inspection.',
        'Healthy senior cat with mild dental tartar',
        'Annual physical examination & CBC blood panel completed cleanly.',
        'Schedule dental scaling within 3 months; maintain renal-friendly hydration.',
        TRUNC(SYSDATE) + 90);
INSERT INTO visits (id, pet_id, vet_id, appointment_id, visit_date, visit_type, weight_kg, temperature_c, chief_complaint, diagnosis, description, prescription_notes, follow_up_date)
VALUES (BASE_ENTITY_ID_SEQ.nextval,
        (SELECT id FROM pets WHERE name = 'Jewel'),
        (SELECT id FROM vets WHERE first_name = 'Rafael' AND last_name = 'Ortega'),
        (SELECT id FROM appointments WHERE appointment_no = 'APT-SEED-0002'),
        TRUNC(SYSDATE) - 1, 'FOLLOW_UP', 12.60, 38.6,
        'Post-checkup follow-up visit.',
        'Good post-operative recovery',
        'Follow-up recheck and 7-day oral medication pack dispensed.',
        'Finish prescribed capsules twice daily with food.',
        TRUNC(SYSDATE) + 14);

INSERT INTO visit_items (id, visit_id, service_id, service_name, quantity, unit_price, line_total, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval,
        (SELECT id FROM visits WHERE pet_id = (SELECT id FROM pets WHERE name = 'Samantha') AND description = 'rabies shot'),
        (SELECT id FROM medical_services WHERE code = 'VAC-RAB'), 'Rabies Vaccination', 1, 30.00, 30.00, NULL);
INSERT INTO visit_items (id, visit_id, service_id, service_name, quantity, unit_price, line_total, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval,
        (SELECT id FROM visits WHERE pet_id = (SELECT id FROM pets WHERE name = 'Max') AND description = 'neutered'),
        (SELECT id FROM medical_services WHERE code = 'SURG-NEUT'), 'Spay / Neuter Surgery', 1, 240.00, 240.00, NULL);
INSERT INTO visit_items (id, visit_id, service_id, service_name, quantity, unit_price, line_total, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval,
        (SELECT id FROM visits WHERE pet_id = (SELECT id FROM pets WHERE name = 'Samantha') AND description = 'spayed'),
        (SELECT id FROM medical_services WHERE code = 'CONS-GEN'), 'General Consultation', 1, 35.00, 35.00, 'Pre-operative physical');
INSERT INTO visit_items (id, visit_id, service_id, service_name, quantity, unit_price, line_total, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval,
        (SELECT id FROM visits WHERE pet_id = (SELECT id FROM pets WHERE name = 'Samantha') AND description = 'spayed'),
        (SELECT id FROM medical_services WHERE code = 'SURG-NEUT'), 'Spay / Neuter Surgery', 1, 240.00, 240.00, NULL);
INSERT INTO visit_items (id, visit_id, service_id, service_name, quantity, unit_price, line_total, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval,
        (SELECT id FROM visits WHERE appointment_id = (SELECT id FROM appointments WHERE appointment_no = 'APT-SEED-0001')),
        (SELECT id FROM medical_services WHERE code = 'CONS-GEN'), 'General Consultation', 1, 35.00, 35.00, NULL);
INSERT INTO visit_items (id, visit_id, service_id, service_name, quantity, unit_price, line_total, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval,
        (SELECT id FROM visits WHERE appointment_id = (SELECT id FROM appointments WHERE appointment_no = 'APT-SEED-0001')),
        (SELECT id FROM medical_services WHERE code = 'DIAG-CBC'), 'Complete Blood Count (CBC)', 1, 55.00, 55.00, 'Senior wellness panel');
INSERT INTO visit_items (id, visit_id, service_id, service_name, quantity, unit_price, line_total, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval,
        (SELECT id FROM visits WHERE appointment_id = (SELECT id FROM appointments WHERE appointment_no = 'APT-SEED-0002')),
        (SELECT id FROM medical_services WHERE code = 'CONS-FOLL'), 'Follow-up Consultation', 1, 20.00, 20.00, NULL);
INSERT INTO visit_items (id, visit_id, service_id, service_name, quantity, unit_price, line_total, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval,
        (SELECT id FROM visits WHERE appointment_id = (SELECT id FROM appointments WHERE appointment_no = 'APT-SEED-0002')),
        (SELECT id FROM medical_services WHERE code = 'MED-PRESC'), 'Prescription Medication Pack', 1, 25.00, 25.00, '7-day oral course');

INSERT INTO invoices (id, invoice_no, visit_id, owner_id, issued_at, subtotal_amount, discount_amount, total_amount, paid_amount, status, notes, version)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'INV-SEED-0001',
        (SELECT id FROM visits WHERE pet_id = (SELECT id FROM pets WHERE name = 'Samantha') AND description = 'rabies shot'),
        (SELECT id FROM owners WHERE first_name = 'Jean' AND last_name = 'Coleman'),
        CURRENT_TIMESTAMP - INTERVAL '30' DAY, 30.00, 0.00, 30.00, 30.00, 'PAID', 'Settled at front desk.', 0);
INSERT INTO invoices (id, invoice_no, visit_id, owner_id, issued_at, subtotal_amount, discount_amount, total_amount, paid_amount, status, notes, version)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'INV-SEED-0002',
        (SELECT id FROM visits WHERE pet_id = (SELECT id FROM pets WHERE name = 'Samantha') AND description = 'spayed'),
        (SELECT id FROM owners WHERE first_name = 'Jean' AND last_name = 'Coleman'),
        CURRENT_TIMESTAMP - INTERVAL '2' DAY, 275.00, 0.00, 275.00, 100.00, 'PARTIAL', 'Deposit paid; remaining balance due.', 0);
INSERT INTO invoices (id, invoice_no, visit_id, owner_id, issued_at, subtotal_amount, discount_amount, total_amount, paid_amount, status, notes, version)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'INV-SEED-0003',
        (SELECT id FROM visits WHERE pet_id = (SELECT id FROM pets WHERE name = 'Max') AND description = 'neutered'),
        (SELECT id FROM owners WHERE first_name = 'Jean' AND last_name = 'Coleman'),
        CURRENT_TIMESTAMP - INTERVAL '15' DAY, 240.00, 0.00, 240.00, 240.00, 'PAID', 'Paid via bank transfer.', 0);
INSERT INTO invoices (id, invoice_no, visit_id, owner_id, issued_at, subtotal_amount, discount_amount, total_amount, paid_amount, status, notes, version)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'INV-SEED-0004',
        (SELECT id FROM visits WHERE appointment_id = (SELECT id FROM appointments WHERE appointment_no = 'APT-SEED-0001')),
        (SELECT id FROM owners WHERE first_name = 'George' AND last_name = 'Franklin'),
        CURRENT_TIMESTAMP - INTERVAL '3' DAY, 90.00, 0.00, 90.00, 0.00, 'UNPAID', 'Wellness exam & blood panel invoice.', 0);
INSERT INTO invoices (id, invoice_no, visit_id, owner_id, issued_at, subtotal_amount, discount_amount, total_amount, paid_amount, status, notes, version)
VALUES (BASE_ENTITY_ID_SEQ.nextval, 'INV-SEED-0005',
        (SELECT id FROM visits WHERE appointment_id = (SELECT id FROM appointments WHERE appointment_no = 'APT-SEED-0002')),
        (SELECT id FROM owners WHERE first_name = 'Eduardo' AND last_name = 'Rodriquez'),
        CURRENT_TIMESTAMP - INTERVAL '1' DAY, 45.00, 0.00, 45.00, 45.00, 'PAID', 'Paid by credit card.', 0);

INSERT INTO payments (id, invoice_id, payment_method, amount, paid_at, reference_no, card_last4, processed_by, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM invoices WHERE invoice_no = 'INV-SEED-0001'), 'CARD', 30.00, CURRENT_TIMESTAMP - INTERVAL '30' DAY, 'PAY-SEED-0001', '4242', 'admin', 'Visa card settlement');
INSERT INTO payments (id, invoice_id, payment_method, amount, paid_at, reference_no, card_last4, processed_by, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM invoices WHERE invoice_no = 'INV-SEED-0002'), 'CASH', 100.00, CURRENT_TIMESTAMP - INTERVAL '2' DAY, 'PAY-SEED-0002', NULL, 'admin', 'Initial surgical deposit');
INSERT INTO payments (id, invoice_id, payment_method, amount, paid_at, reference_no, card_last4, processed_by, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM invoices WHERE invoice_no = 'INV-SEED-0003'), 'BANK_TRANSFER', 240.00, CURRENT_TIMESTAMP - INTERVAL '15' DAY, 'PAY-SEED-0003', NULL, 'admin', 'Wire transfer confirmed');
INSERT INTO payments (id, invoice_id, payment_method, amount, paid_at, reference_no, card_last4, processed_by, notes)
VALUES (BASE_ENTITY_ID_SEQ.nextval, (SELECT id FROM invoices WHERE invoice_no = 'INV-SEED-0005'), 'CARD', 45.00, CURRENT_TIMESTAMP - INTERVAL '1' DAY, 'PAY-SEED-0004', '1881', 'admin', 'MasterCard checkout');
