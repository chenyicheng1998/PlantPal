# PlantPal – Technical Documentation

**Course:** Mobile Application Development Project
**Institution:** Metropolia University of Applied Sciences
**Year:** 2026

## 1. Application Architecture

We developed PlantPal using Kotlin and Jetpack Compose, following the Model–View–ViewModel (MVVM) architecture.

We wanted to keep the UI separate from the application logic so that team members could work on different features without affecting other parts of the application too much. This also made testing and debugging easier throughout the sprints.

```text
Jetpack Compose UI
        |
    ViewModels
        |
  Repositories / Domain Logic
        |
  Room / DataStore / Web APIs
```

The ViewModels manage screen states and communicate with repositories to access data. Calculations and validation are kept in the domain layer, where they can be tested independently of the Android UI.

We use Kotlin Coroutines, Flow and StateFlow to handle asynchronous operations and update the UI when data changes.

## 2. Project Structure

The main application package is `com.example.plantpal`.

| Package | Purpose |
| --- | --- |
| `ui` | Screens, ViewModels, navigation and theme |
| `data` | Local database and repositories |
| `data.ai` | Gemini API integration |
| `data.remote` | Wikipedia API integration |
| `domain` | Calculations, validation and plant care logic |
| `sensor` | Phone light sensor |
| `ble` | Bluetooth sensor communication |
| `reminder` | Background tasks and notifications |
| `util` | Photo storage and image processing |

`MainActivity.kt` is the application's entry point, and navigation between screens is managed in `PlantPalNavHost.kt`.

## 3. Database and Persistence

We chose Room to store plant information and care history locally. This allows users to manage their plants even without an internet connection.

- Database name: `plantpal.db`
- Database version: 3
- Database access: `PlantDao` and `CareLogDao`
- Repository: `PlantRepository`

The database contains two tables: `plants` and `care_logs`.

### Plant Entity

Table: `plants`

| Field | Type | Description |
| --- | --- | --- |
| id | Long | Auto-generated primary key |
| name | String | Plant name |
| wateringIntervalDays | Int | Watering frequency |
| lightNeed | LightNeed | LOW, MEDIUM or BRIGHT |
| createdDate | LocalDate | Date the plant was added |
| fertilizingIntervalDays | Int | Fertilizing frequency, default 30 days |
| photoPath | String? | Optional local photo path |

### CareLog Entity

Table: `care_logs`

| Field | Type | Description |
| --- | --- | --- |
| id | Long | Auto-generated primary key |
| plantId | Long | Foreign key referencing the plant |
| type | CareType | WATER or FERTILIZE |
| date | LocalDate | Date of the care activity |

### Database Relationship

```text
plants (1) -------- (many) care_logs
   id  <------------------ plantId
```

A plant can have multiple care records. Each record stores the date and whether the plant was watered or fertilized.

When a plant is deleted, its associated care records are automatically removed using cascade deletion.

`PlantWithCareLogs` combines a plant with its care history, while `PlantRepository` provides access to plant data through the DAOs.

### Database Migrations

As we added new features during development, we also needed to update the database structure.

- Version 1 to 2: Added the care history table.
- Version 2 to 3: Added fertilizing intervals and plant photo paths.

We implemented database migrations to preserve existing plant data when the application is updated.

## 4. Plant Care Logic

### Watering and Fertilizing

The care schedule is calculated in `CareCalculator.kt`. The next care date is determined by adding the selected interval to the most recent watering or fertilizing date.

```text
Next care date = Last care date + Care interval
Days remaining = Next care date - Current date
```

If the plant does not have any care history yet, its creation date is used instead.

The application compares the calculated date with the current date to determine the care status.

- Negative days: Overdue
- Zero days: Due today
- Positive days: Upcoming

### Input Validation

Input validation is handled separately in `PlantValidator.kt`.

Plant names cannot be empty or longer than 40 characters after trimming. Watering and fertilizing intervals must be whole numbers between 1 and 365 days.

Keeping these checks outside the UI makes them easier to reuse and test.

### Plant Doctor

We wanted Plant Doctor to provide more useful suggestions than simply showing a general list of plant problems.

Users can select one or more symptoms:

- Yellow leaves
- Brown tips
- Drooping
- Leaf spots

The application combines information from `SymptomGuide` with the plant's watering and fertilizing history to identify possible causes.

For example, if a plant has yellow leaves and its watering is overdue, the application can highlight insufficient watering as a possible cause.

The algorithm also checks the average gap between up to five recent distinct care dates. If the average gap is less than 60% of the planned interval, the plant may have been watered or fertilized too frequently.

Possible causes are ranked using the following scores:

