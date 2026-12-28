DROP SEQUENCE base_entity_id_seq;
DROP TABLE vaccinations;
DROP TABLE appointments;
DROP TABLE clinic_users;
DROP TABLE vet_schedules;
DROP TABLE medical_services;
DROP TABLE vet_specialties;
DROP TABLE vets;
DROP TABLE specialties;
DROP TABLE visits;
DROP TABLE pets;
DROP TABLE types;
DROP TABLE owners;


CREATE SEQUENCE base_entity_id_seq
    START WITH 1
    INCREMENT BY 1
    MINVALUE 1
    NOMAXVALUE;

CREATE TABLE vets (
    id         NUMBER CONSTRAINT pk_vets PRIMARY KEY,
    first_name VARCHAR2(30),
    last_name  VARCHAR2(30)
);
CREATE INDEX vets_last_name ON vets (last_name);

CREATE TABLE specialties (
    id   NUMBER CONSTRAINT pk_specialties PRIMARY KEY,
    name VARCHAR2(80)
);
CREATE INDEX specialties_name ON specialties (name);

CREATE TABLE vet_specialties (
    vet_id       NUMBER NOT NULL,
    specialty_id NUMBER NOT NULL
);
ALTER TABLE vet_specialties ADD CONSTRAINT fk_vet_specialties_vets FOREIGN KEY (vet_id) REFERENCES vets (id);
ALTER TABLE vet_specialties ADD CONSTRAINT fk_vet_specialties_specialties FOREIGN KEY (specialty_id) REFERENCES specialties (id);

CREATE TABLE types (
    id   NUMBER CONSTRAINT pk_types PRIMARY KEY,
    name VARCHAR2(80)
);
CREATE INDEX types_name ON types (name);

CREATE TABLE owners (
    id         NUMBER CONSTRAINT pk_owners PRIMARY KEY,
    first_name VARCHAR2(30),
    last_name  VARCHAR2(30),
    address    VARCHAR2(255),
    city       VARCHAR2(80),
    telephone  VARCHAR2(20),
    email      VARCHAR2(100)
);
CREATE INDEX owners_last_name ON owners (last_name);

