# Banking Microservices — Requirements (transcribed from the technical test)

Source: technical test "Prueba Técnica/Práctica — Arquitectura Microservicio" (9 screenshots). Transcribed verbatim where values matter.

## General indications
- Apply good practices: Clean Code, Clean Architecture, design patterns (e.g. Repository). Graded.
- Entities managed with JPA.
- Exception handling is required.
- At least one unit test.
- Solution must deploy and run in Docker.
- Will be defended in a technical interview.

## Tools
- Java position → Java Spring Boot.
- Relational database.
- Postman v9.13.2 (API validator) / Karate DSL.

## Microservices
- Two microservices: (Cliente, Persona) and (Cuenta, Movimientos), with **asynchronous communication** between them.
- Must deliver F1–F5; F6 desirable. Max score: F6 and F7.
- Must contemplate (not necessarily implement): performance, scalability, resilience.
- REST verbs: GET, POST, PUT, PATCH, DELETE where applicable.

## Entities
- **Persona**: nombre, género, edad, identificación, dirección, teléfono. Has a PK.
- **Cliente**: entity that **inherits from Persona**. Has clienteid, contraseña, estado. Unique key (PK).
- **Cuenta**: número cuenta, tipo cuenta, saldo inicial, estado. Unique key.
- **Movimientos**: fecha, tipo movimiento, valor, saldo. Unique key.

## Features
- **F1**: CRUD on Cliente. CRU on Cuenta and Movimiento. Endpoints: `/cuentas`, `/clientes`, `/movimientos`.
- **F2**: Movement values can be positive or negative. A movement updates the available balance. Transactions are recorded.
- **F3**: A movement without enough balance must alert with the message **"Saldo no disponible"**. Choose the best way to capture and show the error.
- **F4**: Report "Estado de cuenta" by date range and client. Contains associated accounts with balances and movement detail. Endpoint: `/reportes?fecha=rango fechas & cliente`. Returns JSON.
- **F5**: One unit test for the domain entity Cliente.
- **F6**: One integration test.
- **F7**: Deployment in containers.

## Use cases (guide; more fields allowed)
1. Customers: Jose Lema (Otavalo sn y principal, 098254785, 1234, True); Marianela Montalvo (Amazonas y NNUU, 097548965, 5678, True); Juan Osorio (13 junio y Equinoccial, 098874587, 1245, True).
2. Accounts: 478758 Ahorros 2000 True Jose Lema; 225487 Corriente 100 True Marianela Montalvo; 495878 Ahorros 0 True Juan Osorio; 496825 Ahorros 540 True Marianela Montalvo.
3. New account: 585545 Corriente 1000 True Jose Lema.
4. Movements: 478758 withdrawal 575; 225487 deposit 600; 495878 deposit 150; 496825 withdrawal 540.
5. Movement listing by dates x user:
   - 10/2/2022 Marianela Montalvo 225487 Corriente 100 True 600 → 700
   - 8/2/2022 Marianela Montalvo 496825 Ahorros 540 True -540 → 0

Example JSON:
```json
{"Fecha":"10/2/2022","Cliente":"Marianela Montalvo","Numero Cuenta":"225487","Tipo":"Corriente","Saldo Inicial":100,"Estado":true,"Movimiento":600,"Saldo Disponible":700}
```

## Deliverables
- DB script with entities and schema named `BaseDatos.sql`.
- Postman collection JSON (`http://{servidor}:{puerto}/api/{metodo}...{Parámetros}`).
- Karate tests inside the Java project, executed together with all tests.
- Public GitHub repository; also a .zip/.rar.
- Must run in Docker; deployment instructions in README.
