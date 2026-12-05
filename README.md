# ThinkCode — Socratic AI Debugging Tutor

ThinkCode is a full-stack web application designed to help beginner programmers learn *how* to debug code rather than simply copying AI-generated fixes. Instead of outputting corrected code, the tutor analyzes the student's code and error message, tracks session state, and asks **one targeted guiding question at a time** across progressive hint levels.

---

## Key Engineering Highlights

* **Zero-Framework Java Backend:** Built using Java's built-in `com.sun.net.httpserver.HttpServer` and `java.net.http.HttpClient`—demonstrating core HTTP request/response handling, REST endpoints (`/api/start`, `/api/reply`), and custom JSON parsing/escaping without external dependencies.
* **Stateful Multi-Turn Tutoring:** Maintains an in-memory session store (`HashMap` + `AtomicInteger`) tracking code context, conversation history, and escalating hint levels (`Level 1` observation -> `Level 2` concept nudge -> `Level 3+` targeted direction).
* **Prompt Engineering & Guardrails:** Enforces strict Socratic constraints at the system-prompt level so the LLM diagnoses the root cause internally while withholding complete solutions.
* **Resilient API Integration:** Secures credentials via environment variables (`GEMINI_API_KEY`) and implements automatic retry handling for transient `503` service spikes.
* **Containerized Cloud Deployment:** Packaged with a multi-stage-ready `Dockerfile` (`eclipse-temurin:17-jdk`) supporting dynamic port binding (`PORT`) for cloud hosting.

---

## Architecture

```text
Browser (HTML / CSS / Vanilla JS)
       │
       │  POST /api/start, /api/reply (JSON)
       ▼
Java Backend (HttpServer + Session Manager)
       │
       │  HTTPS POST + x-goog-api-key (Env Var)
       ▼
Google Gemini API (Socratic Prompt Guardrails)
```