# Librarian
**An LLM-Powered Tool for Fixing Dependency Upgrade Compatibility Issues**


<p align="center">
<img src="./assets/librarian_logo.png" alt="Librarian Logo" width="300"/>
</p>

<h3> <em>Make dependency upgrades painless and code fixing smarter.</em></h3>

---

## Project Introduction

<div align="center">
<table>
<tr>
<td width="100%">

**Librarian** is a revolutionary AI-driven tool for automatically fixing compilation errors, specifically designed to solve the compatibility nightmare after **dependency upgrades**.

</td>

</tr>
</table>
</div>

### Core Features

<div align="center">

|            Feature             |                 Capability                 | 
|:------------------------------:|:------------------------------------------:|
| **Intelligent Error Analysis** | Deep AST Parsing + Semantic Understanding  |
|      **AI-Driven Fixes**       |            GPT + Context-Aware             | 
|   **Knowledge Base Support**   | Massive Dependency Library Knowledge Graph |
|     **Automated Workflow**     |         One-Click Intelligent Fix          | 
|     **Visualized Results**     |          Interactive Fix Reports           |

</div>

### Fix Result of `Librarian`
<p align="center">
<img src="./assets/fix_result.png" alt="Librarian Logo" width="1500" />
</p>

---

## System Architecture

### Core Module Details

<div align="center">

|                  Module                   |           Description           |                                             Core Responsibilities                                              |         Tech Stack         |
|:-----------------------------------------:|:-------------------------------:|:--------------------------------------------------------------------------------------------------------------:|:--------------------------:|
|         **librarian-cli-starter**         |     Core Command-Line Entry     |       Parameter parsing & validation<br/>Automatic environment configuration<br/> Process orchestration        |       `Spring Boot3`       |
|         **librarian-fix-engine**          |       AI Fix Engine Core        |            Intelligent LLM calls<br/>Code generation optimization<br/>Fix strategy decision-making             | `LLM` `Soot` `Eclipse JDT` |
|     **librarian-broken-api-analyzer**     | Broken API Intelligent Analyzer |            Precise detection of broken APIs<br/>Usage pattern analysis<br/>Root cause localization             |       `Eclipse JDT`        |
|        **librarian-ast-analyzer**         |        AST Deep Analyzer        |  Intelligent extraction of compilation errors<br/>Deep parsing of AST structure<br/>Semantic context analysis  |       `Eclipse JDT`        |
|  **librarian-maven-dependency-resolver**  |       Dependency Resolver       |        Maven dependency tree construction<br/>Version conflict detection<br/>Dependency tree management        |        `Maven API`         |
|      **librarian-code-diff-viewer**       |       Visual Diff Viewer        |            Visualization of fix results<br/>HTML report generation<br/>Interactive code comparison             |   `Velocity` `Code Diff`   |
|           **librarian-common**            |      Core Utility Library       | Encapsulation of common utility classes<br/>Unified configuration management<br/>Constant and enum definitions |          `Hutool`          |
| **librarian-library-knowledge-collector** |     Knowledge Base Builder      |                                    Automatic download of library JARs<br/>                                     |       `JAR Analysis`       |

</div>


## Environment Requirements

<div align="center">

