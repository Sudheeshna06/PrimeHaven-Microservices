-- ====================================================================
-- PrimeHaven Microservices Architecture — MySQL Database Initialization
-- Execute this script in MySQL Workbench connected to localhost:3306
-- ====================================================================

-- 1. Authentication Service Database
CREATE DATABASE IF NOT EXISTS primehaven_auth_db;

-- 2. Property Service Database
CREATE DATABASE IF NOT EXISTS primehaven_property_db;

-- 3. Inquiry Service Database
CREATE DATABASE IF NOT EXISTS primehaven_inquiry_db;

-- 4. Visit Service Database
CREATE DATABASE IF NOT EXISTS primehaven_visit_db;

-- 5. Payment Service Database (Review 2)
CREATE DATABASE IF NOT EXISTS primehaven_payment_db;

-- Verify all 5 databases exist
SHOW DATABASES LIKE 'primehaven_%';
