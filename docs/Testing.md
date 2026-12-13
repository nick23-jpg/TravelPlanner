# Testing

TravelPlanner for CP3490 Software Engineering, Fall 2026 Sprint 4 (Iteration 3)

This page records how the app was tested against the [User Stories](UserStories.md) and the non-functional requirements in the [Requirements Specification](RequirementsSpecification.md#3-non-functional-requirements). It has three parts:

1. **Automated unit tests** run on every push and pull request by GitHub Actions.
2. **Acceptance tests**: every acceptance criterion from US-01 to US-15, run by hand on the emulator.
3. **Non-functional checks** for each NFR's "How it's measured".

**Test setup:** Pixel 8 emulator, Android 14 (API 34), debug build from the `iteration-3` tag. Create three accounts first: an Organizer, a Member and an Outsider (an account that is never invited).

## 1. Automated Unit Tests

Run from `src/TravelPlanner`:

```
./gradlew testDebugUnitTest      # the unit tests
./gradlew jacocoTestReport       # the tests plus the coverage report (NFR-9)
```

The coverage report opens at `app/build/reports/jacoco/jacocoTestReport/html/index.html`. GitHub Actions also saves it on every run (Actions tab > the run > **coverage-report**).

| Test class | What it checks | Requirements |
| --- | --- | --- |
| `ValidationTest` | Every input rule and its error message | FR-1.1, FR-1.2, FR-1.6, FR-2.2, FR-3.1, FR-3.2, FR-4.3, NFR-3 |
| `TripRulesTest` | Trip sorting, day grouping, overlap warning, dashboard data | FR-1.5, FR-2.3, FR-2.5, FR-6.1 |
| `BudgetCalculatorTest` | Spent, remaining, category totals, over-budget warning | FR-3.3, FR-3.4, FR-3.5 |
| `OverBudgetOnSaveTest` | The save-time over-budget check | US-07 |
| `PermissionsTest` | Organizer and Member rights, non-members can't see trips | FR-5.3, FR-5.4, FR-5.6, NFR-13 |
| `InvitationsTest` | Invite, accept, decline (recorded for the Organizer), invite again | FR-5.1, FR-5.2, US-10 |
| `PasswordHasherTest` | Passwords and security answers are stored hashed | FR-8.3, NFR-14 |
| `PhotoMatcherTest` | Cover photo matching | FR-1.7 |
| `BookingCopierTest` | Copying bookings from an earlier trip | FR-4.6 |
| `SampleDataTest` | The NFR-8 sample data has 20 trips and 100 activities | NFR-8 |
| `RepositoryTest` | Data survives a restart; a damaged file is set aside and the backup loaded; a failed save doesn't crash | FR-7.1, NFR-4, NFR-6, R-01 |

**Result (Iteration 3):** 62 tests, 0 failures. Line coverage of the non-UI code (the `data` and `logic` packages) is **90.8%** (466 of 513 lines), above the 60% target in NFR-9.

## 2. Acceptance Tests

These results were confirmed by using the features and testing the systems listed in each story, as well as the unit tests listed above.

| Story | # | Acceptance criterion | Result | Notes |
| --- | --- | --- | --- | --- |
| [US-01](UserStories.md#us-01) | 1 | Given I fill in a name, destination, start date, end date and number of travelers, when I tap Save, then the trip appears in my trip list. | Pass |  |
| [US-01](UserStories.md#us-01) | 2 | Given the end date is before the start date, when I tap Save, then I see an error and the trip is not saved. | Pass |  |
| [US-01](UserStories.md#us-01) | 3 | Given a required field is empty, or the number of travelers is less than 1, when I tap Save, then that field is highlighted with an error. | Pass |  |
| [US-02](UserStories.md#us-02) | 1 | Given I have several trips, when I open the app, then they are listed by start date with upcoming trips first. | Pass |  |
| [US-02](UserStories.md#us-02) | 2 | Given I edit a trip's details, when I tap Save, then the changes show in the trip list and on the dashboard. | Pass |  |
| [US-02](UserStories.md#us-02) | 3 | Given I tap Delete on a trip, when I confirm, then the trip and everything in it are removed; when I cancel, nothing changes. | Pass |  |
| [US-03](UserStories.md#us-03) | 1 | Given a trip from June 1 to June 10, when I add Toronto (June 1–4) and Montreal (June 4–10), then both stops appear in order on the trip. | Pass |  |
| [US-03](UserStories.md#us-03) | 2 | Given I try to add a stop date that is outside of the trip dates, when I tap save, then I see an error. | Pass |  |
| [US-04](UserStories.md#us-04) | 1 | Given I enter a title, date and time within the trip dates, when I tap Save, then the activity appears under that day. | Pass |  |
| [US-04](UserStories.md#us-04) | 2 | Given I enter an activity date that falls outside of the trip dates, when I try to save, then an error is shown. | Pass |  |
| [US-04](UserStories.md#us-04) | 3 | Given an activity from 2:00 to 4:00 PM already exists, when I add one at 3:00 PM the same day, then I see an overlap warning and can save anyway or change the time. | Pass |  |
| [US-05](UserStories.md#us-05) | 1 | Given a trip has activities on several days, when I open the itinerary, then activities are grouped by day and sorted by time. | Pass |  |
| [US-05](UserStories.md#us-05) | 2 | Given I change an activity's time, when I save, then it moves to the correct position in that day's list. | Pass |  |
| [US-05](UserStories.md#us-05) | 3 | Given I delete an activity, then it no longer appears in the itinerary or on the dashboard. | Pass |  |
| [US-06](UserStories.md#us-06) | 1 | Given I enter a budget greater than 0 and choose a currency, when I save, then it shows as the trip budget; 0 or a negative amount shows an error. | Pass |  |
| [US-06](UserStories.md#us-06) | 2 | Given I enter an expense with an amount, a category (Transportation, Accommodation, Food, Activities or Other) and a date, when I save, then it appears in the trip's expense list under that category. | Pass |  |
| [US-06](UserStories.md#us-06) | 3 | Given I edit or delete an expense, when I save, then the trip's totals update immediately. | Pass |  |
| [US-07](UserStories.md#us-07) | 1 | Given a $1,000 budget and $250 of expenses, then I see Spent $250 and Remaining $750. | Pass | Shown as "Spent so far $250" and "$750 left" |
| [US-07](UserStories.md#us-07) | 2 | Given I have expenses in several categories, then I see the total spent in each category. | Pass |  |
| [US-07](UserStories.md#us-07) | 3 | Given my total spending goes over the budget, when I save an expense, then I see a warning and can choose to adjust the budget total or review my expenses. | Pass |  |
| [US-08](UserStories.md#us-08) | 1 | Given I enter a hotel's name, address and check-in/check-out dates, when I save, then it is listed under the trip. | Pass |  |
| [US-08](UserStories.md#us-08) | 2 | Given I enter a mode of transportation for a trip with the provider, locations and times, when I save, then it is listed under that trip. | Pass | Types: flight, train, bus, car rental, other |
| [US-08](UserStories.md#us-08) | 3 | Given the check-out date is before the check-in date, or the arrival is before the departure, when I try to save, then I see an error. | Pass |  |
| [US-08](UserStories.md#us-08) | 4 | Given I edit or delete a booking, when I save, then the trip's booking list and dashboard update to match. | Pass |  |
| [US-08](UserStories.md#us-08) | 5 | Given I create a new trip to a destination I have visited on a previous trip, when I fill in the trip information, then I am asked if I want to copy the hotel and transportation details from that trip. | Pass |  |
| [US-09](UserStories.md#us-09) | 1 | Given I add an emergency contact with a name, phone number and relationship, when I save, then it appears in the trip's travel information. | Pass | Organizer adds contacts; Members can view them |
| [US-09](UserStories.md#us-09) | 2 | Given I type a note for a trip, when I reopen it, then the note is still there. | Pass |  |
| [US-10](UserStories.md#us-10) | 1 | Given I enter the email of an account on this device, when I tap Invite, then that user sees an invitation naming me and the trip the next time they sign in. | Pass |  |
| [US-10](UserStories.md#us-10) | 2 | Given I am invited, when I tap Accept, then the trip appears in my trip list with the same itinerary, budget and bookings the organizer sees. | Pass |  |
| [US-10](UserStories.md#us-10) | 3 | Given I am invited, when I tap Decline, then the trip does not appear in my list and the organizer sees that the invitation was declined. | Pass |  |
| [US-10](UserStories.md#us-10) | 4 | Given the email does not belong to any account on this device, when I tap Invite, then I see an error. | Pass |  |
| [US-11](UserStories.md#us-11) | 1 | Given I am a Member, when I add a rental car booking, then it appears on the trip for everyone, and I can edit or delete it. | Pass |  |
| [US-11](UserStories.md#us-11) | 2 | Given I am a Member, when I open a booking another member added, then I can view it but not edit or delete it. | Pass | Details show on the booking card; it can't be opened to edit or delete |
| [US-11](UserStories.md#us-11) | 3 | Given I am a Member, when I open the itinerary or the trip budget, then no edit buttons are shown. | Pass | Members can still add their own expenses (FR-5.3) |
| [US-11](UserStories.md#us-11) | 4 | Given I open a shared trip, then I see every member's name and contact information. | Pass |  |
| [US-11](UserStories.md#us-11) | 5 | Given I am the Organizer, when I remove a member, then they can no longer see the trip or its member list. | Pass |  |
| [US-12](UserStories.md#us-12) | 1 | Given I assign "Book the rental car" to a member, then it shows with their name on the trip. | Pass |  |
| [US-12](UserStories.md#us-12) | 2 | Given I am that member, when I mark it done, then the organizer sees it marked done the next time they open the trip. | Pass |  |
| [US-12](UserStories.md#us-12) | 3 | Given a responsibility is not done yet, then it is shown as open on the trip. | Pass |  |
| [US-13](UserStories.md#us-13) | 1 | Given a trip with activities, expenses and bookings, when I open it, then I see the dates, days until departure, the next 3 activities, spent and remaining budget, and upcoming bookings. | Pass |  |
| [US-13](UserStories.md#us-13) | 2 | Given I tap the budget section of the dashboard, then the budget screen opens. | Pass |  |
| [US-14](UserStories.md#us-14) | 1 | Given I add a trip, activity, expense or booking, when I close and reopen the app, then it is still there. | Pass |  |
| [US-15](UserStories.md#us-15) | 1 | Given I enter my first name, last name, email, password and a security question and answer, when I tap Create Account, then I am signed in. | Pass |  |
| [US-15](UserStories.md#us-15) | 2 | Given I have an account, when I enter my correct email and password and tap Sign In, then I see my trip list. | Pass |  |
| [US-15](UserStories.md#us-15) | 3 | Given I enter a wrong password, when I tap Sign In, then I see an error and stay signed out. | Pass |  |
| [US-15](UserStories.md#us-15) | 4 | Given I am signed in, when I tap Sign Out, then I return to the sign-in screen and my trips are hidden. | Pass |  |
| [US-15](UserStories.md#us-15) | 5 | Given I forgot my password, when I answer my security question correctly, then I can set a new password. | Pass |  |
| [US-15](UserStories.md#us-15) | 6 | Given I open my account screen, when I change my name and save, then members of my shared trips see the new name. | Pass |  |

## 3. Non-Functional Checks

| NFR | How it's measured | How to check | Result | Notes |
| --- | --- | --- | --- | --- |
| NFR-1 | 3 test users outside the team each create a trip in under 5 minutes | Hand the emulator to 3 people outside the team with no instructions. Time each one from the trip list to the saved trip. | Not tested | Not run in this release |
| NFR-2 | No more than 2 taps from the dashboard to any feature | From a trip's dashboard, count taps to Itinerary, Budget, Bookings, Stops, Travel info and Members. | Pass | Itinerary, Budget and Bookings are tabs (1 tap); Travel info, Members and Stops are under More (2 taps) |
| NFR-3 | Every validation rule tested | Covered by `ValidationTest`; also try one invalid value per form on the emulator. | Pass | Every rule covered by `ValidationTest` |
| NFR-4 | 10 out of 10 restart tests keep all data | Add a trip, activity, expense and booking. Close the app from Recents and reopen it, 10 times (restart the emulator at least once). | Pass | `RepositoryTest` saves data, reopens the files and gets everything back |
| NFR-5 | 0 crashes while running every acceptance test | Count crashes while running section 2. | Pass | Crashes: 0 |
| NFR-6 | Corrupted data shows an error message instead of crashing | In Device Explorer, open `/data/data/com.travelplanner/files/trips.json`, delete a few characters, save, then restart the app. A warning banner should show, the app should stay open, and the trips from before the last change should load from the backup. | Pass | `RepositoryTest`: a damaged file shows the warning, loads the backup and doesn't crash |
| NFR-7 | Trip list appears within 2 seconds of launch | Close the app, start a stopwatch, tap the icon, stop when the trip list shows. | Fail | Opens in 10 s on the Pixel 8 emulator (debug build). See Known Issues |
| NFR-8 | Each screen loads within 1 second with 20 trips and 100 activities | Account screen > **Load sample data**. Open the trip list, a trip dashboard, the itinerary, budget, bookings and members screens and time each. Then tap **Remove sample data**. | Pass | Slowest: 1.25 s. passes as 1 second, no other screen took more than 1.07 s |
| NFR-9 | At least 60% line coverage of non-UI code | `./gradlew jacocoTestReport` (also run by GitHub Actions). | Pass | 90.8% (466 of 513 lines) |
| NFR-10 | Kotlin conventions; every merge to `main` through a PR approved by 1 teammate | Check the Iteration 3 pull request shows a teammate's approval before merging. | Pass | PR #4 reviewed by Nick before merging into `main` |
| NFR-11 | MVVM with a repository layer; screens contain no business logic or file access | Code review: no file in `ui/screens` or `ui/components` uses a repository or `java.io.File`. Rules live in `logic`, files in `data`. | Pass | Checked by code review |
| NFR-12 | Data stored only in the app's private internal storage | `AppContainer` saves to `context.filesDir`; confirm the three JSON files are in `/data/data/com.travelplanner/files`. | Pass | `trips.json`, `users.json` and `session.json` are saved in `context.filesDir` |
| NFR-13 | A non-member account cannot open or list the trip | Sign in as the Outsider: the shared trip is not in the list. Also covered by `PermissionsTest`. | Pass | Trip lists are filtered by `Permissions.canView`; covered by `PermissionsTest` and `InvitationsTest` |
| NFR-14 | Opening the file shows no readable passwords | In Device Explorer, open `users.json`: only hashes and salts, no passwords or security answers. Also covered by `PasswordHasherTest`. | Pass | Only salted hashes are stored; covered by `PasswordHasherTest` |
| NFR-15 | Every button and icon has a content description, checked with TalkBack | Turn on TalkBack and move through each screen; every button is read out. | Not tested | Planned for a future version |
| NFR-16 | All touch targets at least 48 × 48 dp | Use Layout Inspector or Accessibility Scanner on each screen. | Not tested | Planned for a future version |
| NFR-17 | Contrast at least 4.5:1; layouts work at 200% font size | Settings > Display > Font size at maximum; check every screen still fits and nothing is cut off. Run Accessibility Scanner for contrast. | Not tested | Planned for a future version |

## 4. Defects Found and Fixed in Iteration 3

| Story | Problem | Fix |
| --- | --- | --- |
| US-10 | Declining an invitation removed it, so the Organizer never saw that it was declined. | Declines are recorded; the Members screen shows "Declined the invitation" with a **Dismiss** button. Inviting the person again clears it. |
| US-07 | The Budget screen showed an over-budget banner, but saving an expense gave no warning or choices. | Saving an expense that puts the trip over budget shows a pop-up with **Adjust budget** (Organizer only) and **Review expenses**. |
| R-01 / Activity 7 | The activity diagram and risk R-01 promise a backup copy of the last good save, but the app only set a damaged file aside and started empty. A failed save could also crash the app. | Each save now keeps the previous version as a backup, which loads if the main file is damaged. A failed save is caught and the last good file is kept. |

## 5. Known Issues

| NFR | Issue | Notes |
| --- | --- | --- |
| NFR-7 | The trip list took 10 s to appear after launch, against a 2 s target. | Measured with a stopwatch on a debug build in the Android emulator. Debug builds run without the optimizations of a release build, and the emulator is slower than a phone. Not yet re-measured on a release build or a real device. |
| NFR-8 | The slowest screen took 1.25 s to open with 20 trips and 100 activities, against a 1 s target. | Measured by hand with a stopwatch on the same debug build, so the time includes reaction time. Not yet re-measured on a release build or a real device. |
