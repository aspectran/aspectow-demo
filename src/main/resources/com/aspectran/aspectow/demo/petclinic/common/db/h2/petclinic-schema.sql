CREATE SEQUENCE IF NOT EXISTS base_entity_id_seq
    START WITH 1
    INCREMENT BY 1
    MINVALUE 1
    NOMAXVALUE;

CREATE TABLE IF NOT EXISTS vets (
    id         NUMBER CONSTRAINT pk_vets PRIMARY KEY,
    first_name VARCHAR2(30),
    last_name  VARCHAR2(30)
);
CREATE INDEX IF NOT EXISTS vets_last_name ON vets (last_name);

CREATE TABLE IF NOT EXISTS specialties (
    id   NUMBER CONSTRAINT pk_specialties PRIMARY KEY,
    name VARCHAR2(80)
);
CREATE INDEX IF NOT EXISTS specialties_name ON specialties (name);

CREATE TABLE IF NOT EXISTS vet_specialties (
    vet_id       NUMBER NOT NULL,
    specialty_id NUMBER NOT NULL
);
ALTER TABLE vet_specialties DROP CONSTRAINT IF EXISTS fk_vet_specialties_vets;
ALTER TABLE vet_specialties ADD CONSTRAINT fk_vet_specialties_vets FOREIGN KEY (vet_id) REFERENCES vets (id);
ALTER TABLE vet_specialties DROP CONSTRAINT IF EXISTS fk_vet_specialties_specialties;
ALTER TABLE vet_specialties ADD CONSTRAINT fk_vet_specialties_specialties FOREIGN KEY (specialty_id) REFERENCES specialties (id);

CREATE TABLE IF NOT EXISTS types (
    id   NUMBER CONSTRAINT pk_types PRIMARY KEY,
    name VARCHAR2(80)
);
CREATE INDEX IF NOT EXISTS types_name ON types (name);

CREATE TABLE IF NOT EXISTS owners (
    id         NUMBER CONSTRAINT pk_owners PRIMARY KEY,
    first_name VARCHAR2(30),
    last_name  VARCHAR2(30),
    address    VARCHAR2(255),
    city       VARCHAR2(80),
    telephone  VARCHAR2(20),
    email      VARCHAR2(100)
);
ALTER TABLE owners ADD COLUMN IF NOT EXISTS email VARCHAR2(100);
CREATE INDEX IF NOT EXISTS owners_last_name ON owners (last_name);

CREATE TABLE IF NOT EXISTS pets (
    id           NUMBER CONSTRAINT pk_pets PRIMARY KEY,
    name         VARCHAR2(30),
    birth_date   DATE,
    type_id      NUMBER NOT NULL,
    owner_id     NUMBER,
    breed        VARCHAR2(60),
    gender       VARCHAR2(16),
    neutered     NUMBER(1) DEFAULT 0 NOT NULL,
    microchip_no VARCHAR2(40),
    weight_kg    NUMBER(5, 2),
    allergies    VARCHAR2(255)
);
ALTER TABLE pets ADD COLUMN IF NOT EXISTS breed VARCHAR2(60);
ALTER TABLE pets ADD COLUMN IF NOT EXISTS gender VARCHAR2(16);
ALTER TABLE pets ADD COLUMN IF NOT EXISTS neutered NUMBER(1) DEFAULT 0 NOT NULL;
ALTER TABLE pets ADD COLUMN IF NOT EXISTS microchip_no VARCHAR2(40);
ALTER TABLE pets ADD COLUMN IF NOT EXISTS weight_kg NUMBER(5, 2);
ALTER TABLE pets ADD COLUMN IF NOT EXISTS allergies VARCHAR2(255);
ALTER TABLE pets DROP CONSTRAINT IF EXISTS fk_pets_owners;
ALTER TABLE pets ADD CONSTRAINT fk_pets_owners FOREIGN KEY (owner_id) REFERENCES owners (id);
ALTER TABLE pets DROP CONSTRAINT IF EXISTS fk_pets_types;
ALTER TABLE pets ADD CONSTRAINT fk_pets_types FOREIGN KEY (type_id) REFERENCES types (id);
CREATE INDEX IF NOT EXISTS pets_name ON pets (name);
CREATE INDEX IF NOT EXISTS pets_microchip ON pets (microchip_no);

