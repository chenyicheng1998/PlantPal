<h1 align="center">🌿 PlantPal</h1>

<p align="center">
  <strong>Your personal plant care companion</strong>
</p>

<p align="center">
  Android · Kotlin · Jetpack Compose · MVVM
</p>

---

PlantPal helps users keep their plants healthy through personalised care schedules, environmental monitoring and AI-powered plant care guidance.


## Features

- **Plant Management:** Add, edit and delete plants with individual care schedules and photos.
- **Watering and Fertilizing:** Track care activities, upcoming dates, overdue tasks and care history.
- **Light Check:** Measure live light intensity using the device's light sensor and assess plant suitability.
- **Plant Photos:** Capture and store plant photos using CameraX.
- **Care Reminders:** Configure daily watering and fertilizing notifications.
- **Care Information:** Retrieve plant information from Wikipedia.
- **Plant Doctor:** Receive symptom-based recommendations using a local guide and plant care history.
- **Ask AI:** Consult Google Gemini using text and plant photos.
- **Room Climate:** Monitor environmental temperature and humidity using compatible Bluetooth Low Energy (BLE) sensors.
- **Offline Support:** Access saved plants, care records and local symptom recommendations without internet access.

## Screenshots

### Plant Management

| My Plants | Plant Details |
| :---: | :---: |
| <img src="screenshots/my-plants.png" width="250" alt="Plant list"> | <img src="screenshots/plant-details.png" width="250" alt="Plant details"> |

### Plant Care Tools

| Light Check | Plant Doctor | Ask AI |
| :---: | :---: | :---: |
| <img src="screenshots/light-check.png" width="220" alt="Light measurement"> | <img src="screenshots/plant-doctor.png" width="220" alt="Plant Doctor"> | <img src="screenshots/ask-ai.png" width="220" alt="AI assistant"> |

## Technology Stack

| Technology | Purpose |
| --- | --- |
| Kotlin | Programming language |
| Jetpack Compose and Material 3 | User interface |
| Navigation Compose | Screen navigation |
| ViewModel, StateFlow and Coroutines | State management |
| Room | Local database |
| DataStore | User preferences |
| WorkManager | Background reminders |
| CameraX | Camera and photo capture |
| Android Sensor API | Light measurement |
| Retrofit and Gson | API communication |
| Wikipedia API | Plant information |
| Google Gemini API | AI consultation |
| Bluetooth Low Energy | Environmental monitoring |
| JUnit and Compose UI Testing | Automated testing |

## Architecture

PlantPal follows the MVVM architecture with a repository-based data layer.

- **UI layer:** Jetpack Compose screens and reusable components.
- **ViewModel layer:** UI state and user actions.
- **Data layer:** Repositories, Room, DataStore and external APIs.
- **Business logic:** Plant validation, care-date calculations, light classification and symptom lookup.

Plant profiles and care history are stored locally using Room, while plant photos are saved in local application storage.

## Requirements

- Android Studio
- Android 8.0 (API 26) or newer
- Android SDK 37
- Android emulator or physical Android device
- Internet connection for online features
- Optional: Google Gemini API key
- Optional: Compatible Bluetooth temperature and humidity sensor

## Build and Run

1. Clone the repository:

   ```bash
   git clone https://github.com/chenyicheng1998/PlantPal.git
   ```

2. Open the project in Android Studio.
3. Wait for Gradle synchronisation to complete.
4. Select an emulator or connect an Android device.
5. Run the `app` configuration.

Alternatively, build the debug APK:

```bash
./gradlew assembleDebug
```

The core application works without an API key or an external Bluetooth sensor.

## AI Assistant Setup (Optional)

