# TravelPlanner

TravelPlanner is an offline Android app for planning trips alone or in a group: itineraries, budgets and expenses, accommodation and transportation, and shared trips between accounts on the same device.

**Course:** CP3490 Software Engineering, Fall 2026 · College of the North Atlantic
**Instructor:** Lori Hogan

## Team

- Hanson Agumbah
- Dominique Badibanga
- Oluwadamilare Oladipo

## Problem Statement
Travelers often use multiple applications to organize destinations, activities, accommodations, schedules, and expenses, making trip planning difficult to manage in one place. A travel planner application will be developed to centralize trip planning by allowing users to create itineraries, track budgets and expenses, and organize travel information, with support for planning trips with family or friends.

## Application Context
The travel planner software will assist users in planning and organizing their trips by allowing them to create, view, and manage trip details. It will include features such as trip management, itinerary planning, budget and expense tracking, accommodation and transportation details, group coordination, and travel information. The app runs fully offline and stores all data, including user accounts, in JSON files on the device.

## Stakeholder Analysis
The primary stakeholders are **travelers** and **group organizers**, who will use the application to organize destinations, activities, accommodations, schedules, and expenses.

**Families and groups of friends** are secondary stakeholders who may use shared itineraries and budget tracking.

**Travel service providers**, such as hotels, airlines, and tour operators, are indirect stakeholders because users may add their services to trip plans, but they will not directly interact with the system.

The **project team and instructor/evaluator** are responsible for developing, testing, and assessing the application.

## Key Features
The application will have:

- **Trip Creation:** Create trips with destinations, dates, and basic details, including multi-stop trips.
- **Itinerary Builder / Tracker:** Add and organize activities, locations, and events by date and time.
- **Budget and Expense Tracking:** Set a trip budget and track expenses by category.
- **Accommodation & Transportation:** Store hotel, flight, rental, and other travel details.
- **Travel Information:** Store travel notes and emergency contacts for each trip.
- **Group Planning:** Invite other accounts to a trip, with Organizer and Member roles and assigned responsibilities.
- **Trip Dashboard:** Provide a simple overview of the itinerary, budget, and important trip information.
- **User Accounts:** Local accounts on the device, with personal information and a list of the user's trips.

## Documentation

| Document | Contents |
| --- | --- |
| [Product Vision](docs/ProductVision.md) | Who the app is for, goals, scope and success measures |
| [Requirements Specification](docs/RequirementsSpecification.md) | Functional and non-functional requirements |
| [User Stories](docs/UserStories.md) | User stories with acceptance criteria and story points |
| [Product Backlog](docs/ProductBacklog.md) | Prioritized backlog traced to user stories and requirements |
| [Risk Roster](docs/RiskRoster.md) | Project risks with probability, impact and mitigation |
| [Testing](docs/Testing.md) | Unit tests, coverage, acceptance tests and non-functional checks |
| [Sprint History](docs/SprintHistory.md) | What each sprint delivered, and the final retrospective |
| [Use Case Diagram](docs/UseCaseDiagram.xml) | Actors and use cases (open in [draw.io](https://app.diagrams.net)) |
| [Activity Diagrams](docs/ActivityDiagrams.xml) | Main user flows (open in [draw.io](https://app.diagrams.net)) |
| [UI Mockups](https://www.figma.com/design/URfuMqbdEvlLTRCETfWV90) | Figma mockups of every screen |

## Running the App

1. Install [Android Studio](https://developer.android.com/studio) (it includes the JDK and Android SDK).
2. Clone this repository and open the `src/TravelPlanner` folder in Android Studio.
3. Let Gradle sync, then create an emulator (we used a Pixel 8 with Android 14, API 34). The app needs Android 8.0 (API 26) or newer.
4. Press **Run**. Create an account to start; to try group planning, create a second account, then sign out and in to switch between them.

To fill the app with test data, open the Account screen and tap **Load sample data** (20 trips, 100 activities). **Remove sample data** deletes only those trips.

## Running the Tests

From `src/TravelPlanner`:

```
./gradlew testDebugUnitTest      # unit tests
./gradlew jacocoTestReport       # unit tests plus the coverage report
```

On Windows use `gradlew.bat`. The coverage report is at `app/build/reports/jacoco/jacocoTestReport/html/index.html`. GitHub Actions builds the app, runs the tests and saves the test report, coverage report and debug APK on every push and pull request.

## Architecture

The app follows MVVM with a repository layer (NFR-11):

- `data`: the data classes and the repositories, the only code that reads and writes the JSON files (`users.json`, `trips.json`, `session.json`) in the app's private storage.
- `logic`: the rules (validation, budget totals, permissions, invitations, itinerary order and overlaps, password hashing). Plain Kotlin with no Android code, so it is unit tested.
- `ui`: `AuthViewModel` and `TripViewModel`, which check permissions and save through the repositories, and the Jetpack Compose screens, which only display data and call the ViewModels.

## Iterations

| Tag | Sprint | What it delivered |
| --- | --- | --- |
| `iteration-1` | Sprint 3 | First working app: trips, itinerary with overlap warning, budget and expenses, saved as JSON |
| `iteration-2` | Sprint 3 | Accounts, group planning (invitations, roles, responsibilities), bookings, dashboard, stops, cover photos, travel information, unit tests and CI |
| `iteration-3` | Sprint 4 | Remaining acceptance criteria (declined invitations, save-time over-budget warning), backup copy of saved data, sample data for performance testing, coverage report, testing documentation |

## Technologies Used

- Kotlin
- Android Studio
- Jetpack Compose
- kotlinx.serialization
- JSON
- Figma
- Git and GitHub
- JUnit
- Claude AI

## Use of AI Tools

With our instructor's approval, we used Claude AI to help plan the project and fine-tune its documentation, including the requirements, user stories, product backlog and risk roster. We also used it to help write, test and review the app's code. The team reviewed, edited and approved all content, tested every change, and made the final decisions on scope, priorities and design.

## Scrum Process

This project follows Scrum practices using:

- GitHub Issues
- GitHub Projects
- Pull Requests
- Sprint Reviews
- Sprint Retrospectives

## Repository Structure

<pre>
TravelPlanner/
├── README.md
├── .github/workflows/android.yml   build, unit tests and coverage on every push
├── docs/
│   ├── ProductVision.md
│   ├── RequirementsSpecification.md
│   ├── UserStories.md
│   ├── ProductBacklog.md
│   ├── RiskRoster.md
│   ├── Testing.md
│   ├── SprintHistory.md
│   ├── UseCaseDiagram.xml
│   └── ActivityDiagrams.xml
└── src/TravelPlanner/               Android Studio project
    └── app/src/
        ├── main/java/com/travelplanner/
        │   ├── data/                models, JSON storage, repositories
        │   ├── logic/               rules and calculations
        │   └── ui/                  ViewModels, screens, components, theme
        └── test/java/com/travelplanner/   JUnit tests
</pre>