CREATE TABLE IF NOT EXISTS visits (
    id                 NUMBER CONSTRAINT pk_visits PRIMARY KEY,
    pet_id             NUMBER,
    vet_id             NUMBER,
    appointment_id     NUMBER,
    visit_date         DATE,
    visit_type         VARCHAR2(30) DEFAULT 'CHECKUP',
    weight_kg          NUMBER(5, 2),
    temperature_c      NUMBER(4, 1),
    chief_complaint    VARCHAR2(255),
    diagnosis          VARCHAR2(255),
    description        VARCHAR2(255),
    prescription_notes VARCHAR2(500),
    follow_up_date     DATE
);
ALTER TABLE visits ADD COLUMN IF NOT EXISTS vet_id NUMBER;
ALTER TABLE visits ADD COLUMN IF NOT EXISTS appointment_id NUMBER;
ALTER TABLE visits ADD COLUMN IF NOT EXISTS visit_type VARCHAR2(30) DEFAULT 'CHECKUP';
ALTER TABLE visits ADD COLUMN IF NOT EXISTS weight_kg NUMBER(5, 2);
ALTER TABLE visits ADD COLUMN IF NOT EXISTS temperature_c NUMBER(4, 1);
ALTER TABLE visits ADD COLUMN IF NOT EXISTS chief_complaint VARCHAR2(255);
ALTER TABLE visits ADD COLUMN IF NOT EXISTS diagnosis VARCHAR2(255);
ALTER TABLE visits ADD COLUMN IF NOT EXISTS prescription_notes VARCHAR2(500);
ALTER TABLE visits ADD COLUMN IF NOT EXISTS follow_up_date DATE;
ALTER TABLE visits DROP CONSTRAINT IF EXISTS fk_visits_pets;
ALTER TABLE visits ADD CONSTRAINT fk_visits_pets FOREIGN KEY (pet_id) REFERENCES pets (id);
ALTER TABLE visits DROP CONSTRAINT IF EXISTS fk_visits_vets;
ALTER TABLE visits ADD CONSTRAINT fk_visits_vets FOREIGN KEY (vet_id) REFERENCES vets (id);
CREATE INDEX IF NOT EXISTS visits_pet_id ON visits (pet_id);

CREATE TABLE IF NOT EXISTS medical_services (
    id                    NUMBER CONSTRAINT pk_medical_services PRIMARY KEY,
    code                  VARCHAR2(30) NOT NULL,
    name                  VARCHAR2(100) NOT NULL,
    category              VARCHAR2(30) NOT NULL,
    specialty_id          NUMBER,
    unit_price            NUMBER(10, 2) NOT NULL,
    duration_minutes      NUMBER DEFAULT 30 NOT NULL,
    vaccine_validity_days NUMBER,
    description           VARCHAR2(255),
    active                NUMBER(1) DEFAULT 1 NOT NULL
);
ALTER TABLE medical_services DROP CONSTRAINT IF EXISTS uq_medical_services_code;
ALTER TABLE medical_services ADD CONSTRAINT uq_medical_services_code UNIQUE (code);
ALTER TABLE medical_services DROP CONSTRAINT IF EXISTS fk_medical_services_specialties;
ALTER TABLE medical_services ADD CONSTRAINT fk_medical_services_specialties FOREIGN KEY (specialty_id) REFERENCES specialties (id);
CREATE INDEX IF NOT EXISTS medical_services_category ON medical_services (category);

CREATE TABLE IF NOT EXISTS vet_schedules (
    id           NUMBER CONSTRAINT pk_vet_schedules PRIMARY KEY,
    vet_id       NUMBER NOT NULL,
    day_of_week  NUMBER(1) NOT NULL,
    start_time   VARCHAR2(5) NOT NULL,
    end_time     VARCHAR2(5) NOT NULL,
    break_start  VARCHAR2(5),
    break_end    VARCHAR2(5),
    slot_minutes NUMBER DEFAULT 30 NOT NULL,
    available    NUMBER(1) DEFAULT 1 NOT NULL
);
ALTER TABLE vet_schedules DROP CONSTRAINT IF EXISTS fk_vet_schedules_vets;
ALTER TABLE vet_schedules ADD CONSTRAINT fk_vet_schedules_vets FOREIGN KEY (vet_id) REFERENCES vets (id);
ALTER TABLE vet_schedules DROP CONSTRAINT IF EXISTS uq_vet_schedules_vet_day;
ALTER TABLE vet_schedules ADD CONSTRAINT uq_vet_schedules_vet_day UNIQUE (vet_id, day_of_week);

