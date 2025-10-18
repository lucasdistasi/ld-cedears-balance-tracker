## 📝 Overview

**ld-cedears-balance-tracker** is a microservice responsible for tracking balances of CEDEARs.  
It allows users to register transactions and brokers in order to keep a clear record of their holdings and valuations.

## ⚡ Features

- Add a broker.
- Add a transaction (which associates a CEDEAR with a broker and also emits an event to a Kafka topic for persistence).
- Retrieve information about a CEDEAR (e.g., total invested amount, broker distribution).
- View the historical valuation of the portfolio.
- List basic details of CEDEARs currently held by the user.

## 🌐 Context

This microservice is part of a broader system:

- It retrieves CEDEAR-related information from [**ld-cedears-service**](https://github.com/lucasdistasi/ld-cedears-service).
- It is consumed by [**ld-portfolio-balance-tracker**](https://github.com/lucasdistasi/ld-portfolio-balance-tracker),
  which consolidates CEDEAR balances with other investments.

___

## ⚙️ GitHub Workflows

- **build-and-test.yml** — *Runs on every pull request open or update, sends a Telegram notification, and executes the
  Gradle build and test tasks.*
- **main.yml** — *Runs on every merge to main and executes the Gradle build and test tasks.*
- **update-gradle-wrapper.yml** — *Checks for Gradle Wrapper updates and creates a pull request if any are found.*
- **upgrade-quarkus-version.yml** — *Checks for quarkus updates and creates a pull request if there is a new version.*

## 🔑 Actions secrets

| Secret                       | Description                                                                                                                                                                                                                                                                    |
|:-----------------------------|:-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| **CI_PAT**                   | Used to automatically create pull requests when Gradle Wrapper or Quarkus updates are detected. Also required to trigger workflows, since PRs created by the GitHub Actions bot do not start workflows automatically. This token must be updated periodically when it expires. |
| **TELEGRAM_CHAT_ID**         | ID of the Telegram group where notifications will be sent.                                                                                                                                                                                                                     |
| **TELEGRAM_GH_PR_BOT_TOKEN** | Token of the Telegram bot used to send notifications when a pull request is created.                                                                                                                                                                                           |
| **TELEGRAM_GH_PR_TOPIC_ID**  | ID of the Telegram topic where notifications will be sent when a pull request is created.                                                                                                                                                                                      |

## 🤖 Dependabot secrets

| Secret                       | Description                                                      |
|:-----------------------------|:-----------------------------------------------------------------|
| **TELEGRAM_CHAT_ID**         | Uses the same secrets and setup as listed under Actions Secrets. |
| **TELEGRAM_GH_PR_BOT_TOKEN** | Uses the same secrets and setup as listed under Actions Secrets. |
| **TELEGRAM_GH_PR_TOPIC_ID**  | Uses the same secrets and setup as listed under Actions Secrets. |

---

## 🛠️ Tech Stack

- Java 21
- Quarkus
- REST
- Flyway
- Hibernate Validator
- Messaging - Kafka Connector
- REST Jackson
- Jacoco
- YAML Configuration
- Hibernate ORM with Panache
- Scheduler
- JDBC Driver - PostgreSQL
- JUnit 5
- RestAssured

<hr>

## Running the application in dev mode

You can run your application in dev mode that enables live coding using:

```shell script
./gradlew quarkusDev
```

> **_NOTE:_**  Quarkus now ships with a Dev UI, which is available in dev mode only at <http://localhost:8080/q/dev/>.

## Packaging and running the application

The application can be packaged using:

```shell script
./gradlew build
```

It produces the `quarkus-run.jar` file in the `build/quarkus-app/` directory.
Be aware that it’s not an _über-jar_ as the dependencies are copied into the `build/quarkus-app/lib/` directory.

The application is now runnable using `java -jar build/quarkus-app/quarkus-run.jar`.

If you want to build an _über-jar_, execute the following command:

```shell script
./gradlew build -Dquarkus.package.jar.type=uber-jar
```

The application, packaged as an _über-jar_, is now runnable using `java -jar build/*-runner.jar`.

## Creating a native executable

You can create a native executable using:

```shell script
./gradlew build -Dquarkus.native.enabled=true
```

Or, if you don't have GraalVM installed, you can run the native executable build in a container using:

```shell script
./gradlew build -Dquarkus.native.enabled=true -Dquarkus.native.container-build=true
```

You can then execute your native executable with: `./build/ld-cedears-balance-tracker-1.0-SNAPSHOT-runner`

If you want to learn more about building native executables, please consult <https://quarkus.io/guides/gradle-tooling>.