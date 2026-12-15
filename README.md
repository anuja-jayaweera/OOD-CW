# Urban Wildlife Rescue Coordination System

A Java-based, console-driven application for managing urban wildlife rescue incidents and coordinating rescue teams. The system records reports involving birds, reptiles, and mammals, calculates incident priorities, identifies suitable rescue teams, tracks assignments, and generates summary reports.

## Overview

The application models a wildlife rescue coordination workflow:

1. A user reports an incident with the animal category, number of animals, condition, location, immediate-danger status, special requirements, and reporter contact details.
2. The system calculates a priority score and classifies the incident as `LOW`, `MEDIUM`, `HIGH`, or `CRITICAL`.
3. The system searches for teams that match the animal category, required skills, special equipment, and availability.
4. Suitable teams are ordered by workload, with the least busy team first.
5. A coordinator can assign a team to an incident and mark an assigned incident as completed.
6. Incident and team information can be saved to CSV files and used to generate summary reports.

The application also includes a concurrency demonstration that processes multiple reports, recalculates priorities, and searches for teams using a thread pool.

## Features

- **Incident Management:** Report, retrieve, list, assign, and complete rescue incidents.
- **Animal Modelling:** Supports birds, reptiles, and mammals through an abstract `Animal` class and concrete subclasses.
- **Priority Calculation:** Calculates incident priority using animal condition, immediate danger, animal count, animal risk weight, and location risk.
- **Priority Classification:** Categorizes incidents into LOW, MEDIUM, HIGH, and CRITICAL priority levels.
- **Team Matching:** Identifies suitable rescue teams based on animal category, required skills, equipment, and availability.
- **Workload Management:** Prioritizes teams with fewer active assignments.
- **Team Capacity Tracking:** Prevents teams from exceeding their configured incident capacity.
- **CSV Data Persistence:** Loads and saves team and incident information.
- **Report Generation:** Generates text reports grouped by incident status.
- **Exception Handling:** Uses custom exceptions to handle invalid inputs, missing information, and unavailable teams.
- **Concurrent Processing:** Uses Java concurrency utilities to process multiple operations simultaneously.
- **Unit Testing:** Includes JUnit 5 test cases for core application functionality.

## Technologies Used

| Technology | Purpose |
|---|---|
| Java | Core application development |
| IntelliJ IDEA | Development environment |
| JUnit 5 | Unit testing |
| CSV | Data storage and persistence |
| Java Concurrency API | Multithreading and parallel processing |

## Object-Oriented Programming Concepts

This project demonstrates several fundamental Object-Oriented Programming (OOP) concepts:

- **Abstraction:** Implemented through the abstract `Animal` class.
- **Inheritance:** Concrete animal classes inherit from the `Animal` superclass.
- **Polymorphism:** Different animal types provide their own implementations of shared behaviours.
- **Encapsulation:** Data and related operations are organized within classes.
- **Composition:** Application components work together through object relationships.
- **Enums:** Used to represent predefined states and categories.
- **Records:** Used to represent structured report request data.
- **Custom Exceptions:** Implements a dedicated exception hierarchy for application-specific errors.

## Project Structure

```text
CW-OOD/
│
├── src/
│   │
│   ├── Main.java
│   ├── Animal.java
│   ├── Bird.java
│   ├── Mammal.java
│   ├── Reptile.java
│   │
│   ├── Condition.java
│   ├── Equipment.java
│   ├── IncidentStatus.java
│   ├── PriorityLevel.java
│   ├── TeamStatus.java
│   │
│   ├── ReportRequest.java
│   ├── RescueIncident.java
│   ├── RescueTeam.java
│   │
│   ├── PriorityCalculator.java
│   ├── TeamMatcher.java
│   ├── IncidentManager.java
│   ├── RescueCoordinator.java
│   │
│   ├── FileManager.java
│   ├── ConcurrentProcessor.java
│   │
│   └── Exceptions/
│       ├── RescueException.java
│       ├── DuplicateIncidentException.java
│       ├── FileOperationException.java
│       ├── InvalidAnimalTypeException.java
│       ├── InvalidCsvDataException.java
│       ├── InvalidPriorityException.java
│       ├── InvalidTeamException.java
│       ├── MissingEquipmentException.java
│       ├── MissingLocationException.java
│       └── TeamUnavailableException.java
│
├── test/
│   ├── AnimalTest.java
│   ├── ConcurrentProcessorTest.java
│   ├── EnumsTest.java
│   ├── EquipmentTest.java
│   ├── ExceptionsTest.java
│   ├── FileManagerTest.java
│   ├── IncidentManagerTest.java
│   ├── PriorityCalculatorTest.java
│   ├── ReportRequestTest.java
│   ├── RescueCoordinatorTest.java
│   ├── RescueIncidentTest.java
│   ├── RescueTeamTest.java
│   ├── TeamMatcherTest.java
│   └── TestFixtures.java
│
├── data/
│   ├── teams.csv
│   ├── incidents.csv
│   └── report.txt
│
├── .idea/
├── .gitignore
└── CW-OOD.iml
```

