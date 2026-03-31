#!/usr/bin/env bash
set -e
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<-EOSQL
    CREATE USER authuser WITH PASSWORD 'authpass';
    CREATE USER customeruser WITH PASSWORD 'customerpass';
    CREATE USER inventoryuser WITH PASSWORD 'inventorypass';
    CREATE USER orderuser WITH PASSWORD 'orderpass';

    CREATE DATABASE authdb OWNER authuser;
    CREATE DATABASE customerdb OWNER customeruser;
    CREATE DATABASE inventorydb OWNER inventoryuser;
    CREATE DATABASE orderdb OWNER orderuser;
EOSQL
