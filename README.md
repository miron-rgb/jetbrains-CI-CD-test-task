# GH Monitor

![Kotlin](https://img.shields.io/badge/Kotlin-1.9.22-purple?logo=kotlin)
![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)
![License](https://img.shields.io/badge/License-MIT-blue)

**GH Monitor** is a production-grade command-line tool written in Kotlin for real-time monitoring of GitHub Actions workflows.

It polls GitHub API, detects state changes using a smart diffing algorithm, and streams colored, human-readable updates to your terminal. It persists state locally, ensuring you never miss an event even across restarts.

## ✨ Features

- **Real-time Monitoring**: Polls workflow runs, jobs, and steps updates with configurable intervals.
- **Smart Diffing**: Detects granular state changes (Run queued -> started, Step in_progress -> completed).
- **State Persistence**: Saves the last known state to `~/.gh-monitor/` using **atomic file operations**. You can restart the tool, and it will pick up exactly where it left off, reporting events that happened while it was down.
- **Resilient**: Graceful error handling for network issues and API rate limits.
- **Filtering**: Filter events by branch, type (Run, Job, Step), status, or conclusion directly from the CLI.
- **Notifications**: Built-in support for desktop notifications (Linux/macOS) via `--notify`.
- **Hooks**: Execute custom shell commands on every event with `--hook`, supporting integration with other tools.
- **Clean Output**: Structured, ANSI-colored console output for maximum readability.

## 🛠 Tech Stack & Architecture

- **Language**: Kotlin (JVM Target 21)
- **Architecture**: Clean Architecture (Domain, Data, Presentation layers)
- **Concurrency**: Kotlin Coroutines & Flows
- **Networking**: Retrofit 2 + OkHttp 4
- **Serialization**: Kotlinx Serialization
- **CLI Framework**: Clikt
- **Dependency Injection**: Manual DI (Composition Root)

## 🚀 Getting Started

### Prerequisites

- **JDK 21** or higher.
- A **GitHub Personal Access Token (PAT)** with `repo` scope.

### Installation & Build

1. Clone the repository:
   ```bash
   git clone https://github.com/HaitoKirosi/jb-CI-CD.git
   cd jb-CI-CD
   ```

2. Build the project distribution:
   ```bash
   ./gradlew installDist
   ```

   The executable script will be located at `build/install/gh-monitor/bin/gh-monitor`.

## 💻 Usage

Run the tool using the generated script. You must provide the repository path (`owner/repo`) and your GitHub token.

```bash
./build/install/gh-monitor/bin/gh-monitor --repo <owner>/<repo> --token <your_github_token>
```

### Example

```bash
./build/install/gh-monitor/bin/gh-monitor --repo HaitoKirosi/jb-CI-CD --token ghp_...
```

To enable JSON logging (ndjson format):

```bash
./build/install/gh-monitor/bin/gh-monitor --repo owner/repo --token token --json-log events.json
```

### Advanced Usage

**Filtering:**
Only show failed runs on the main branch:
```bash
... --branch-pattern "^main$" --conclusion failure --event-type Run
```

**Desktop Notifications:**
Get a system notification when an event occurs:
```bash
... --notify
```

**Shell Hooks:**
Execute a script when an event occurs (Env vars `GH_EVENT_TYPE`, `GH_RUN_ID`, `GH_STATUS` etc. are provided):
```bash
... --hook "./notify-slack.sh"
```

### Output Preview

```text
[17:34:25] [RUN]    Workflow Started: Demo CI (main @ 8cd840b)
[17:34:25] [RUN]      Job: test
[17:34:26] ...          Step: Set up job
[17:34:27] [OK]         Step: Set up job
[17:34:28] ...          Step: Run Unit Tests
[17:34:36] [OK]         Step: Run Unit Tests
[17:34:41] [OK]       Job: test
[17:34:57] [OK]     Workflow Completed: Demo CI (main @ 8cd840b)
```

## 🏗 Project Structure

```text
src/main/kotlin/com/jb/ghmonitor
├── data          # Data layer: API implementation, DTOs, File persistence
├── domain        # Domain layer: Entities, Repository interfaces, Business logic (Differ)
├── presentation  # Presentation layer: CLI command, Output formatting
└── Main.kt       # Application entry point & Composition Root
```

## 📄 License

This project is licensed under the MIT License.

