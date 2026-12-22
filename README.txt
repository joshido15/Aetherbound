AETHERBOUND
===========

HOW TO RUN THE GAME USING VISUAL STUDIO CODE
--------------------------------------------

The recommended way to run Aetherbound is through Visual Studio Code and the
project's Gradle Wrapper. This launches the latest source code from the
repository instead of relying on an older packaged Windows executable.

1. INSTALL THE REQUIRED SOFTWARE

   A. Install Java Development Kit (JDK) 17 (64-bit).
      Download: https://adoptium.net/temurin/releases/?version=17
      Choose Windows x64 and the JDK package.
      After installation, open PowerShell and check:
          java -version

      The output should show version 17.

   B. Install Visual Studio Code.
      Download: https://code.visualstudio.com/

   C. Install Git for Windows.
      Download: https://git-scm.com/downloads
      Git is needed to download the project from GitHub and update it later.

2. INSTALL THE JAVA EXTENSION IN VISUAL STUDIO CODE

   1. Open Visual Studio Code.
   2. Select the Extensions icon on the left (or press Ctrl+Shift+X).
   3. Search for "Extension Pack for Java".
   4. Install the extension published by Microsoft.
   5. Wait for the installation to finish.

   This extension pack provides Java language support, project management,
   debugging, and other useful Java development features.

3. DOWNLOAD THE AETHERBOUND PROJECT

   1. Open Visual Studio Code.
   2. Open the integrated terminal using Terminal > New Terminal.
   3. Run these commands:

          git clone https://github.com/joshido15/Aetherbound.git
          cd Aetherbound
          code .

   If the "code ." command does not open another VS Code window, use
   File > Open Folder and select the downloaded Aetherbound folder.

4. WAIT FOR THE PROJECT TO LOAD

   1. If Visual Studio Code asks whether you trust the authors of the files,
      select "Yes, I trust the authors" only if you obtained the project from
      the official Aetherbound repository.
   2. Allow the Java extensions to initialize the project.
   3. Make sure your computer is connected to the internet. Gradle may need
      to download the Gradle distribution and project dependencies the first
      time you run the game.

   You do NOT need to install Gradle separately. The project includes the
   Gradle Wrapper (gradlew.bat), which uses the required Gradle version.

5. RUN AETHERBOUND

   In the Visual Studio Code integrated terminal, make sure the terminal is
   inside the main Aetherbound project folder, then run:

          .\gradlew.bat lwjgl3:run

   Wait for Gradle to finish compiling and launching the game. The first
   launch may take longer because required dependencies are downloaded.

   Keep the terminal open while playing. Stop the game by closing its window
   or using Ctrl+C in the terminal after the game has closed.

6. UPDATE AETHERBOUND

   To get the latest version from GitHub, close the game first. In the
   integrated terminal, run:

          git pull --ff-only origin main

   If Git reports local changes or refuses to update, do not force the pull.
   Resolve or back up those changes before trying again.

TROUBLESHOOTING
---------------

- "java is not recognized":
  Make sure JDK 17 is installed and that its bin folder is added to your
  Windows PATH. Restart Visual Studio Code after changing PATH.

- Gradle cannot find Java or uses the wrong Java version:
  Check the active Java version with:

          java -version

  It should report Java 17. If you have multiple JDK versions installed,
  configure JAVA_HOME to point to your JDK 17 installation and make sure
  the JDK's bin folder is on PATH.

- Gradle is downloading files or appears to pause:
  The first run downloads Gradle and project dependencies. Keep the terminal
  open and allow the download to finish. A slow connection can take time.

- The game does not launch:
  Read the first error message in the terminal. Confirm that you opened the
  main Aetherbound folder (the one containing gradlew.bat, settings.gradle,
  core, and lwjgl3), and that you have an internet connection.

IMPORTANT NOTES
---------------

- Use the official repository:
  https://github.com/joshido15/Aetherbound

- Open the main Aetherbound folder in Visual Studio Code, not only the core
  or lwjgl3 subfolder.

- Do not run the game by double-clicking an old executable in
  lwjgl3/build/construo/winX64. That executable is a packaged build and does
  not automatically update when the source code changes.

- Running the Gradle command above compiles and launches the project from
  the source code currently downloaded on your computer.
