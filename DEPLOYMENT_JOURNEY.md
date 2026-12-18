# Deployment Journey: from my PC to AWS EC2

This file explains **what we built, how it works, and every step we did** to put the
Job Portal on a real server on the internet. It is written in simple words.
`<SERVER-IP>` means the public IP shown on your EC2 page (it can change, see the rules at the end).

---

## 1. The result in one minute

| Item | Value |
|---|---|
| Website | `http://<SERVER-IP>` (plain HTTP, no HTTPS yet) |
| Server | AWS EC2 `t3.small` (2 vCPU, 2 GiB RAM), Amazon Linux 2023, Sydney (`ap-southeast-2`) |
| Extra memory | 1 GB swap file (a safety net on disk) |
| Disk | 8 GB (about 4.5 GB was free before the downloads) |
| What runs | 4 Docker containers: `frontend`, `app`, `mysql`, `redis` |
| How it was delivered | PC -> Docker Hub -> server (`docker push`, then `docker compose pull`) |
| Memory used by the 4 containers | about 630 MiB (limits add up to 1,368 MiB) |
| Removed on purpose | Kafka and Mailpit (the "email the recruiter" feature) |

---

## 2. Architecture (the big picture)

### 2.1 Where everything lives

```
                          YOUR PC (Windows)
         code --> docker build --> image --> docker push
                                                |
                                                v
                                       DOCKER HUB (public)
                                   amandeep90/jobportal-app
                                   amandeep90/jobportal-frontend
                                                |   docker compose pull
                                                v
 +------------------------ AWS  (Sydney, ap-southeast-2) -------------------------+
 |  Security group (the firewall):  port 22 = SSH, only my IP                       |
 |                                  port 80 = everyone (the website)                |
 |  +--------------- EC2 server: t3.small, 2 GiB RAM + 1 GB swap ---------------+   |
 |  |   Docker network "jobportal_default"  (private, inside the server)        |   |
 |  |                                                                           |   |
 |  |   [ frontend : nginx :80 ] --/api/--> [ app : Spring Boot :8080 ]         |   |
 |  |         ^                                  |                 |            |   |
 |  |         | port 80                          v                 v            |   |
 |  |   the ONLY open door               [ mysql :3306 ]     [ redis :6379 ]    |   |
 |  |                                    data volume on disk  (cache, in RAM)   |   |
 |  +---------------------------------------------------------------------------+   |
 +----------------------------------------------------------------------------------+
         ^
   Browser:  http://<SERVER-IP>
```

The most important idea: **only one door is open to the internet (port 80, the frontend).**
The app, MySQL and Redis cannot be reached from outside. They talk to each other inside
the private Docker network, using the service names `app`, `mysql` and `redis` as addresses.

### 2.2 The 4 containers

| Container | Image | Job | Memory limit |
|---|---|---|---|
| `frontend` | `amandeep90/jobportal-frontend` (React built into files, served by nginx) | Shows the website. Forwards `/api/...` to the app. | 64 MB |
| `app` | `amandeep90/jobportal-app` (Spring Boot, Java 21) | All the logic: login, jobs, companies, applications. | 640 MB (Java heap max 384 MB) |
| `mysql` | `mysql:8.4` | Stores users, companies, jobs, candidates, applications. | 600 MB |
| `redis` | `redis:7` | Remembers the first page of jobs so it loads fast. | 64 MB |

### 2.3 What happens when someone uses the site

**Opening the site and logging in**

```mermaid
sequenceDiagram
    participant B as Browser
    participant N as frontend (nginx)
    participant A as app (Spring Boot)
    participant D as mysql
    B->>N: GET http://SERVER-IP/
    N-->>B: React website (static files)
    B->>N: POST /api/auth/login
    N->>A: forwarded (proxy_pass http://app:8080)
    A->>D: find user by email
    A->>A: check the BCrypt password hash
    A-->>B: JWT token (valid for 1 hour)
```

**Showing jobs (with the Redis cache) and applying**

