This file provide an detailed instructions for deploying + monitoring + recovering the Healme app.
reading this file will help the team member to reproduce the local deployment and solve the basic operational issues.

-Requirements:
1-Docker desktop
2-Java JDK 21 and Maven
3-Healme project files
4-Port 8087 available

-Deployment:

step 1:test the project : mvn clean test
step 2:Biuld the Docker image  : docker build -t heal-me-server:v3 .
step 3:Run the container : docker run -d --name healme-v3 -p 127.0.0.1:8087:8087 heal-me-server:v3
step 4: verify the server :
docker ps
docker logs healme-v3

result : the container run smoothly and the server listning on port 8087.


-Functional verification :
starting the javaFX client : mvn javafx:run

**two function was tested successfully on Docker server : 1- patient login 2- book an appointment.

-Monitoring:
use :
"docker ps"
*To make sure that the container is operating correctly.
"docker logs healme-v3"
*to identify the server errors.
"docker stats --no-stream healme-v3"
*to  monitor the CPU and the memory usage.

-Recovery:
in case the server stops use:
docker stop healme-v3
docker start healme-v3
docker ps

This will restart the server without recreating it.

**recovery was tested by stopping and restarting the container successfully.

** limitation: The database is stored inside the Docker container, Deleting the container may cause data loss and Using a Docker Volume will improve data continuity.
