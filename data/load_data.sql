CREATE DATABASE LAB3_CLEAN;

\c lab3_clean;

CREATE TABLE Movies (
    movieId CHAR(9) PRIMARY KEY,
    title CHAR(30)
);

CREATE TABLE People (
    personId CHAR(10) PRIMARY KEY,
    name CHAR(105)
);

CREATE TABLE WorkedOn (
    movieId CHAR(9),
    personId CHAR(10),
    category CHAR(20)
);

COPY People(personId, name)
FROM '/Users/chaitanya/Desktop/dbms/buffermanager/data_files/people.csv'
DELIMITER ','
CSV;

COPY Movies(movieId, title)
FROM '/Users/chaitanya/Desktop/dbms/buffermanager/data_files/movies.csv'
DELIMITER ','
CSV;
COPY WorkedOn(movieId, personId, category)
FROM '/Users/chaitanya/Desktop/dbms/buffermanager/data_files/workedon.csv'
DELIMITER ','
CSV;



