CREATE DATABASE IF NOT EXISTS catalogdb;
CREATE USER IF NOT EXISTS 'cataloguser'@'%' IDENTIFIED BY 'catalogpass';
GRANT ALL PRIVILEGES ON catalogdb.* TO 'cataloguser'@'%';
FLUSH PRIVILEGES;