| Tool | Version Requirement | Description | Download Link |
|:---:|:---:|:---:|:---:|
| **Java** | `17+` | OpenJDK 17 LTS is recommended | [Download Now](https://openjdk.org/install/) |
| **Apache Maven** | `3.8.8+` | Project build and dependency management tool | [Download Now](https://maven.apache.org/download.cgi) |
| **Jenv** | `0.5.7+` | Java version management tool (optional) | [Install Now](https://www.jenv.be/) |

</div>

---

<div align="center">

## Quick Start with `Librarian`

<img src="https://img.shields.io/badge/User%20Guide-Follow%20the%20steps%20to%20get%20started-4CAF50?style=for-the-badge&labelColor=2E7D32" alt="User Guide"/>

<h4><em>This guide will explain how to configure and run `Librarian`</em></h4>

</div>

### Overview

### Step 1: Download Library Artifacts

<div align="center">
<img src="https://img.shields.io/badge/Important-This%20step%20must%20be%20completed%20before%20running-FF5722?style=flat-square" alt="Important Note"/>
</div>

Before running `Librarian`, you need to download the artifacts of the target libraries.

<details>
<summary><strong>Download a Single Library</strong></summary>
<br>

Call `SingleLibraryKnowledgeCollector` with the target library's `groupId` and `artifactId`:

```java
public static void main(String[] args) {
    SingleLibraryKnowledgeCollector collector = new SingleLibraryKnowledgeCollector("org.locationtech.jts", "jts-core");
    collector.collect();
    log.info("✅ Collect Finish");
}
```

</details>

<details>
<summary><strong>Batch Download Libraries</strong></summary>
<br>

1.  **Configure the Library List**  
    List all target library artifacts in `librarian-library-knowledge-collector/src/main/resources/library_list.json`:
    
    ```json
    [
      {
        "group_id": "com.aliyun.openservices",
        "artifact_id": "aliyun-log-producer"
      }
      // ... add more as needed
    ]
    ```

2.  **Start Batch Download**  
    Start the application to perform the batch download:
    
    ```java
    public static void main(String[] args) throws IOException {
        SpringApplication.run(LibraryKnowledgeApplication.class, args);
        server.start();
    }
    ```

3.  **Configure Download Parameters**  
    Configure the download parameters in `librarian-library-knowledge-collector/src/main/resources/application.properties`:
    
    ```properties
    # Spring Boot application name
    spring.application.name=library-knowledge-collector-server

    # Library list file path (relative to classpath)
    config.library-list-file-name=library_list.json

    # Root directory for storing downloaded library artifacts
    config.knowledge-root-path=/path/to/your/storage

    # Number of concurrent download threads (adjust according to your environment)
    config.collect-thread-number=80
    ```

</details>


### Step 2: Configure `Librarian`

<div align="center">
<img src="https://img.shields.io/badge/Configuration-Key%20project%20settings-FF9800?style=flat-square" alt="Configuration Note"/>
</div>

After downloading the library artifacts, configure the CLI in `librarian-cli-starter/src/main/resources/application.properties`:

<div align="center">

| Configuration Key | Description | Example |
|:---:|:---:|:---:|
| `library-database-path` | Root directory of library artifacts | `/path/to/your/library/database` |
| `fix-space-dir` | Output directory for fixes | `/path/to/your/fix/output` |
| `llm.api-key` | LLM API Key | `your-api-key` |
| `llm.base-url` | API Base URL | `https://api.example.com/v1` |
| `llm.model-name` | Model Name | `your-model-name` |

</div>

```properties
# Root directory of the library artifacts downloaded in Step 1
config.library-database-path=/path/to/your/library/database

# Output directory for the fixed project
config.fix-space-dir=/path/to/your/fix/output

# Your LLM API Key
config.llm.api-key=your-api-key

# LLM API Base URL
config.llm.base-url=https://api.example.com/v1

# LLM Model Name
config.llm.model-name=your-model-name
```


### Step 3: Build & Run `Librarian`

<div align="center">
<img src="https://img.shields.io/badge/Final%20Step-Start%20your%20AI%20fix%20journey-2196F3?style=flat-square" alt="Start Note"/>
</div>

<details>
<summary><strong>Build `Librarian`</strong></summary>
<br>

```bash
bash build.bash  # Compile and package
```

<div align="center">
<img src="https://img.shields.io/badge/Build%20Complete-JAR%20file%20location-4CAF50?style=flat-square" alt="Build Complete"/>
</div>

> **Build Artifact Location**: `librarian-cli-starter/target/librarian-cli-starter-1.0-SNAPSHOT.jar`

</details>

<details>
<summary><strong>Run `Librarian`</strong></summary>
<br>

```bash
java -jar librarian-cli-starter/target/librarian-cli-starter-1.0-SNAPSHOT.jar [-p [PROJECT_PATH]]
```

<div align="center">

| Parameter | Description | Details |
|:---:|:---:|:---:|
| `-p [PROJECT_PATH]` | Project Path | The path to the client project that needs incompatibility errors fixed |

</div>

</details>

---




## License

This project is licensed under the **MIT License**. See the [LICENSE](./LICENSE) file for details.

---

<div align="center">

**Thank you for your support!**

</div>
