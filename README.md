# GharKharch

An Android app for Pakistanis working abroad who send money to their families in Pakistan. It records transfers and family spending, compares sending services, and shows monthly reports.

> GharKharch only keeps records. It does not send or receive money.

## Features

- Animated splash screen
- Sender and Family Member roles
- Dashboard with SAR to PKR rate, total sent, total spent and remaining balance
- Forms to add transfers and expenses, with input validation
- History list with month filter, edit, and swipe to delete with Undo
- Service comparison, ranked by PKR received after fees
- Monthly reports: spending by category, sent vs spent, best savings month and top spending place
- Notifications for saved entries, 80% spending warning and monthly reminder

## Tech Stack

| Area | Used |
|---|---|
| Language | Kotlin |
| UI | XML layouts, Material 3, ViewBinding |
| Navigation | Intents |
| Storage | SharedPreferences with Gson (JSON) |
| Lists | RecyclerView, ListAdapter, DiffUtil |
| Charts | MPAndroidChart |
| Reminders | Notifications, WorkManager |

## Screens

| Activity | Purpose |
|---|---|
| `SplashActivity` | App intro |
| `RoleActivity` | Choose a role and enter a name |
| `DashboardActivity` | Summary and shortcuts |
| `AddTransferActivity` | Record money sent |
| `AddExpenseActivity` | Record money spent |
| `HistoryActivity` | View, edit and delete records |
| `CompareActivity` | Compare sending services |
| `ReportsActivity` | Charts and monthly summary |

## Course Requirements

| Requirement | How it is met |
|---|---|
| At least 3 screens | 8 Activities |
| Navigation | Intents |
| Data storage | SharedPreferences |
| List display | RecyclerView |
| User interaction | Forms, buttons, dialogs |
| Advanced feature | Notifications |

## Getting Started

1. Install Android Studio.
2. Clone or download this project.
3. Open the project folder and wait for Gradle sync to finish.
4. Run it on an emulator or Android phone.
5. On Android 13 or later, allow notifications when asked.

## How to Use

1. Choose **Sender** and add a transfer.
2. Switch to **Family Member** and add expenses.
3. Open **History** to review records.
4. Open **Reports** to see monthly results.

## Limitations

- Data stays on one device, so both roles share the same phone.
- Uninstalling the app or clearing its data deletes all records.
- Comparison rates and fees are sample data. Check with the provider before sending money.

## Future Improvements

- Sync between family members using Firebase
- Live exchange rates from an API
- Urdu language support
- Receipt photos using the camera
