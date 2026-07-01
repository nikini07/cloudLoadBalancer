## Cloud Load Balancer

## Docker Container Architecture
This application uses a multi-container Docker setup with the following services:

### Containers Defined in `docker-compose.yml`:
- main-container
- load balancer container
- file partitioning container
- 2 file storage containers

MySQL database Container:
The MySQL database runs in a separate container that was created independently and connected to the same network.
The lamp-server was set up following Lab 12 instructions.

### How I created the lamp-server container

Create lamp-server
```
docker volume create lamp
```
Run lamp-server container
```
docker run -it --name lamp-server \
  -p "8080:80" \
  -p "3306:3306" \
  -v lamp:/app \
  mattrayner/lamp:latest-1804
```
Connect to the same network as the rest
```
docker network connect comp20081_network lamp-server
```