```mermaid
sequenceDiagram
    participant B as Browser
    participant A as app
    participant R as redis
    participant D as mysql
    B->>A: GET /api/jobs?page=0  (Bearer token)
    A->>A: check token signature and expiry
    A->>R: is page 0 cached?
    alt cache hit
        R-->>A: yes, here it is
    else cache miss
        A->>D: read the first 5 jobs
        A->>R: save for 10 minutes
    end
    A-->>B: jobs
    B->>A: POST /api/applications  (job seeker)
    A->>D: save application (a second apply to the same job gives 409)
    A-->>B: 201 Created
```

### 2.4 Security design

- **Login = JWT token.** The server signs it with `JWT_SECRET` (HS256). It lasts 1 hour.
  Every other request must send `Authorization: Bearer <token>`.
- **Passwords** are stored as BCrypt hashes, never as plain text.
- **Roles:** `RECRUITER` and `JOB_SEEKER`. A recruiter can only see applications to their own jobs.
- **Secrets** (`DB_PASSWORD`, `JWT_SECRET`) live only in the server file `~/jobportal/.env`,
  made with random values on the server, readable only by you (`chmod 600`).
  They are not in the code and not in the Docker images, so public images are safe.
- **Firewall:** only port 80 (everyone) and port 22 (only your IP). MySQL, Redis and the app are not exposed.
- **Not done yet:** HTTPS. Passwords travel as plain HTTP for now, so treat it as a learning/demo site.

### 2.5 Data and storage

- MySQL database name: `job_portal`. The app creates and updates the tables itself
  (`spring.jpa.hibernate.ddl-auto=update`), so there is nothing to import.
- MySQL files live in the Docker volume `jobportal_mysql-data`. It survives restarts and
  `docker compose down`. It is **deleted by `docker compose down -v`**.
- Redis only holds a cache that can be rebuilt, so losing it loses nothing.
- Container logs are capped at 10 MB x 3 files per container, so they cannot fill the disk.

### 2.6 The memory budget (why `t3.small`)

| | MiB |
|---|---|
| OS + Docker | about 220 |
| app (measured) | about 370 |
| mysql (measured, with tuning) | about 240 |
| frontend + redis | about 18 |
| **Total used** | **about 850 of 1,900** |
| Swap (safety net) | 1,024 extra |

On the old `t3.micro` (913 MiB) it could not fit. Kafka alone wants about 1 GB of memory.

### 2.7 How a new version travels

```
 change code on PC
      |
 docker compose build app        (Maven builds the jar inside Docker)
      |
 docker tag + docker push        (upload to Docker Hub)
      |
 on the server:  docker compose pull   (download the new image)
                 docker compose up -d  (replace the running container)
```

---

## 3. The journey (every step we did, in order)

### Step 1: Run the project on my PC

```powershell
docker compose up --build
```
- Needs **Docker Desktop to be running** first. (Our first try failed with
  `failed to connect to the docker API ... dockerDesktopLinuxEngine`. That error just means Docker Desktop was off.)
- It reads `docker-compose.yml`, builds the app and the website, and starts everything.
- The database was new and empty, so we had to **register a new account** before logging in (a `401` on login meant the account did not exist yet).
- Useful checks: `docker ps` (running containers), `docker images` (stored images).

### Step 2: Decide how to deploy for free

- AWS Free plan: about 200 USD of credits for 6 months. After that, or when the credits end, it costs money.
- Plan: **one EC2 server running Docker Compose.** AWS's managed Redis and Kafka are not free, so one server is the cheap way.
- Your server started as `t3.micro` with only 913 MiB of RAM.

### Step 3: Find the memory problem and remove Kafka + Mailpit

- Kafka needs about 1 GB alone. The whole stack needed 2 GB or more.
- Kafka and Mailpit were used for **one feature only**: emailing the recruiter when someone applies. Mailpit is a fake inbox, so no real person got those emails anyway.
- We removed: the `notification` package, the Kafka and mail libraries in `pom.xml`, their settings in `application.properties`, both compose services, and the README parts.
- We kept **Redis**, because the jobs list and posting a job use it.
- We checked it: the code compiled, 24 unit tests passed, and a full test (register, login, company, job, profile, apply, duplicate apply, review) passed in a separate test project that we deleted afterwards. Saved in git as the commit `Remove Kafka and email notifications`.

### Step 4: Build the new image and push it to Docker Hub

