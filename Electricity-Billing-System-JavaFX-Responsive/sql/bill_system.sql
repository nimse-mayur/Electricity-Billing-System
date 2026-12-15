CREATE DATABASE IF NOT EXISTS bill_system;
CREATE DATABASE IF NOT EXISTS bill_system;
USE bill_system;

CREATE TABLE IF NOT EXISTS signup (
    meter_no VARCHAR(20),
    username VARCHAR(30),
    name VARCHAR(30),
    password VARCHAR(30),
    usertype VARCHAR(20)
);

CREATE TABLE IF NOT EXISTS new_customer (
    name VARCHAR(30),
    meter_no VARCHAR(20),
    address VARCHAR(50),
    city VARCHAR(30),
    state VARCHAR(30),
    email VARCHAR(40),
    phone_no VARCHAR(20)
);

CREATE TABLE IF NOT EXISTS meter_info (
    meter_no VARCHAR(20),
    meter_location VARCHAR(20),
    meter_type VARCHAR(20),
    phase_code VARCHAR(20),
    bill_type VARCHAR(20),
    days VARCHAR(10)
);

CREATE TABLE IF NOT EXISTS tax (
    cost_per_unit VARCHAR(20),
    meter_rent VARCHAR(20),
    service_charge VARCHAR(20),
    service_tax VARCHAR(20),
    swachh_bharat_cess VARCHAR(20),
    fixed_tax VARCHAR(20)
);

INSERT INTO tax (cost_per_unit, meter_rent, service_charge, service_tax, swachh_bharat_cess, fixed_tax)
SELECT '0', '0', '0', '0', '0', '0'
WHERE NOT EXISTS (SELECT 1 FROM tax);

UPDATE tax
SET cost_per_unit = '8',
    meter_rent = '0',
    service_charge = '0',
    service_tax = '0',
    swachh_bharat_cess = '0',
    fixed_tax = '0';

CREATE TABLE IF NOT EXISTS bill (
    meter_no VARCHAR(20),
    month VARCHAR(20),
    units VARCHAR(20),
    total_bill VARCHAR(20),
    status VARCHAR(20)
);
