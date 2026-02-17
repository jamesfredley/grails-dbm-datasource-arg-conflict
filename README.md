# Gradle dbm* Tasks Fail with --dataSource Parameter — Sample Application

Demonstrates that Gradle `dbm*` tasks (database migration commands) fail when `--dataSource` is passed via `-Pargs`, because Spring Boot intercepts the argument as a property override, corrupting GORM's datasource configuration.

## Bug Description

When running a database migration command against a secondary datasource via Gradle:

```bash
./gradlew dbmStatus -Pargs="--dataSource=secondary"
```

The application context fails to load. Spring Boot's `SpringApplication.run()` interprets `--dataSource=secondary` as a command-line property override, setting `dataSource=secondary` (a String). GORM expects `dataSource` to be a Map containing `url`, `username`, etc. — the String value corrupts the configuration.

## Root Cause

`GrailsApplicationContextCommandRunner.run()` passes ALL arguments to `super.run(args)` (which is `SpringApplication.run()`). Spring Boot interprets `--key=value` arguments as property overrides via `CommandLinePropertySource`. The `--dataSource=secondary` argument is intended for the Grails migration command (parsed by `CommandLineParser`), NOT for Spring Boot.

## How to Reproduce

### 1. Verify app starts normally

```bash
./gradlew bootRun
# Visit http://localhost:8080/bugDemo/index
# Returns JSON confirming bug presence
# Kill the process (Ctrl+C)
```

### 2. Verify default datasource dbm command works

```bash
./gradlew dbmStatus
# Should succeed — no --dataSource arg to corrupt
```

### 3. Reproduce the bug

```bash
./gradlew dbmStatus -Pargs="--dataSource=secondary"
# FAILS — Spring Boot corrupts the dataSource config
```

### 4. Workaround via grailsw CLI

```bash
./grailsw dbm-status --dataSource=secondary
# WORKS — different argument parsing path avoids Spring Boot interception
```

## Expected Error Output

When reproducing with `./gradlew dbmStatus -Pargs="--dataSource=secondary"`:

```
Error creating bean with name 'hibernateDatastore':
  Failed to instantiate [org.grails.orm.hibernate.HibernateDatastore]:
    Constructor threw exception

Caused by: java.lang.IllegalArgumentException: wrong number of arguments
  at ... ConfigurationBuilder.buildRecurse(ConfigurationBuilder.groovy:394)
```

The `ConfigurationBuilder` expects `dataSource` to be a Map (with `url`, `username`, `password`, etc.) but Spring Boot's `CommandLinePropertySource` overwrites it with the String `"secondary"`.

## Affected Commands

This bug affects **every Grails command** that passes `--` prefixed arguments when run via Gradle's `ApplicationContextCommandTask`. The task spawns `GrailsApplicationContextCommandRunner` which passes ALL args to `SpringApplication.run()`.

### Database Migration Plugin (30+ commands)

All `dbm-*` commands accept these `--` options, all of which trigger the bug:

| Option | Example | Effect When Intercepted |
|--------|---------|------------------------|
| `--dataSource=<name>` | `--dataSource=analytics` | Corrupts `dataSource` config (Map → String) |
| `--contexts=<list>` | `--contexts=production` | Sets `contexts=production` property |
| `--defaultSchema=<name>` | `--defaultSchema=public` | Sets `defaultSchema=public` property |
| `--verbose` | `--verbose` | Sets `verbose=` property |
| `--add` | `--add` | Sets `add=` property |

### Spring Security Plugin

| Command | Option | Effect |
|---------|--------|--------|
| `s2-quickstart` | `--groupClassName=RoleGroup` | Sets `groupClassName=RoleGroup` property |

### Custom ApplicationCommand Implementations

Any custom command (created via `grails create-command`) that accepts `--` options is affected when run via `./gradlew runCommand -Pargs="my-command --option=value"`.

### GrailsApplicationScriptRunner (runScript task)

The `runScript` Gradle task uses `GrailsApplicationScriptRunner`, which has the same `super.run(args)` pattern. If scripts are run with `--` args via `./gradlew runScript -Pargs="myscript.groovy --option=value"`, the same corruption occurs.

## Setup

Two H2 in-memory databases (primary + secondary) with Liquibase migration changelogs:

- **Primary** (`dataSource`): `item` table — `changelog.groovy`
- **Secondary**: `metric` table — `changelog-secondary.groovy`

Domains: `Item` (primary), `Metric` (secondary with `datasource 'secondary'` in mapping).

## Environment

- Grails: 7.0.7
- GORM: 7.0.7
- Spring Boot: 3.5.10
- Groovy: 4.0.30
- JDK: 17
