# ThinkCode — Socratic AI Debugging Tutor

ThinkCode is an AI-powered debugging tutor designed to help beginner programmers learn how to identify and fix programming errors instead of simply copying corrected code.

It analyses the student's submitted code and problem description, then uses guided questions and progressive hints to help the student discover the mistake independently.

## Key Features

* **Prompt Engineering & Guardrails:** Enforces strict Socratic constraints at the system-prompt level so the LLM diagnoses the root cause internally while withholding complete solutions.
- **AI-Powered Debugging:** Analyses submitted code and guides students through debugging.
- **Multiple Programming Languages:** Supports Java, Python, C, C++, and JavaScript.
- **Four Progressive Hint Levels:** Starts with gentle observations and gradually provides more specific guidance.
- **Socratic Learning:** Asks one guiding question at a time instead of immediately providing the solution.
- **Multi-Turn Conversations:** Maintains session context and conversation history.
- **Updated Code Submission:** Allows students to submit revised code during the tutoring session.

## Technologies Used

- Frontend: HTML, CSS, JavaScript
- Backend: Java
- AI Integration: Groq API
- Server: Java `HttpServer`
- Deployment: Docker and Render

## How It Works

1. The student selects a programming language.
2. The student submits code and describes the problem.
3. The Java backend sends the information to the Groq AI API.
4. The AI tutor analyses the code and responds with a guiding question.
5. The student responds and can submit updated code.
6. ThinkCode continues providing progressive hints to encourage independent debugging.

## Architecture

```text
Student
   |
   v
Frontend (HTML, CSS, JavaScript)
   |
   | HTTP Requests (JSON)
   v
Java Backend (HttpServer)
   |
   | HTTPS API Request
   v
Groq AI API
   |
   | AI-generated guidance
   v
Java Backend
   |
   v
Frontend displays tutor response
```

## Project Structure

```text
ThinkCode/
│
├── index.html
├── style.css
├── app.js
├── Server.java
├── Dockerfile
└── README.md
```

## Running the Project Locally

**1. Configure the Groq API key**

Set your API key as an environment variable.

For Windows PowerShell:

```powershell
$env:GROQ_API_KEY="your-api-key"
```

**2. Compile the Java backend**

```bash
javac Server.java
```

**3. Start the server**

```bash
java Server
```

**4. Open the application**

Open the local server URL in your browser.

## Important Note

ThinkCode uses AI to analyse submitted code and provide debugging guidance. It does not currently compile or execute the student's code.

## Project Goal

To encourage independent problem-solving and improve programming and debugging skills through interactive AI-guided learning.