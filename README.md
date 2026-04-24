# Quiz Leaderboard System 🏆

A robust backend integration system built for the **Bajaj Finserv Health JAVA Qualifier**. This application handles real-time data ingestion from distributed sources, implement idempotency through deduplication, and generates a verified leaderboard.

## 🚀 Overview

The system communicates with a validator API that simulates a multi-round quiz show. Key features include:

- **Distributed Polling**: Executes 10 sequential polling operations with a mandatory 5-second interval.
- **Data Idempotency**: Implements event deduplication using a composite key `(roundId + participant)` to ensure score accuracy despite duplicate API delivery.
- **Aggregation Engine**: Real-time score computation and sorting per participant.
- **Professional JSON Handling**: Utilizes the **Jackson Databind** library for secure and efficient JSON serialization/deserialization.

## 🛠️ Technical Stack

- **Language**: Java 11+
- **JSON Engine**: [Jackson](https://github.com/FasterXML/jackson-databind) (ObjectMapper)
- **HTTP Client**: `java.net.http.HttpClient` (Standard Java library)
- **Features Used**: 
    - Annotation-based DTO mapping (`@JsonIgnoreProperties`).
    - Java Streams for score aggregation and descending sort.

## 🏃 Setup & Execution

### Prerequisites
- JDK 11 or higher.
- Jackson JAR files (core, annotations, databind) OR a Maven/Gradle environment.

### Run (Manual)
If running manually, include the Jackson JARs in your classpath:
```bash
javac -cp ".;lib/*" QuizApp.java
java -cp ".;lib/*" QuizApp
```

### Logic Flow

```mermaid
graph TD
    A[Start] --> B[Loop 10 times]
    B --> C[Fetch Poll N]
    C --> D[Jackson Deserialization]
    D --> E[Extract Events]
    E --> F{Unique Event?}
    F -- Yes --> G[Add Score to Participant Map]
    F -- No --> H[Ignore Duplicate]
    G --> I[Wait 5s]
    H --> I
    I --> B
    B -- Complete --> J[Generate & Sort Leaderboard]
    J --> K[Submit via POST]
    K --> L[End]
```

## 📝 Key Data Structures

- `processedEvents`: A `HashSet<String>` storing `roundId_participant` to maintain uniqueness.
- `participantScores`: A `HashMap<String, Integer>` for efficient accumulation of total scores.
- `QuizResponse`, `Event`, `LeaderboardEntry`, `SubmissionRequest`: POJO classes (DTOs) for structured data mapping.

---
*Created as part of the Bajaj Finserv Health Internship Assignment.*
