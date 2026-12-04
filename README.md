# IES Scheduling Core

Core of the central scheduling of the IES: tasks with a `ONCE` or `CRON` trigger, use cases and ports.
It is free of Spring and Jackson databind. The persistence and the engine live in the IES repository
(`ies-scheduling-adapter`).

Currently it contains the scheduled actions of entries (publish, depublish, delete at a point in
time). The task model follows step by step.

## Build

```bash
mvn verify
```