1. Create an API key at [Google AI Studio](https://aistudio.google.com/apikey).
2. Open `local.properties` in the project root.
3. Add the following property:

   ```properties
   GEMINI_API_KEY=your_key_here
   ```

4. Synchronise Gradle and rebuild the application.
5. Open the Ask AI feature.

The `local.properties` file is excluded from Git. Never commit your API key.

The API key is compiled into the APK, making this configuration suitable for educational demonstrations rather than production use.

AI consultation requires internet access and sends relevant input, plant context and attached photos to Google Gemini. Avoid submitting sensitive information.

## Bluetooth Sensor

PlantPal uses Bluetooth Low Energy (BLE) to monitor room temperature and humidity using a compatible external sensor.

1. Enable Bluetooth on your Android device.
2. Open a plant's detail screen.
3. Locate the Room climate section.
4. Select Connect sensor and grant the required permissions.

Bluetooth connectivity and sensor readings have been successfully tested with the Xiaomi LYWSD03MMC sensor running its original firmware. Compatibility with other BLE sensors depends on their communication protocols.

## Accessibility

- Meaningful content descriptions for icons and plant photos.
- Plant-specific accessibility labels for care actions.
- Screen reader support for the light gauge.
- Minimum 48 dp button heights across key screens.
- Support for larger system font sizes.
- TalkBack navigation support.

Accessibility was reviewed through code inspection and manual emulator testing.

## Testing

The application was tested using unit tests, instrumented tests, manual functional testing and Android Lint.

### Automated Test Results

| Test | Result |
| --- | --- |
| Debug build | Passed |
| Unit test task | Passed |
| Instrumentation tests | 12/12 passed |
| Failed instrumentation tests | 0 |
| Skipped instrumentation tests | 0 |
| Android Lint | 0 errors, 19 warnings |

All 12 instrumentation tests passed with a 100% success rate on 7 December 2026.

<img src="screenshots/test-results.png" width="800" alt="Automated test report showing 12 passed tests and zero failures">

### Manual Testing

| Feature | Result                      |
| --- |-----------------------------|
| Plant management and data persistence | Passed                      |
| Watering, fertilizing and care history | Passed                      |
| Camera capture and photo persistence | Passed                      |
| Light measurement and suitability | Passed                      |
| Manual reminder notifications | Passed                      |
| Wikipedia care information | Passed for Rose and Jasmine |
| Plant Doctor | Passed                      |
| Gemini AI text and photo analysis | Passed                      |
| Bluetooth permissions and scanning | Passed                      |
| TalkBack and large font support | Passed on tested screens    |
| Physical Bluetooth sensor readings | Passed                      |
| Automatic daily notification delivery | Passed                      |

### Run Tests

```bash
# Unit tests
./gradlew test

# Instrumentation tests
./gradlew connectedAndroidTest

# Static code analysis
./gradlew lintDebug
```

Instrumentation test report:

`app/build/reports/androidTests/connected/debug/index.html`

## Project Development

The project follows Scrum with five development sprints.

| Sprint | Main Deliverables |
| --- | --- |
| Sprint 1 | Project setup, database, navigation and plant management |
| Sprint 2 | Watering records, care calculations and light sensor |
| Sprint 3 | Light Check, CameraX, plant photos and fertilizing |
| Sprint 4 | Plant details, reminders, Wikipedia and local symptom guide |
| Sprint 5 | Plant Doctor, Gemini AI, UI tests, accessibility and documentation |

The team used GitHub for version control and Trello for sprint planning and task management.

## Team

| Team Member | Main Contributions |
| --- | --- |
| Su Wai Phyoe | Navigation, plant list, light sensor, CameraX, reminder settings, symptom guide, accessibility and documentation |
| Liu Lu | Plant forms, watering actions, Light Check, plant details, Care info, Plant Doctor and AI interface |
| Chen Yicheng | Room database, repositories, care calculations, fertilizing, WorkManager, Wikipedia and Gemini API integration |
| Megha Kumari | Project setup, input validation, functional testing, regression testing and automated UI tests |

All team members contributed to Scrum activities, code reviews, testing and feature integration.

## Known Limitations

- Wikipedia search results may be inaccurate for plants with ambiguous common names.
- AI-generated responses may occasionally display unformatted Markdown.
- Some imported photos may require orientation correction.
- Date-based care statuses may require refreshing the plant list after midnight.
- Background reminder delivery times depend on Android's scheduling and battery optimisation.
- Bluetooth sensor functionality has been tested; compatibility may vary depending on the sensor model and communication protocol.
- Further accessibility improvements can be made through comprehensive contrast and touch target testing.
- Minor lint warnings remain, with no reported lint errors.
- Plant Doctor and AI recommendations are intended for general plant care guidance.


## Project Links

- [GitHub Repository](https://github.com/chenyicheng1998/PlantPal)

### Trello Sprint Boards

- [Sprint 1](https://trello.com/b/asmwDc8z/plantpal)
- [Sprint 2](https://trello.com/b/HXojeSvw/plantpalsprint2)
- [Sprint 3](https://trello.com/b/hIT2iehO/plantpalsprint3)
- [Sprint 4](https://trello.com/b/u5bgoaDg/plantpalsprint4)
- [Sprint 5](https://trello.com/b/9vNu8EQz/plantpalsprint5)

## Documentation

For more details about the application architecture, database design, implementation and testing, see the [Technical Documentation](TECHNICAL_DOCUMENTATION.md).

## License

This project is licensed under the MIT License. See the [LICENSE](LICENSE) file for details.
