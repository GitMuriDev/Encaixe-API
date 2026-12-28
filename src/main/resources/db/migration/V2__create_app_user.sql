CREATE TABLE app_user (
                         id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                         company_id BIGINT NOT NULL REFERENCES company,
                         name  VARCHAR(100) NOT NULL,
                         email VARCHAR(255)  NOT NULL UNIQUE,
                         password_hash VARCHAR(255) NOT NULL,
                         role varchar(20) NOT NULL CHECK (role IN ('OWNER', 'PROFESSIONAL', 'CUSTOMER'))
);