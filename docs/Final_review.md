 Final code review: 

Java project build  :pass 

Junit test :Pass (5 passed, 0 fail) 

Docker image build  :pass 

Docker container runs :pass 

User login and booking :pass 

Monitoring and deployment and recovery :pass 

 

limitation: 
The database is stored inside the Docker container, Deleting the container may cause data loss and Using a Docker Volume will improve data continuity. 