CREATE TABLE IF NOT EXISTS clinic_users (
    id            NUMBER CONSTRAINT pk_clinic_users PRIMARY KEY,
    username      VARCHAR2(40) NOT NULL,
    password_hash VARCHAR2(255) NOT NULL,
    display_name  VARCHAR2(80) NOT NULL,
    email         VARCHAR2(100) NOT NULL,
    role          VARCHAR2(20) NOT NULL,
    owner_id      NUMBER,
    vet_id        NUMBER,
    enabled       NUMBER(1) DEFAULT 1 NOT NULL,
    created_at    TIMESTAMP NOT NULL,
    last_login_at TIMESTAMP
);
ALTER TABLE clinic_users DROP CONSTRAINT IF EXISTS uq_clinic_users_username;
ALTER TABLE clinic_users ADD CONSTRAINT uq_clinic_users_username UNIQUE (username);
ALTER TABLE clinic_users DROP CONSTRAINT IF EXISTS fk_clinic_users_owners;
ALTER TABLE clinic_users ADD CONSTRAINT fk_clinic_users_owners FOREIGN KEY (owner_id) REFERENCES owners (id);
ALTER TABLE clinic_users DROP CONSTRAINT IF EXISTS fk_clinic_users_vets;
ALTER TABLE clinic_users ADD CONSTRAINT fk_clinic_users_vets FOREIGN KEY (vet_id) REFERENCES vets (id);

CREATE TABLE IF NOT EXISTS vaccinations (
    id                NUMBER CONSTRAINT pk_vaccinations PRIMARY KEY,
    pet_id            NUMBER NOT NULL,
    visit_id          NUMBER,
    service_id        NUMBER,
    vet_id            NUMBER,
    vaccine_name      VARCHAR2(100) NOT NULL,
    administered_date DATE NOT NULL,
    next_due_date     DATE,
    lot_number        VARCHAR2(50),
    notes             VARCHAR2(255)
);
ALTER TABLE vaccinations DROP CONSTRAINT IF EXISTS fk_vaccinations_pets;
ALTER TABLE vaccinations ADD CONSTRAINT fk_vaccinations_pets FOREIGN KEY (pet_id) REFERENCES pets (id);
ALTER TABLE vaccinations DROP CONSTRAINT IF EXISTS fk_vaccinations_visits;
ALTER TABLE vaccinations ADD CONSTRAINT fk_vaccinations_visits FOREIGN KEY (visit_id) REFERENCES visits (id);
ALTER TABLE vaccinations DROP CONSTRAINT IF EXISTS fk_vaccinations_services;
ALTER TABLE vaccinations ADD CONSTRAINT fk_vaccinations_services FOREIGN KEY (service_id) REFERENCES medical_services (id);
ALTER TABLE vaccinations DROP CONSTRAINT IF EXISTS fk_vaccinations_vets;
ALTER TABLE vaccinations ADD CONSTRAINT fk_vaccinations_vets FOREIGN KEY (vet_id) REFERENCES vets (id);
CREATE INDEX IF NOT EXISTS vaccinations_pet_due ON vaccinations (pet_id, next_due_date);

CREATE TABLE IF NOT EXISTS appointments (
    id               NUMBER CONSTRAINT pk_appointments PRIMARY KEY,
    appointment_no   VARCHAR2(30) NOT NULL,
    owner_id         NUMBER NOT NULL,
    pet_id           NUMBER NOT NULL,
    vet_id           NUMBER NOT NULL,
    service_id       NUMBER,
    appointment_date DATE NOT NULL,
    appointment_time VARCHAR2(5) NOT NULL,
    status           VARCHAR2(20) NOT NULL,
    reason           VARCHAR2(500),
    urgent           NUMBER(1) DEFAULT 0 NOT NULL,
    notes            VARCHAR2(500),
    active_slot_key  VARCHAR2(64),
    version          NUMBER DEFAULT 0 NOT NULL,
    created_at       TIMESTAMP NOT NULL,
    updated_at       TIMESTAMP
);
ALTER TABLE appointments DROP CONSTRAINT IF EXISTS uq_appointments_no;
ALTER TABLE appointments ADD CONSTRAINT uq_appointments_no UNIQUE (appointment_no);
ALTER TABLE appointments DROP CONSTRAINT IF EXISTS uq_appointments_active_slot;
ALTER TABLE appointments ADD CONSTRAINT uq_appointments_active_slot UNIQUE (active_slot_key);
ALTER TABLE appointments DROP CONSTRAINT IF EXISTS fk_appointments_owners;
ALTER TABLE appointments ADD CONSTRAINT fk_appointments_owners FOREIGN KEY (owner_id) REFERENCES owners (id);
ALTER TABLE appointments DROP CONSTRAINT IF EXISTS fk_appointments_pets;
ALTER TABLE appointments ADD CONSTRAINT fk_appointments_pets FOREIGN KEY (pet_id) REFERENCES pets (id);
ALTER TABLE appointments DROP CONSTRAINT IF EXISTS fk_appointments_vets;
ALTER TABLE appointments ADD CONSTRAINT fk_appointments_vets FOREIGN KEY (vet_id) REFERENCES vets (id);
ALTER TABLE appointments DROP CONSTRAINT IF EXISTS fk_appointments_services;
ALTER TABLE appointments ADD CONSTRAINT fk_appointments_services FOREIGN KEY (service_id) REFERENCES medical_services (id);
CREATE INDEX IF NOT EXISTS appointments_vet_date ON appointments (vet_id, appointment_date, appointment_time);
CREATE INDEX IF NOT EXISTS appointments_owner_date ON appointments (owner_id, appointment_date);
CREATE INDEX IF NOT EXISTS appointments_status_date ON appointments (status, appointment_date);

