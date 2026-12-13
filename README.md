# VProfile (v3)

Multi-tier Java web application used in the **Decoding DevOps** course.

## Prerequisites
- JDK 21 (LTS)
- Maven 3.9
- MySQL 8.4 (LTS)

## Technologies / service versions

| Tier            | Service      | Version            | Host (Vagrant) |
|-----------------|--------------|--------------------|----------------|
| Web / proxy     | Nginx        | distro package     | web01          |
| Application     | Tomcat       | 11.0.x             | app01          |
| Runtime         | Java         | 21 (LTS)           | app01          |
| Message broker  | RabbitMQ     | 4.x                | rmq01          |
| Cache           | Memcached    | 1.6.x              | mc01           |
| Database        | MySQL        | 8.4 (LTS)          | db01           |

Application stack: Spring Framework 7.1, Spring Security 7.2, Spring Data JPA 4.2,
Hibernate 7.4, JSP/JSTL 3.0 (Jakarta EE 11), built as a WAR with Maven.

## Build & test
```
mvn clean install        # builds target/vprofile-v2.war and runs unit tests
mvn test                 # unit tests + JaCoCo report in target/site/jacoco/
mvn checkstyle:checkstyle
```

## Database
- SQL dump file: `src/main/resources/db_backup.sql`
- Import it into the `accounts` database:
  > mysql -u <user_name> -p accounts < src/main/resources/db_backup.sql

Default login: `admin_vp` / `admin_vp`

## Configuration
Service hostnames and credentials are in `src/main/resources/application.properties`
(`db01`, `mc01`, `rmq01`).
