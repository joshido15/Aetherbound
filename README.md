# Aetherbound

A 2D adventure game built with [libGDX](https://libgdx.com/) and Java.

## How to Run the Game

### Requirements

- **Java JDK 17 or newer** installed.
- An internet connection for the first run, so Gradle can download the required dependencies.
- Windows, macOS, or Linux.

To check that Java is installed, open a terminal and run:

```bash
java -version
```

If the command is not recognized, install a JDK and make sure Java is added to your system PATH.

### Windows

1. Download or clone this repository to your computer.
2. Open the project folder, **Aetherbound**, in File Explorer.
3. Open PowerShell in that folder (the folder containing `gradlew.bat`).
4. Run:

```powershell
.\gradlew.bat lwjgl3:run
```

5. Wait for Gradle to finish building and launching the game. The game window should open automatically.

### macOS or Linux

Open a terminal in the project folder and run:

```bash
chmod +x ./gradlew
./gradlew lwjgl3:run
```

### Build the Game

To compile the project and build its desktop JAR:

**Windows (PowerShell):**

```powershell
.\gradlew.bat lwjgl3:jar
```

**macOS or Linux:**

```bash
./gradlew lwjgl3:jar
```

The generated JAR will be placed in:

```text
lwjgl3/build/libs/
```

### Troubleshooting

- **Java not found:** Install JDK 17 or newer, then reopen your terminal.
- **First launch takes a while:** Gradle may need to download the Gradle distribution and project dependencies. Keep your internet connection active.
- **Gradle or dependency error:** Check your internet connection, then try running the game command again.
- **Game does not launch:** Make sure you are running the command from the project root folder—the folder containing `gradlew.bat` (Windows) or `gradlew` (macOS/Linux).

## Project Structure

- `core`: Shared game logic and gameplay code.
- `lwjgl3`: Desktop launcher and LWJGL3 platform configuration.
- `assets`: Game graphics, maps, audio, and other resources.

## Gradle Tasks

This project uses the included [Gradle Wrapper](https://gradle.org/). You do not need to install Gradle separately.

| Task | Description |
|---|---|
| `lwjgl3:run` | Build and launch the desktop game. |
| `lwjgl3:jar` | Build the runnable desktop JAR. |
| `build` | Build all project modules. |
| `test` | Run available tests. |
| `clean` | Remove generated build files. |

Use `gradlew.bat` on Windows and `./gradlew` on macOS or Linux.
