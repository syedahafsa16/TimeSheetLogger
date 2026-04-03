# TimeSheetLogger 🕒

A JavaFX application for managing employee timesheets, project assignments, and administrative reporting.

## 🚀 Features
* **User Dashboard:** View assigned projects and log daily working hours.
* **Admin Portal:** Generate reports and monitor employee productivity.
* **Internal Messaging:** Communicate within the app regarding project updates.
* **Visual Analytics:** Bar charts and Pie charts for data visualization.

## 🛠️ Tech Stack
* **Language:** Java 25
* **Framework:** JavaFX
* **Database:** MySQL 8.0
* **IDE:** IntelliJ IDEA

## ⚙️ Database Setup
To get the application running, you must set up the local MySQL database:
1. Open MySQL Workbench.
2. Navigate to `src/main/resources/sql/database_setup.sql`.
3. Run the entire script to create the `role_app` schema and necessary tables.
4. (Optional) Run the seed data section at the bottom of the script for testing.

## 🏃 How to Run
1. Ensure you have the **MySQL Connector/J** library added to your project dependencies.
2. Update the credentials in `src/main/java/app/util/DBConnection.java` to match your local MySQL `root` password.
3. Run `MainApp.java` to launch the application.

## 👥 Contributors
* Syeda Hafsa
* Neha Parveen
* T.Akshara