| Score | Interpretation |
| --- | --- |
| 3 | Supported by care history |
| 1 | Possible, but insufficient evidence |
| 0 | Less likely based on care history |

This feature uses local rules rather than an external AI service, so it also works offline. The suggestions are intended as guidance, not a definite diagnosis.

## 5. Light Sensor Integration

PlantPal uses the phone's built-in ambient light sensor to help users decide where to place their plants.

`LightSensorSource.kt` reads measurements through Android's `SensorManager` using `Sensor.TYPE_LIGHT` and provides the lux values as a Kotlin Flow.

The sensor listener is automatically removed when collection stops.

We defined three light categories in `LightClassifier.kt`:

| Light Level | Measurement |
| --- | --- |
| LOW | Below 800 lux |
| MEDIUM | 800 to below 2700 lux |
| BRIGHT | 2700 lux and above |

The measured light level is compared with the selected plant's light requirement. The application then tells the user whether the location is too dark, suitable or too bright.

The light gauge has an upper limit of 10,000 lux.

These thresholds are intended as practical guidance, since actual light requirements vary between plant species.

## 6. Bluetooth Environmental Monitoring

In addition to the phone's internal sensor, we implemented Bluetooth Low Energy (BLE) communication for monitoring room conditions.

We used the Xiaomi LYWSD03MMC temperature and humidity sensor with its original firmware during development.

The main components are:

| Component | Purpose |
| --- | --- |
| `ThermometerClient` | Device scanning and GATT connection |
| `ThermometerReading` | Stores environmental measurements |
| `ThermometerParser` | Decodes incoming Bluetooth data |
| `ClimateViewModel` | Manages sensor-related UI states |
| `ClimateSection` | Displays sensor information |

The client scans for the sensor, establishes a GATT connection and subscribes to measurement notifications.

The received five-byte data payload contains:

- Temperature in degrees Celsius.
- Relative humidity in percentage.
- Battery voltage in millivolts.

If the sensor cannot be found within 15 seconds, the application displays an error message. Bluetooth availability, permissions and connection failures are also handled.

The current implementation uses the LYWSD03MMC protocol. Other BLE sensors may use different protocols and would require additional implementation.

## 7. Camera and Photo Storage

We added CameraX so that users could take photos of their plants directly within the application.

`PhotoFileHelper.kt` handles captured images by correcting their orientation, resizing them and saving them as JPEG files.

| Setting | Value |
| --- | --- |
| Maximum image dimension | 1280 pixels |
| JPEG quality | 85% |
| Storage location | Application's private photos directory |

Instead of storing the entire image in Room, we only store its file path.

For the Ask AI feature, images are processed separately using `ImageEncoder.kt`.

| Setting | Value |
| --- | --- |
| Maximum image dimension | 1024 pixels |
| JPEG quality | 80% |
| Encoding | Base64 |

This helps reduce storage requirements and the amount of data sent with AI requests.

## 8. External API Integration

We use Retrofit, OkHttp and Gson for communication with external APIs.

### Wikipedia API

The Wikipedia integration was added to give users access to additional information about their plants without leaving the application.

The implementation is handled by `WikipediaApi.kt` and `WikipediaRepository.kt`.

The following endpoints are used:

- `GET /api/rest_v1/page/summary/{title}`
- `GET /w/rest.php/v1/search/page`

The repository first tries to find an article using the plant's name. If the article is missing, empty or a disambiguation page, it searches again using the plant name followed by the word "plant".

The application checks up to three search results and displays the first valid summary, together with a link to the original Wikipedia article when available.

Both the connection and read timeouts are set to 10 seconds.

The repository returns one of four result states: `Found`, `NotFound`, `Offline` or `Failed`.

One issue we noticed during testing was that common plant names can sometimes return unrelated articles. For example, searching for Mint returned information about candy. Improving the search accuracy would be useful in future development.

### Google Gemini API

We introduced the Ask AI feature during the final sprint to provide more personalised plant care guidance.

The integration is implemented in `GeminiApi.kt` and `AiRepository.kt`.

Endpoint:

`POST /v1beta/models/{model}:generateContent`

Users can ask questions or attach a photo of their plant. The request can include the conversation history and relevant plant care information, allowing the AI to provide suggestions based on the user's situation.

The models configured in `AiRepository.kt` are:

- `gemini-3.1-flash-lite`
- `gemini-3.6-flash`

If the first model returns a quota or server error, the repository attempts to use the next model.

| Configuration | Value |
| --- | --- |
| Connection timeout | 15 seconds |
| Read timeout | 90 seconds |
| Maximum output tokens | 1500 |

The system instructions ask the AI to provide short, practical answers and acknowledge uncertainty when necessary.

We also implemented error messages for missing or invalid API keys, internet connection problems, quota limits, server failures, safety filters and empty responses.

