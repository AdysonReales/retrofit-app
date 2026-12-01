# retrofit-app
android studio repository for application development 3 class


# Employee directory

A Spring Boot/MySQL API and the supplied Kotlin, Compose and Retrofit Android sample. The backend stores employee details and image URLs. The Android sample currently lists employee IDs and names; its image, detail, create and edit screens remain to be implemented.

## Start the backend

Requirements: Java 17, Maven, and MySQL 8. Start MySQL yourself, or start Docker Desktop and run `docker compose -f sbemplms/docker-compose.yml up -d`. The Compose database has a persistent named volume and development credentials `mysqluser` / `password` for `empldb`. It does not use or change the old `sbemplms/db` directory.

Configure `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables if your database differs from the defaults in `sbemplms/src/main/resources/application.yml`. The configured user needs access to the database; create `empldb` first if necessary. Hibernate updates the schema at startup. The bundled Compose credentials are for local development only.

From the repository root:

```powershell
mvn install -DskipTests
mvn -pl sbemplms spring-boot:run
```

The API listens on port 8080. In Postman, create a record with `PUT http://localhost:8080/api/employee`, `Content-Type: application/json`, and this body:

```json
{"name":"Alex Cruz","position":"Developer","email":"alex@example.com","description":"Backend team","imageUrl":"https://example.com/alex.jpg"}
```

Use a real publicly accessible image URL to see the image. `GET /api/employee` lists records, `GET /api/employee/{id}` retrieves one, and `POST /api/employee` updates one using the same body plus its numeric `id`. The create/update methods preserve the original sample API's conventions.

## Run the Android app

Open the `EmployeeApp` directory in Android Studio and allow Gradle sync to download the dependencies and Android SDK 35. Run it on an API 35 or later emulator. The default API address is `http://10.0.2.2:8080`, which points from the Android emulator to the computer running the backend. For a physical device, change `BASE_URL` in `EmployeeApp/app/src/main/java/com/gabriel/employeeapp/di/RetrofitClient.kt` to the computer's LAN address and ensure that the device can reach port 8080. The sample permits cleartext HTTP for local development; use HTTPS and restrict cleartext traffic before deployment.

The supplied sample fetches and displays IDs and names. An empty list or a connection error currently leaves the loading message on screen. The assignment's image, detail, create and edit screens are not yet implemented in this sample.