ALTER TABLE visits DROP CONSTRAINT IF EXISTS fk_visits_appointments;
ALTER TABLE visits ADD CONSTRAINT fk_visits_appointments FOREIGN KEY (appointment_id) REFERENCES appointments (id);
CREATE INDEX IF NOT EXISTS visits_appointment_id ON visits (appointment_id);

CREATE TABLE IF NOT EXISTS visit_items (
    id           NUMBER CONSTRAINT pk_visit_items PRIMARY KEY,
    visit_id     NUMBER NOT NULL,
    service_id   NUMBER NOT NULL,
    service_name VARCHAR2(100) NOT NULL,
    quantity     NUMBER DEFAULT 1 NOT NULL,
    unit_price   NUMBER(10, 2) NOT NULL,
    line_total   NUMBER(12, 2) NOT NULL,
    notes        VARCHAR2(255)
);
ALTER TABLE visit_items DROP CONSTRAINT IF EXISTS fk_visit_items_visits;
ALTER TABLE visit_items ADD CONSTRAINT fk_visit_items_visits FOREIGN KEY (visit_id) REFERENCES visits (id);
ALTER TABLE visit_items DROP CONSTRAINT IF EXISTS fk_visit_items_services;
ALTER TABLE visit_items ADD CONSTRAINT fk_visit_items_services FOREIGN KEY (service_id) REFERENCES medical_services (id);
CREATE INDEX IF NOT EXISTS visit_items_visit_id ON visit_items (visit_id);

CREATE TABLE IF NOT EXISTS invoices (
    id              NUMBER CONSTRAINT pk_invoices PRIMARY KEY,
    invoice_no      VARCHAR2(30) NOT NULL,
    visit_id        NUMBER NOT NULL,
    owner_id        NUMBER NOT NULL,
    issued_at       TIMESTAMP NOT NULL,
    subtotal_amount NUMBER(12, 2) NOT NULL,
    discount_amount NUMBER(12, 2) DEFAULT 0 NOT NULL,
    total_amount    NUMBER(12, 2) NOT NULL,
    paid_amount     NUMBER(12, 2) DEFAULT 0 NOT NULL,
    status          VARCHAR2(20) NOT NULL,
    notes           VARCHAR2(255),
    version         NUMBER DEFAULT 0 NOT NULL
);
ALTER TABLE invoices DROP CONSTRAINT IF EXISTS uq_invoices_no;
ALTER TABLE invoices ADD CONSTRAINT uq_invoices_no UNIQUE (invoice_no);
ALTER TABLE invoices DROP CONSTRAINT IF EXISTS uq_invoices_visit;
ALTER TABLE invoices ADD CONSTRAINT uq_invoices_visit UNIQUE (visit_id);
ALTER TABLE invoices DROP CONSTRAINT IF EXISTS fk_invoices_visits;
ALTER TABLE invoices ADD CONSTRAINT fk_invoices_visits FOREIGN KEY (visit_id) REFERENCES visits (id);
ALTER TABLE invoices DROP CONSTRAINT IF EXISTS fk_invoices_owners;
ALTER TABLE invoices ADD CONSTRAINT fk_invoices_owners FOREIGN KEY (owner_id) REFERENCES owners (id);
CREATE INDEX IF NOT EXISTS invoices_owner_issued ON invoices (owner_id, issued_at);
CREATE INDEX IF NOT EXISTS invoices_status_issued ON invoices (status, issued_at);

CREATE TABLE IF NOT EXISTS payments (
    id             NUMBER CONSTRAINT pk_payments PRIMARY KEY,
    invoice_id     NUMBER NOT NULL,
    payment_method VARCHAR2(20) NOT NULL,
    amount         NUMBER(12, 2) NOT NULL,
    paid_at        TIMESTAMP NOT NULL,
    reference_no   VARCHAR2(60),
    card_last4     VARCHAR2(4),
    processed_by   VARCHAR2(40),
    notes          VARCHAR2(255)
);
ALTER TABLE payments DROP CONSTRAINT IF EXISTS fk_payments_invoices;
ALTER TABLE payments ADD CONSTRAINT fk_payments_invoices FOREIGN KEY (invoice_id) REFERENCES invoices (id);
CREATE INDEX IF NOT EXISTS payments_invoice_id ON payments (invoice_id);