The API key is supplied through the `x-goog-api-key` request header.

## 9. Background Reminders

We use WorkManager to check whether plants need watering or fertilizing in the background.

`ReminderScheduler.kt` manages the daily background task, while `ReminderWorker.kt` retrieves plant data and uses `ReminderPlanner` to check which plants require care.

When care is due, the application creates a notification for the relevant plant. Tapping the notification opens that plant's detail screen.

Users can enable or disable reminders and select their preferred reminder time. These preferences are saved using DataStore through `SettingsRepository.kt` and remain available after restarting the application.

The default settings are:

- Daily reminders disabled.
- Reminder time set to 09:00.

We also added a "Send reminders now" button to make notification testing easier. This runs a one-time WorkManager task and provides feedback even when no plants require care.

Since WorkManager is managed by Android, reminders may not always arrive at the exact selected time.

## 10. User Interface and Accessibility

The interface was developed using Jetpack Compose and Material 3. Navigation Compose is used to move between screens.

During development, we tried to keep the interface simple and consistent. We used descriptive action labels, content descriptions and accessible information for the light gauge.

During the final sprint, we tested the application with larger system font sizes and TalkBack. We checked that important information and controls remained readable on the tested screens.

Further testing of colour contrast, touch target sizes and screen reader navigation would help improve accessibility.

## 11. Testing and Quality Assurance

Testing was carried out throughout the project rather than only at the end. We used unit tests for business logic, instrumented tests for database operations and UI tests for user interactions.

We also manually tested the main features using the Android emulator and physical hardware.

### Automated Test Results

| Check | Result |
| --- | --- |
| Debug build | Successful |
| Unit test task | Passed |
| Instrumented tests | 12/12 passed |
| Instrumented test failures | 0 |
| Android Lint errors | 0 |
| Remaining lint warnings | 19 |

During the final sprint, we encountered a UI test failure related to saving a plant.

We fixed the test by scrolling to the Save button and waiting until the plant list screen was displayed before continuing. After this change, all 12 instrumented tests passed.

### Manual Testing

Manual testing covered the following features:

- Adding, editing and deleting plants.
- Plant data persistence after restarting the application.
- Watering, fertilizing and care history.
- Camera capture and photo persistence.
- Light measurement and classification.
- Reminder settings and notification navigation.
- Wikipedia information retrieval.
- Plant Doctor symptom recommendations.
- Gemini text and photo consultation.
- Bluetooth environmental monitoring.
- Offline functionality and network error handling.
- TalkBack and large font support.

Physical Bluetooth sensor testing was carried out by a team member.

We also tested the application in airplane mode. Locally stored plant information remained accessible, while Wikipedia and Ask AI displayed appropriate connection error messages.

Reminder settings and manual notification delivery were tested successfully. Automatic reminder delivery over a complete daily cycle was not independently verified during the final emulator testing.

### Test Commands

The following commands can be run from the project root:

```bash
./gradlew assembleDebug
./gradlew test
./gradlew connectedAndroidTest
./gradlew lintDebug
```

An Android emulator or connected Android device is required to run the instrumented tests.

## 12. Security and Data Privacy

Plant information, care history, photos and reminder settings are stored locally on the device.

The Gemini API key is configured in `local.properties`, which is excluded from Git. The application accesses the key through `BuildConfig.GEMINI_API_KEY`.

This approach was suitable for our student project, but the key is still included in the compiled application. For a production application, we would move API authentication to a secure backend.

When using Ask AI, the relevant conversation, plant context and attached photos are sent to the Gemini API. Users should avoid submitting sensitive or private information.

Other local plant management features do not require the Gemini service.

## 13. Limitations and Future Development

Although we completed the main planned features, there are still areas that could be improved.

- Improve Wikipedia search results for ambiguous plant names.
- Display formatted Markdown in AI responses.
- Support more Bluetooth sensor models.
- Improve accessibility through more detailed testing.
- Resolve the remaining Android Lint warnings.
- Use a secure backend for AI API authentication.
- Verify automatic reminder delivery over longer periods.

With more development time, we would also like to test the application on a wider range of Android devices and screen sizes.

## 14. References

- [Android Developers](https://developer.android.com/)
- [Kotlin](https://kotlinlang.org/)
- [Jetpack Compose](https://developer.android.com/compose)
- [Room](https://developer.android.com/training/data-storage/room)
- [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager)
- [CameraX](https://developer.android.com/media/camera/camerax)
- [Retrofit](https://square.github.io/retrofit/)
- [Wikipedia API](https://www.mediawiki.org/wiki/API:Main_page)
- [Google Gemini API](https://ai.google.dev/gemini-api/docs)