CREATE TABLE pets (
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
ALTER TABLE pets ADD CONSTRAINT fk_pets_owners FOREIGN KEY (owner_id) REFERENCES owners (id);
ALTER TABLE pets ADD CONSTRAINT fk_pets_types FOREIGN KEY (type_id) REFERENCES types (id);
CREATE INDEX pets_name ON pets (name);
CREATE INDEX pets_microchip ON pets (microchip_no);

CREATE TABLE visits (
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
ALTER TABLE visits ADD CONSTRAINT fk_visits_pets FOREIGN KEY (pet_id) REFERENCES pets (id);
ALTER TABLE visits ADD CONSTRAINT fk_visits_vets FOREIGN KEY (vet_id) REFERENCES vets (id);
CREATE INDEX visits_pet_id ON visits (pet_id);

CREATE TABLE medical_services (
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
ALTER TABLE medical_services ADD CONSTRAINT uq_medical_services_code UNIQUE (code);
ALTER TABLE medical_services ADD CONSTRAINT fk_medical_services_spec FOREIGN KEY (specialty_id) REFERENCES specialties (id);
CREATE INDEX medical_services_category ON medical_services (category);

CREATE TABLE vet_schedules (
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
ALTER TABLE vet_schedules ADD CONSTRAINT fk_vet_schedules_vets FOREIGN KEY (vet_id) REFERENCES vets (id);
ALTER TABLE vet_schedules ADD CONSTRAINT uq_vet_schedules_vet_day UNIQUE (vet_id, day_of_week);

CREATE TABLE clinic_users (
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
ALTER TABLE clinic_users ADD CONSTRAINT uq_clinic_users_username UNIQUE (username);
ALTER TABLE clinic_users ADD CONSTRAINT fk_clinic_users_owners FOREIGN KEY (owner_id) REFERENCES owners (id);
ALTER TABLE clinic_users ADD CONSTRAINT fk_clinic_users_vets FOREIGN KEY (vet_id) REFERENCES vets (id);

CREATE TABLE vaccinations (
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
ALTER TABLE vaccinations ADD CONSTRAINT fk_vaccinations_pets FOREIGN KEY (pet_id) REFERENCES pets (id);
ALTER TABLE vaccinations ADD CONSTRAINT fk_vaccinations_visits FOREIGN KEY (visit_id) REFERENCES visits (id);
ALTER TABLE vaccinations ADD CONSTRAINT fk_vaccinations_services FOREIGN KEY (service_id) REFERENCES medical_services (id);
ALTER TABLE vaccinations ADD CONSTRAINT fk_vaccinations_vets FOREIGN KEY (vet_id) REFERENCES vets (id);
CREATE INDEX vaccinations_pet_due ON vaccinations (pet_id, next_due_date);

CREATE TABLE appointments (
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
ALTER TABLE appointments ADD CONSTRAINT uq_appointments_no UNIQUE (appointment_no);
ALTER TABLE appointments ADD CONSTRAINT uq_appointments_active_slot UNIQUE (active_slot_key);
ALTER TABLE appointments ADD CONSTRAINT fk_appointments_owners FOREIGN KEY (owner_id) REFERENCES owners (id);
ALTER TABLE appointments ADD CONSTRAINT fk_appointments_pets FOREIGN KEY (pet_id) REFERENCES pets (id);
ALTER TABLE appointments ADD CONSTRAINT fk_appointments_vets FOREIGN KEY (vet_id) REFERENCES vets (id);
ALTER TABLE appointments ADD CONSTRAINT fk_appointments_services FOREIGN KEY (service_id) REFERENCES medical_services (id);
CREATE INDEX appointments_vet_date ON appointments (vet_id, appointment_date, appointment_time);
CREATE INDEX appointments_owner_date ON appointments (owner_id, appointment_date);
CREATE INDEX appointments_status_date ON appointments (status, appointment_date);

ALTER TABLE visits ADD CONSTRAINT fk_visits_appointments FOREIGN KEY (appointment_id) REFERENCES appointments (id);
CREATE INDEX visits_appointment_id ON visits (appointment_id);

CREATE TABLE visit_items (
    id           NUMBER CONSTRAINT pk_visit_items PRIMARY KEY,
    visit_id     NUMBER NOT NULL,
    service_id   NUMBER NOT NULL,
    service_name VARCHAR2(100) NOT NULL,
    quantity     NUMBER DEFAULT 1 NOT NULL,
    unit_price   NUMBER(10, 2) NOT NULL,
    line_total   NUMBER(12, 2) NOT NULL,
    notes        VARCHAR2(255)
);
ALTER TABLE visit_items ADD CONSTRAINT fk_visit_items_visits FOREIGN KEY (visit_id) REFERENCES visits (id);
ALTER TABLE visit_items ADD CONSTRAINT fk_visit_items_services FOREIGN KEY (service_id) REFERENCES medical_services (id);
CREATE INDEX visit_items_visit_id ON visit_items (visit_id);

CREATE TABLE invoices (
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
ALTER TABLE invoices ADD CONSTRAINT uq_invoices_no UNIQUE (invoice_no);
ALTER TABLE invoices ADD CONSTRAINT uq_invoices_visit UNIQUE (visit_id);
ALTER TABLE invoices ADD CONSTRAINT fk_invoices_visits FOREIGN KEY (visit_id) REFERENCES visits (id);
ALTER TABLE invoices ADD CONSTRAINT fk_invoices_owners FOREIGN KEY (owner_id) REFERENCES owners (id);
CREATE INDEX invoices_owner_issued ON invoices (owner_id, issued_at);
CREATE INDEX invoices_status_issued ON invoices (status, issued_at);

CREATE TABLE payments (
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
ALTER TABLE payments ADD CONSTRAINT fk_payments_invoices FOREIGN KEY (invoice_id) REFERENCES invoices (id);
CREATE INDEX payments_invoice_id ON payments (invoice_id);
