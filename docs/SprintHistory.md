# Sprint History and Retrospective

TravelPlanner for CP3490 Software Engineering, Fall 2026

The project followed the course's 8-week Scrum schedule: a setup week, then four sprints, each ending with a review and planning for the next sprint.

## Sprints

| Sprint | Dates | Goal | Delivered | Evidence |
| --- | --- | --- | --- | --- |
| Setup | Sept 22 – Oct 12 | Vision, requirements and backlog | Product Vision, Requirements Specification, User Stories, Product Backlog and Risk Roster in this repository | [Commit history](https://github.com/nick23-jpg/TravelPlanner/commits/main) |
| Sprint 1 | Oct 13 – 26 | Settle the design and scope | Decided on a fully offline app with local JSON files and no backend; group planning works between accounts on one device. Requirements, risks and backlog (cut to 15 items) updated to match. | [Requirements Specification](RequirementsSpecification.md), [Product Backlog](ProductBacklog.md) |
| Sprint 2 | Oct 27 – Nov 9 | UML models | Use case diagram and eight activity diagrams | [Use Case Diagram](UseCaseDiagram.pdf), [Activity Diagrams](ActivityDiagrams.pdf) |
| Sprint 3 | Nov 10 – 30 | Mock UI and a working app | [Figma mockups](https://www.figma.com/design/URfuMqbdEvlLTRCETfWV90) of every screen; project setup ([PR #1](https://github.com/nick23-jpg/TravelPlanner/pull/1)); Iteration 1: trips, itinerary, budget, JSON storage ([PR #2](https://github.com/nick23-jpg/TravelPlanner/pull/2), tag `iteration-1`); Iteration 2: accounts, group planning, bookings, dashboard, stops, travel information, unit tests and CI ([PR #3](https://github.com/nick23-jpg/TravelPlanner/pull/3), tag `iteration-2`). All 15 backlog items built. | Pull requests [#1](https://github.com/nick23-jpg/TravelPlanner/pull/1), [#2](https://github.com/nick23-jpg/TravelPlanner/pull/2), [#3](https://github.com/nick23-jpg/TravelPlanner/pull/3) |
| Sprint 4 | Dec 1 – 7 | Finish, test and demonstrate | Final demonstration. Testing against every acceptance criterion and NFR. Iteration 3: the last acceptance criteria of US-07 and US-10, sample data for NFR-8, coverage report for NFR-9, backup copy for saved data (R-01), documentation brought up to date (tag `iteration-3`). | [Testing](Testing.md) |

**Velocity:** all 65 story points in the [Product Backlog](ProductBacklog.md) were completed. Sprints 1 and 2 were spent on design and UML, so the backlog items were built in Sprints 3 and 4.

## Final Retrospective

### What went well

- **Choosing a fully offline app early.** Dropping the backend in Sprint 1 removed the biggest technical risk and let group planning work between accounts on one device.
- **Clear structure.** MVVM with a repository layer kept the rules in plain Kotlin classes, so they could be unit tested without an emulator (62 tests, over 90% coverage of non-UI code).
- **Traceability.** Every backlog item links to a user story and its requirements, which made it straightforward to check the app against the acceptance criteria in Sprint 4.
- **Automation.** GitHub Actions builds the app and runs the tests on every push, so a broken build shows up straight away.
- **Mockups first.** The Figma mockups settled the screens before coding started, which sped up building the UI.

### What didn't go well

- **Coding started late.** The first app code was committed on Nov 11, so most of the implementation was packed into Sprint 3.
- **Uneven code contributions.** Most app code was committed from one account (risk R-08).
- **Large commits and pull requests.** Each iteration arrived as one big commit, which made reviews harder, and PR #3 has no recorded teammate approval (NFR-10).
- **Performance targets missed in testing.** Launch time (NFR-7) and screen times with sample data (NFR-8) were over target on a debug build in the emulator.
- **Acceptance criteria checked late.** Two criteria (the declined invitation in US-10 and the save-time warning in US-07) were missed until the Sprint 4 check.

### What we would do differently

- Start a small vertical slice of code in Sprint 1, alongside the documentation.
- Split each feature into small commits and pull requests, each owned and reviewed by a different team member.
- Check each item against its acceptance criteria before marking it done, not at the end.