```powershell
docker login
docker compose build app
docker tag jobportal-app amandeep90/jobportal-app:latest
docker push amandeep90/jobportal-app:latest
```
- `docker login`: sign in to Docker Hub (type the password in the terminal only).
- `build`: turns the code into an image.
- `tag`: gives the image its Docker Hub name.
- `push`: uploads it. The server can only download what is on Docker Hub, and the old image there still had Kafka.
- The frontend did not change, so it did not need a new push.

### Step 5: Make the server bigger (AWS console)

1. EC2 -> Instances -> **Instance state -> Stop instance** (never *Terminate*, that deletes the server).
2. **Actions -> Instance settings -> Change instance type -> `t3.small`**.
3. **Instance state -> Start instance**.
- Disk and installed software stay. The **public IP changes** after a stop/start.

### Step 6: Connect to the server again

```powershell
cd $HOME\Downloads
ssh -i job-portal-key.pem ec2-user@<SERVER-IP>
free -h
```
- `ssh` opens a terminal on the server. The `.pem` file is your key (like a password file, keep it private).
- The first time on a new IP it asks `yes/no`. Type `yes`.
- `free -h` showed 1.9 GiB total, so the resize worked.

### Step 7: Install the Docker Compose plugin

```bash
sudo mkdir -p /usr/local/lib/docker/cli-plugins
sudo curl -SL https://github.com/docker/compose/releases/latest/download/docker-compose-linux-x86_64 -o /usr/local/lib/docker/cli-plugins/docker-compose
sudo chmod +x /usr/local/lib/docker/cli-plugins/docker-compose
docker compose version
```
- Amazon Linux has Docker but not the `docker compose` command. We downloaded it once.

### Step 8: Add a swap file

```bash
sudo dd if=/dev/zero of=/swapfile bs=1M count=1024
sudo chmod 600 /swapfile
sudo mkswap /swapfile
sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab
free -h
```
- Swap = disk space used as emergency memory. Slower than RAM, but it stops a container from being killed in a short memory spike.
- The `/etc/fstab` line turns it on again after every reboot. A typo in that file can stop a server from booting, so copy it exactly.

### Step 9: Put the project files on the server

On the server:
```bash
mkdir -p ~/jobportal
df -h /
```
On the PC (a second PowerShell window):
```powershell
cd C:\Users\Admin\Documents\jobportal
scp -i $HOME\Downloads\job-portal-key.pem docker-compose.server.yml ec2-user@<SERVER-IP>:~/jobportal/docker-compose.yml
```
On the server again, create the passwords file (the server makes random secrets):
```bash
cd ~/jobportal
cat > .env <<EOF
DB_PASSWORD=$(openssl rand -hex 16)
JWT_SECRET=$(openssl rand -hex 32)
EOF
chmod 600 .env
docker compose config --quiet && echo "compose file OK"
```
- `scp` copies a file from the PC to the server over SSH.
- `docker-compose.server.yml` (made for this server) differs from the local file: website on port 80, API port not published, `restart: unless-stopped`, memory limits, capped logs, quiet logging, a smaller MySQL.

### Step 10: Download and start

```bash
cd ~/jobportal
docker compose pull
docker image prune -f
docker compose up -d
docker compose ps
docker compose logs --tail 15 app
```
- `pull`: downloads the images. `prune -f`: deletes unused old images to save disk.
- `up -d`: starts everything in the background.
- Success looked like: 4 containers `Up`, MySQL `healthy`, and the log line `Started JobportalApplication in 13 seconds`.

### Step 11: Test in the browser

Open `http://<SERVER-IP>` (use `http://`, not `https://`). Register a recruiter, create a company, post a job. In a private window register a job seeker, create a profile and apply. The recruiter sees the application.

---

## 4. Command dictionary

