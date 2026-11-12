Heal Me

Heal Me is a  mental health support application for the university student, It helps students book an appointments with a therapist and have access to  wellbeing resources .

## Project Structure

- `client/` — User interface files.
- `server/` — Server and API files.
- `docs/` — Project documentation and architecture diagram.

## Development Setup

The Heal Me server is written in Java 21 and runs inside Docker.

### Build the Docker Image

Open a terminal in the `server` folder and run:

```bash
docker build -t heal-me-server .
```

### Run the Docker Container

```bash
docker run --name heal-me-container -p 8080:8080 heal-me-server
```

### Test the Server

Open `http://localhost:8080` in a browser.

Expected response: `Heal Me Server is running!`

### Stop the Container

Press `Ctrl + C` in the terminal running the server.

Branching policy:
-	The “Main” branch is the default copy, and direct commits should be avoided 
-	Each change will be in separated branch 
-	Pull request must be explained 
-	At least one member must review the pull request before merging 

