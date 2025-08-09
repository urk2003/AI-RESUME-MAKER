# AI RESUME MAKER

An AI-powered resume generator built with **Spring Boot**, **Spring AI**, and **Ollama** running the **DeepSeek** model. Users can input a free-form description of their experience, and the backend generates a fully editable resume in HTML format with multiple template choices.

## ✨ Features

- **🤖 AI Resume Generation** — Uses DeepSeek (via Ollama) for structured JSON output
- **✏️ Editable HTML** — Generated resume can be edited directly in the browser before download
- **🎨 Multiple Templates** — Support for selecting from up to 10 different resume designs
- **🛡️ Fallback Parsing** — Heuristic extraction if the AI is offline or returns invalid JSON
- **🔧 Error-Free Thymeleaf** — Safe bracket syntax for map access (`${ed['degree']}`)
- **📊 Normalization** — Ensures consistent data shapes for skills, experience, education

## 🔧 Requirements

- **Java 17** or later (Java 23 tested)
- **Maven 3.9+**
- **8GB RAM** minimum (for local AI model)
- **Ollama** installed locally
- **DeepSeek model** pulled via Ollama

## 🚀 Setup

### 1. Clone & Build

```bash
git clone https://github.com/urk2003/resume-ai-backend.git
cd resume-ai-backend
mvn clean install
```

### 2. Install Ollama & Pull Model

```bash
# Install Ollama from https://ollama.ai/download
ollama pull deepseek-r1:1.5b
```

### 3. Configure Spring AI

In `src/main/resources/application.properties`:

```properties
server.port=8080
spring.ai.ollama.base-url=http://localhost:11434
spring.ai.ollama.chat.model=deepseek-r1:1.5b
spring.ai.ollama.chat.options.temperature=0.2
spring.ai.ollama.chat.options.num_ctx=2048
```

## 🏃‍♂️ Running

```bash
mvn spring-boot:run
```

Access the app at: **http://localhost:8080**

## 📖 Usage

1. **Input Description** — Enter a brief description of your career, skills, and achievements
2. **AI Processing** — Backend sends this to DeepSeek (via Ollama) using a prompt template
3. **Structured Response** — AI responds with structured JSON → normalized into a consistent shape
4. **Render & Edit** — Thymeleaf renders the resume with editable fields (`contenteditable="true"`)
5. **Template Selection** — Choose from 10 templates (frontend switcher)
6. **Save & Download** — Edit inline → Save/Download as HTML, PDF, or JSON

## 📁 Project Structure

```
resume-ai-backend/
├── src/main/java/com/resume/backend/
│   ├── controller/ResumeController.java
│   ├── service/ResumeService.java
│   ├── service/ResumeServiceImpl.java
│   └── model/...
├── src/main/resources/
│   ├── templates/resume.html
│   ├── templates/resume-template2.html
│   ├── application.properties
│   └── resume_prompt.txt
└── pom.xml
```

## 🔄 Workflow

```mermaid
flowchart LR
    A[User Inputs Career Description] --> B[Spring Boot Backend]
    B --> C[Ollama API]
    C --> D[DeepSeek Model]
    D --> E[Structured JSON Resume Data]
    E --> F[ResumeServiceImpl Normalization]
    F --> G[Thymeleaf Resume Template]
    G --> H[Editable Resume in Browser]
    H --> I[User Chooses Template / Edits / Downloads]
```

## 🔌 API

### POST `/generate-resume`

**Request:**
```json
{
  "description": "5 years Java dev, worked on REST APIs, SQL, AWS..."
}
```

**Response:**
```json
{
  "data": {
    "name": "John Doe",
    "email": "john@example.com",
    "phone": "+1 123 456 7890",
    "summary": "Experienced backend engineer...",
    "skills": ["Java", "Spring Boot", "REST APIs"],
    "experience": [
      {
        "role": "Software Engineer",
        "company": "Tech Corp",
        "duration": "2020 — Present",
        "bullets": ["Built REST APIs", "Optimized SQL queries"]
      }
    ],
    "education": [
      {
        "degree": "B.Tech in CS",
        "school": "Example University",
        "year": "2019"
      }
    ]
  }
}
```

## 🛠️ Development Notes

The AI prompt template (`resume_prompt.txt`) follows this structure:

```
You are a resume generator. Output only JSON with keys:
name, email, phone, summary, skills, experience, education.

User input:
{{USER_INPUT}}
```

## 📄 License

**MIT License** © 2025 Utkarsh Rajesh Khandelwal

## 👤 Author

**Utkarsh Rajesh Khandelwal**
- 📧 Email: [ukhandelwal998@gmail.com](mailto:ukhandelwal998@gmail.com)
- 🔗 [LinkedIn](https://www.linkedin.com/in/urk2003/) | [GitHub](https://github.com/urk2003)

---

⭐ **Star this repo if you find it helpful!**