| Command | Simple meaning |
|---|---|
| `ssh -i key.pem ec2-user@IP` | Open a terminal on the server |
| `scp -i key.pem file user@IP:path` | Copy a file from my PC to the server |
| `sudo` | Run as administrator |
| `mkdir -p folder` | Make a folder (no error if it exists) |
| `cd folder` | Go into a folder |
| `ls -la` | List files, including hidden ones like `.env` |
| `cat > file <<EOF ... EOF` | Write the lines in between into a file |
| `chmod 600 file` | Only the owner can read or write the file |
| `chmod +x file` | Make a file runnable |
| `curl -SL URL -o file` | Download a file |
| `free -h` | Show memory (RAM and swap) |
| `df -h /` | Show disk space (look at `Avail`) |
| `dd`, `mkswap`, `swapon` | Create, format and turn on the swap file |
| `openssl rand -hex 16` | Make a random 32-character secret |
| `docker images` | List stored images |
| `docker ps` / `docker ps -a` | List running / all containers |
| `docker login` | Sign in to Docker Hub |
| `docker tag A B` | Give image A a second name B |
| `docker push NAME` | Upload an image to Docker Hub |
| `docker compose build app` | Build the app image from the code (on my PC) |
| `docker compose config --quiet` | Check the compose file and `.env` for mistakes |
| `docker compose pull` | Download the newest images |
| `docker compose up -d` | Start (or update) everything in the background |
| `docker compose ps` | Show the state of this project's containers |
| `docker compose logs --tail 30 app` | Show the last 30 log lines of `app` |
| `docker compose logs -f app` | Watch the log live (Ctrl+C to stop watching) |
| `docker compose restart app` | Restart one container |
| `docker compose down` | Stop and remove the containers (data stays) |
| `docker image prune -f` | Delete unused images |
| `docker stats --no-stream` | Show memory use of each container |

Words: **image** = a packed program, **container** = a running copy of an image,
**volume** = a folder that keeps data safe, **Docker Hub** = a website that stores images,
**security group** = the firewall of an EC2 server, **swap** = disk used as extra memory,
**`.env`** = a file of secret settings, **JWT** = the login token, **nginx** = the small web server in the frontend container.

---

## 5. Everyday commands (run on the server in `~/jobportal`)

```bash
docker compose ps                    # are all 4 running?
docker compose logs --tail 50 app    # what is the app saying?
docker compose restart app           # restart only the app
docker stats --no-stream             # memory per container
free -h                              # server memory
df -h /                              # disk space
```

### Release a new version of the app
```powershell
# on the PC
docker compose build app
docker tag jobportal-app amandeep90/jobportal-app:latest
docker push amandeep90/jobportal-app:latest
```
```bash
# on the server
cd ~/jobportal
docker compose pull
docker compose up -d
docker image prune -f
```
If you change `docker-compose.server.yml`, copy it again with `scp` first.

---

## 6. Rules (what not to do)

1. **Do not run `docker compose down -v`.** The `-v` deletes the database.
2. **Do not recreate `.env` after the first start.** MySQL stored the first password. A new one locks the app out.
3. **Never paste `.env`, the `.pem` key or any password into chats or GitHub.**
4. **The public IP changes** every time the instance is stopped and started. Look up the new IP in the EC2 console (an Elastic IP would keep it fixed).
5. **Never choose Terminate** unless you want to delete the server.
6. If SSH says `Connection timed out`, your own internet IP probably changed. Edit the port 22 rule in the security group and set the source to **My IP** again.

---

## 7. Still to do / ideas

- [ ] **Security group:** remove the port **8080** rule. The website does not need it. (Step 9 of the plan.)
- [ ] **Billing alert:** AWS Billing -> Budgets, for example at 5 USD, so credits never surprise you.
- [ ] Remember the Free plan ends after 6 months or when credits run out. Stop or terminate the server when you are done.
- [ ] Not tested yet: a full server reboot with the stack running. The containers should come back by themselves (`restart: unless-stopped`). After a reboot, check with `docker compose ps`.
- [ ] Optional: Elastic IP (fixed address), a domain name, and HTTPS (Let's Encrypt is free).
- [ ] Optional: email notifications again later (the roadmap line in the README), using a real mail service instead of Kafka.
- [ ] Optional: backups of MySQL, for example `docker compose exec mysql mysqldump ...`.

---

## 8. If something breaks

| Problem | What to check |
|---|---|
| Website does not open | Is the instance Running? New public IP? Port 80 in the security group? `http://` not `https://`? |
| Website opens, login fails | `docker compose logs --tail 30 app` |
| A container keeps restarting | `docker compose ps`, then its logs. Check `free -h` for memory. |
| `no space left on device` | `df -h /`, then `docker image prune -f` |
| `docker: command not found` or permission errors | Log out and in again after the `docker` group change, or use `sudo` |
