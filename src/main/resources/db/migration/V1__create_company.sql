CREATE TABLE company (
                         id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                         name  VARCHAR(100) NOT NULL,
                         timezone VARCHAR(50)  NOT NULL
);

