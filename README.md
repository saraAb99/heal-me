# HealMe3

HealMe3 helps university students book appointments with a therapist and find wellbeing resources.

## Project structure

- [docs/healme3.zip](docs/healme3.zip) contains the JavaFX client, Java server, tests and Dockerfile for HealMe3.
- [docs/runbook.md](docs/runbook.md) covers deployment, monitoring and recovery.
- The top-level `client/` and `server/` folders belong to the earlier prototype.

## Development setup

The HealMe3 server is written in Java 21 and runs inside Docker.

Start Docker Desktop and make sure port 8087 is free. Extract `docs/healme3.zip` and open a terminal in the extracted `HealMe` folder containing both `pom.xml` and `Dockerfile`.

### Build and run the server

```bash
docker build -t heal-me-server:v3 .
docker run -d --name healme-v3 -p 127.0.0.1:8087:8087 heal-me-server:v3
```

### Check the server

```bash
docker ps
docker logs healme-v3
```

Check that `healme-v3` is running and the logs show `Heal Me server listening on 127.0.0.1:8087`.

To try the app, install JDK 21 and Maven on your computer. With the container running, start the JavaFX client from the same folder.

```bash
mvn javafx:run
```

### Stop and restart the server

Stop the container with `docker stop healme-v3`. To run it again, use `docker start healme-v3`. Removing the container also removes the SQLite database stored inside it.
