CREATE SEQUENCE IF NOT EXISTS base_entity_id_seq
    START WITH 1
    INCREMENT BY 1
    MINVALUE 1
    NO MAXVALUE;

CREATE TABLE IF NOT EXISTS vets (
    id         INT NOT NULL PRIMARY KEY,
    first_name VARCHAR(30),
    last_name  VARCHAR(30)
);
CREATE INDEX IF NOT EXISTS vets_last_name ON vets (last_name);

CREATE TABLE IF NOT EXISTS specialties (
    id   INT NOT NULL PRIMARY KEY,
    name VARCHAR(80)
);
CREATE INDEX IF NOT EXISTS specialties_name ON specialties (name);

CREATE TABLE IF NOT EXISTS vet_specialties (
    vet_id       INT NOT NULL,
    specialty_id INT NOT NULL,
    CONSTRAINT fk_vet_specialties_vets FOREIGN KEY (vet_id) REFERENCES vets (id),
    CONSTRAINT fk_vet_specialties_specialties FOREIGN KEY (specialty_id) REFERENCES specialties (id)
);

CREATE TABLE IF NOT EXISTS types (
    id   INT NOT NULL PRIMARY KEY,
    name VARCHAR(80)
);
CREATE INDEX IF NOT EXISTS types_name ON types (name);

CREATE TABLE IF NOT EXISTS owners (
    id         INT NOT NULL PRIMARY KEY,
    first_name VARCHAR(30),
    last_name  VARCHAR(30),
    address    VARCHAR(255),
    city       VARCHAR(80),
    telephone  VARCHAR(20),
    email      VARCHAR(100)
);
CREATE INDEX IF NOT EXISTS owners_last_name ON owners (last_name);

CREATE TABLE IF NOT EXISTS pets (
    id           INT NOT NULL PRIMARY KEY,
    name         VARCHAR(30),
    birth_date   DATE,
    type_id      INT NOT NULL,
    owner_id     INT,
    breed        VARCHAR(60),
    gender       VARCHAR(16),
    neutered     TINYINT(1) NOT NULL DEFAULT 0,
    microchip_no VARCHAR(40),
    weight_kg    DECIMAL(5, 2),
    allergies    VARCHAR(255),
    CONSTRAINT fk_pets_owners FOREIGN KEY (owner_id) REFERENCES owners (id),
    CONSTRAINT fk_pets_types FOREIGN KEY (type_id) REFERENCES types (id)
);
CREATE INDEX IF NOT EXISTS pets_name ON pets (name);
CREATE INDEX IF NOT EXISTS pets_microchip ON pets (microchip_no);

CREATE TABLE IF NOT EXISTS visits (
    id                 INT NOT NULL PRIMARY KEY,
    pet_id             INT,
    vet_id             INT,
    appointment_id     INT,
    visit_date         DATE,
    visit_type         VARCHAR(30) DEFAULT 'CHECKUP',
    weight_kg          DECIMAL(5, 2),
    temperature_c      DECIMAL(4, 1),
    chief_complaint    VARCHAR(255),
    diagnosis          VARCHAR(255),
    description        VARCHAR(255),
    prescription_notes VARCHAR(500),
    follow_up_date     DATE,
    CONSTRAINT fk_visits_pets FOREIGN KEY (pet_id) REFERENCES pets (id),
    CONSTRAINT fk_visits_vets FOREIGN KEY (vet_id) REFERENCES vets (id)
);
CREATE INDEX IF NOT EXISTS visits_pet_id ON visits (pet_id);

CREATE TABLE IF NOT EXISTS medical_services (
    id                    INT NOT NULL PRIMARY KEY,
    code                  VARCHAR(30) NOT NULL,
    name                  VARCHAR(100) NOT NULL,
    category              VARCHAR(30) NOT NULL,
    specialty_id          INT,
    unit_price            DECIMAL(10, 2) NOT NULL,
    duration_minutes      INT NOT NULL DEFAULT 30,
    vaccine_validity_days INT,
    description           VARCHAR(255),
    active                TINYINT(1) NOT NULL DEFAULT 1,
    CONSTRAINT uq_medical_services_code UNIQUE (code),
    CONSTRAINT fk_medical_services_specialties FOREIGN KEY (specialty_id) REFERENCES specialties (id)
);
CREATE INDEX IF NOT EXISTS medical_services_category ON medical_services (category);

CREATE TABLE IF NOT EXISTS vet_schedules (
    id           INT NOT NULL PRIMARY KEY,
    vet_id       INT NOT NULL,
    day_of_week  TINYINT NOT NULL,
    start_time   VARCHAR(5) NOT NULL,
    end_time     VARCHAR(5) NOT NULL,
    break_start  VARCHAR(5),
    break_end    VARCHAR(5),
    slot_minutes INT NOT NULL DEFAULT 30,
    available    TINYINT(1) NOT NULL DEFAULT 1,
    CONSTRAINT fk_vet_schedules_vets FOREIGN KEY (vet_id) REFERENCES vets (id),
    CONSTRAINT uq_vet_schedules_vet_day UNIQUE (vet_id, day_of_week)
);

CREATE TABLE IF NOT EXISTS clinic_users (
    id            INT NOT NULL PRIMARY KEY,
    username      VARCHAR(40) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    display_name  VARCHAR(80) NOT NULL,
    email         VARCHAR(100) NOT NULL,
    role          VARCHAR(20) NOT NULL,
    owner_id      INT,
    vet_id        INT,
    enabled       TINYINT(1) NOT NULL DEFAULT 1,
    created_at    DATETIME NOT NULL,
    last_login_at DATETIME,
    CONSTRAINT uq_clinic_users_username UNIQUE (username),
    CONSTRAINT fk_clinic_users_owners FOREIGN KEY (owner_id) REFERENCES owners (id),
    CONSTRAINT fk_clinic_users_vets FOREIGN KEY (vet_id) REFERENCES vets (id)
);

