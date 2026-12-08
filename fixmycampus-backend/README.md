# FixMyCampus – Smart Campus Issue Reporting and Resolution Management System (Backend)

## Overview
Backend REST API built with **Java 21**, **Spring Boot 3.4**, **Spring Security + JWT**, **Spring Data JPA**, **MySQL**, and **ZXing** QR code generation.

## Environment Variables
Set the following before running in IntelliJ IDEA:
- `DB_URL` (default: `jdbc:mysql://localhost:3306/fixmycampus_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`)
- `DB_USERNAME` (default: `root`)
- `DB_PASSWORD` (default: `root`)
- `JWT_SECRET` (Base64-encoded secret string)
- `JWT_EXPIRATION_MS` (default: `86400000`)
- `UPLOAD_DIR` (default: `uploads`)

## Running in IntelliJ IDEA
1. Ensure MySQL Server is running and create database `fixmycampus_db` (or allow auto-creation via `DB_URL`).
2. Open `pom.xml` in IntelliJ IDEA and sync Maven dependencies.
3. Configure environment variables in your Run Configuration for `FixMyCampusApplication`.
4. Run `FixMyCampusApplication`.