### Main Components

| Component | Description |
|---|---|
| `Main.java` | Application entry point. Handles the console menu and user interactions. |
| `Animal.java` | Abstract superclass representing animals. |
| `Bird.java` | Represents bird-related rescue incidents. |
| `Mammal.java` | Represents mammal-related rescue incidents. |
| `Reptile.java` | Represents reptile-related rescue incidents. |
| `ReportRequest.java` | Represents incoming wildlife rescue reports. |
| `RescueIncident.java` | Stores rescue incident information, priority, and assignment details. |
| `RescueTeam.java` | Manages rescue team information, skills, equipment, availability, and capacity. |
| `PriorityCalculator.java` | Calculates and classifies incident priority scores. |
| `TeamMatcher.java` | Identifies suitable rescue teams based on incident requirements. |
| `IncidentManager.java` | Manages incidents, teams, and core application operations. |
| `RescueCoordinator.java` | Handles team assignments and incident completion. |
| `FileManager.java` | Handles CSV data loading, saving, and report generation. |
| `ConcurrentProcessor.java` | Demonstrates concurrent processing using Java concurrency utilities. |

### Exceptions

The `Exceptions/` directory contains custom exceptions used throughout the application.

These include:

- `RescueException`
- `DuplicateIncidentException`
- `FileOperationException`
- `InvalidAnimalTypeException`
- `InvalidCsvDataException`
- `InvalidPriorityException`
- `InvalidTeamException`
- `MissingEquipmentException`
- `MissingLocationException`
- `TeamUnavailableException`

These exceptions help provide structured error handling for different application scenarios.

### Test Directory

The `test/` directory contains JUnit 5 test classes covering the application's core functionality.

Tests are provided for:

- Animal models
- Incident management
- Priority calculation
- Rescue team management
- Team matching
- File operations
- Exception handling
- Concurrent processing
- Coordinator operations

### Data Directory

The `data/` directory contains the files used for application data persistence.

| File | Description |
|---|---|
| `teams.csv` | Stores rescue team information. |
| `incidents.csv` | Stores wildlife rescue incident information. |
| `report.txt` | Contains generated rescue summary reports. |

## Getting Started

### Prerequisites

- Java Development Kit (JDK) 16 or later.
- IntelliJ IDEA (recommended).
- JUnit 5 dependencies for running the test suite.

### Clone the Repository

Open your terminal and execute:

```bash
git clone https://github.com/anuja-jayaweera/OOD-CW.git
```

Navigate into the project directory:

```bash
cd OOD-CW
```

### Run the Application Using IntelliJ IDEA

1. Open IntelliJ IDEA.
2. Select **Open** and choose the cloned project directory.
3. Configure the project SDK to JDK 16 or later.
4. Ensure the `src` directory is configured as a source directory.
5. Ensure the `test` directory is configured as a test source directory.
6. Open `Main.java` inside the `src` directory.
7. Run the `main()` method.

### Run Using the Terminal

From the project root directory, compile the Java source files:

```bash
javac -d out src/*.java src/Exceptions/*.java
```

Run the application:

```bash
java -cp out Main
```

**Note:** Run the application from the project root directory because the application uses relative paths to access files inside the `data/` directory.

## Application Menu

The application provides a console-based menu for managing wildlife rescue operations.

| Option | Functionality |
|---|---|
| 1 | Report a wildlife rescue incident |
| 2 | View incidents ordered by priority |
| 3 | Register a rescue team |
| 4 | Search for suitable teams and assign a team |
| 5 | Mark an assigned incident as completed |
| 6 | Generate a rescue report |
| 7 | Run the concurrency demonstration |
| 0 | Save data and exit |

## Concurrency Implementation

The application demonstrates Java concurrency concepts through the `ConcurrentProcessor` class.

The implementation uses:

- `ExecutorService`
- `Callable`
- `Future`
- `CompletableFuture`
- `ConcurrentHashMap`
- `AtomicInteger`
- Synchronization

These mechanisms allow selected operations to be processed concurrently while managing shared application data.

## Testing

The project uses **JUnit 5** for unit testing.

The test suite covers different application components, including:

- Domain models
- Priority calculations
- Team matching
- Incident management
- File operations
- Exception handling
- Concurrent processing

JUnit 5 dependencies must be configured in IntelliJ IDEA before executing the tests.

## Author
**Anuja Jayaweera**


## Repository

[GitHub Repository – OOD-CW](https://github.com/anuja-jayaweera/OOD-CW)