CREATE TABLE IF NOT EXISTS vaccinations (
    id                INT NOT NULL PRIMARY KEY,
    pet_id            INT NOT NULL,
    visit_id          INT,
    service_id        INT,
    vet_id            INT,
    vaccine_name      VARCHAR(100) NOT NULL,
    administered_date DATE NOT NULL,
    next_due_date     DATE,
    lot_number        VARCHAR(50),
    notes             VARCHAR(255),
    CONSTRAINT fk_vaccinations_pets FOREIGN KEY (pet_id) REFERENCES pets (id),
    CONSTRAINT fk_vaccinations_visits FOREIGN KEY (visit_id) REFERENCES visits (id),
    CONSTRAINT fk_vaccinations_services FOREIGN KEY (service_id) REFERENCES medical_services (id),
    CONSTRAINT fk_vaccinations_vets FOREIGN KEY (vet_id) REFERENCES vets (id)
);
CREATE INDEX IF NOT EXISTS vaccinations_pet_due ON vaccinations (pet_id, next_due_date);

CREATE TABLE IF NOT EXISTS appointments (
    id               INT NOT NULL PRIMARY KEY,
    appointment_no   VARCHAR(30) NOT NULL,
    owner_id         INT NOT NULL,
    pet_id           INT NOT NULL,
    vet_id           INT NOT NULL,
    service_id       INT,
    appointment_date DATE NOT NULL,
    appointment_time VARCHAR(5) NOT NULL,
    status           VARCHAR(20) NOT NULL,
    reason           VARCHAR(500),
    urgent           TINYINT(1) NOT NULL DEFAULT 0,
    notes            VARCHAR(500),
    active_slot_key  VARCHAR(64),
    version          INT NOT NULL DEFAULT 0,
    created_at       DATETIME NOT NULL,
    updated_at       DATETIME,
    CONSTRAINT uq_appointments_no UNIQUE (appointment_no),
    CONSTRAINT uq_appointments_active_slot UNIQUE (active_slot_key),
    CONSTRAINT fk_appointments_owners FOREIGN KEY (owner_id) REFERENCES owners (id),
    CONSTRAINT fk_appointments_pets FOREIGN KEY (pet_id) REFERENCES pets (id),
    CONSTRAINT fk_appointments_vets FOREIGN KEY (vet_id) REFERENCES vets (id),
    CONSTRAINT fk_appointments_services FOREIGN KEY (service_id) REFERENCES medical_services (id)
);
CREATE INDEX IF NOT EXISTS appointments_vet_date ON appointments (vet_id, appointment_date, appointment_time);
CREATE INDEX IF NOT EXISTS appointments_owner_date ON appointments (owner_id, appointment_date);
CREATE INDEX IF NOT EXISTS appointments_status_date ON appointments (status, appointment_date);

CREATE TABLE IF NOT EXISTS visit_items (
    id           INT NOT NULL PRIMARY KEY,
    visit_id     INT NOT NULL,
    service_id   INT NOT NULL,
    service_name VARCHAR(100) NOT NULL,
    quantity     INT NOT NULL DEFAULT 1,
    unit_price   DECIMAL(10, 2) NOT NULL,
    line_total   DECIMAL(12, 2) NOT NULL,
    notes        VARCHAR(255),
    CONSTRAINT fk_visit_items_visits FOREIGN KEY (visit_id) REFERENCES visits (id),
    CONSTRAINT fk_visit_items_services FOREIGN KEY (service_id) REFERENCES medical_services (id)
);
CREATE INDEX IF NOT EXISTS visit_items_visit_id ON visit_items (visit_id);

CREATE TABLE IF NOT EXISTS invoices (
    id              INT NOT NULL PRIMARY KEY,
    invoice_no      VARCHAR(30) NOT NULL,
    visit_id        INT NOT NULL,
    owner_id        INT NOT NULL,
    issued_at       DATETIME NOT NULL,
    subtotal_amount DECIMAL(12, 2) NOT NULL,
    discount_amount DECIMAL(12, 2) NOT NULL DEFAULT 0,
    total_amount    DECIMAL(12, 2) NOT NULL,
    paid_amount     DECIMAL(12, 2) NOT NULL DEFAULT 0,
    status          VARCHAR(20) NOT NULL,
    notes           VARCHAR(255),
    version         INT NOT NULL DEFAULT 0,
    CONSTRAINT uq_invoices_no UNIQUE (invoice_no),
    CONSTRAINT uq_invoices_visit UNIQUE (visit_id),
    CONSTRAINT fk_invoices_visits FOREIGN KEY (visit_id) REFERENCES visits (id),
    CONSTRAINT fk_invoices_owners FOREIGN KEY (owner_id) REFERENCES owners (id)
);
CREATE INDEX IF NOT EXISTS invoices_owner_issued ON invoices (owner_id, issued_at);
CREATE INDEX IF NOT EXISTS invoices_status_issued ON invoices (status, issued_at);

CREATE TABLE IF NOT EXISTS payments (
    id             INT NOT NULL PRIMARY KEY,
    invoice_id     INT NOT NULL,
    payment_method VARCHAR(20) NOT NULL,
    amount         DECIMAL(12, 2) NOT NULL,
    paid_at        DATETIME NOT NULL,
    reference_no   VARCHAR(60),
    card_last4     VARCHAR(4),
    processed_by   VARCHAR(40),
    notes          VARCHAR(255),
    CONSTRAINT fk_payments_invoices FOREIGN KEY (invoice_id) REFERENCES invoices (id)
);
CREATE INDEX IF NOT EXISTS payments_invoice_id ON payments (invoice_id);
