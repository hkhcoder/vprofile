# VProfile (v3)

Multi-tier Java web application used in the **Decoding DevOps** course.

vProfile is a small social network for DevOps people: a feed of posts with photos,
likes, comments, follows, profiles and notifications. Every page exercises a part
of the stack, so you can see each service doing its job:

| Feature | Service it shows |
|---------|------------------|
| Login, posts, likes, comments, follows, uploaded pictures | **MySQL** (pictures are stored in the database) |
| Profile cards with a *Served from Memcached / From MySQL* badge, the `/users` demo page | **Memcached** |
| Notifications (like, comment, follow), the `/user/rabbit` status page | **RabbitMQ** |
| *Improve with AI*, *Suggest a bio*, the **@vbot** assistant, the `/user/ai` page | **Ollama** AI server (a small open model) |
| *served by &lt;host&gt;* in the page footer | **Tomcat** app server behind the proxy |
| Everything, through port 80 | **Nginx** reverse proxy (pictures up to 5 MB) |

If Memcached, RabbitMQ or Ollama is down the site keeps working: profiles are read
from MySQL, notifications are written straight to MySQL, and the AI buttons say
"AI is offline". The badges and the `/user/rabbit` and `/user/ai` pages show what happened.

## Prerequisites
- JDK 21 (LTS)
- Maven 3.9
- MySQL 8.4 (LTS)

## Technologies / service versions

| Tier            | Service      | Version            | Host (Vagrant) |
|-----------------|--------------|--------------------|----------------|
| Web / proxy     | Nginx        | distro package     | web01          |
| Application     | Tomcat       | 11.0.x             | app01          |
| Runtime         | Java         | 21 (LTS)           | app01          |
| Message broker  | RabbitMQ     | 4.x                | rmq01          |
| Cache           | Memcached    | 1.6.x              | mc01           |
| Database        | MySQL        | 8.4 (LTS)          | db01           |
| AI (optional)   | Ollama       | see `ollama.sh`, model `gemma3:1b` | ai01  |

Application stack: Spring Framework 7.1, Spring Security 7.2, Spring Data JPA 4.2,
Hibernate 7.4, JSP/JSTL 3.0 (Jakarta EE 11), Bootstrap 5.3, built as a WAR with Maven.

## Build & test
```
mvn clean install        # builds target/vprofile-v2.war and runs unit tests
mvn test                 # unit tests + JaCoCo report in target/site/jacoco/
mvn checkstyle:checkstyle
```

## Database
- SQL dump file: `src/main/resources/db_backup.sql` (about 14 MB, it contains the sample pictures)
- Import it into the `accounts` database:
  > mysql -u <user_name> -p accounts < src/main/resources/db_backup.sql

The dump has 60 users with posts, photos, follows, likes, comments and notifications.

| Login | Password |
|-------|----------|
| `admin_vp` | `admin_vp` |
| any other sample user, for example `priya_sharma`, `marcus_lee` | `vprofile123` |
| `vbot` (the AI assistant's account) | `vprofile123` |

New accounts can be created on the *Create an account* page.

## Configuration
Service hostnames and credentials are in `src/main/resources/application.properties`
(`db01`, `mc01`, `rmq01`).

Uploads: Tomcat accepts up to 11 MB per request and the app accepts pictures up to
5 MB each. A proxy in front of Tomcat must allow that size too; the Nginx config in
the Vagrant scripts sets `client_max_body_size 12m`.

## AI features (Ollama)
The ai01 VM runs [Ollama](https://ollama.com) with a small open model (`gemma3:1b`,
about 800 MB) on the CPU. ai01 gets 2 GB of RAM (the model uses about 1 GB; give it more if you try a bigger model). Answers take roughly 2 to 30
seconds, depending on your computer.

| Feature | How the app uses the AI |
|---------|-------------------------|
| **Improve with AI** (home page composer) and **Suggest a bio** (Edit profile) | The app calls Ollama's REST API and waits for the answer (synchronous HTTP). |
| **@vbot**: mention vBot in a post or comment | The app puts a message on RabbitMQ (routing key `ai.vbot`, queue `vprofile.vbot`). A worker in the app takes it, asks the model and posts the answer as a comment. Nobody waits for the model. |
| `/user/ai` | Server status, installed models, answer times, vBot counts, and a box to ask the model directly. |

Settings in `application.properties`:
```
ollama.url=http://ai01:11434
ollama.model=gemma3:1b
ollama.timeout.seconds=90
# CPU threads per answer: the number of CPUs of ai01
ollama.threads=2
```
To try another model, run `ollama pull <model>` on ai01 and change `ollama.model`.

Nginx waits up to 120 s for an answer (`proxy_read_timeout 120s` in `nginx.sh`).

### Manual setup of ai01 (Ubuntu)
```
sudo apt update && sudo apt install -y curl zstd
curl -fsSL https://ollama.com/install.sh | sh

# listen on all interfaces, so app01 can reach it (the default is 127.0.0.1 only)
sudo systemctl edit ollama
#   add these lines, then save:
#   [Service]
#   Environment="OLLAMA_HOST=0.0.0.0:11434"
#   Environment="OLLAMA_KEEP_ALIVE=30m"
sudo systemctl restart ollama

ollama pull gemma3:1b
ollama run gemma3:1b "Say hello"        # test it
curl http://ai01:11434/api/version       # test from app01
```

## Troubleshooting the VMs
- **`Timed out while waiting for the machine to boot`**: on some Windows computers, where
  VirtualBox runs on top of Hyper-V (WSL 2 or Docker Desktop turn Hyper-V on), a VM can
  hang early in its boot now and then. Run `vagrant reload <vm>` (for example
  `vagrant reload web01`) and then `vagrant provision <vm>` if it was never provisioned.
- **AI buttons say the AI is offline**: open `/user/ai`. On ai01 check `systemctl status ollama`
  and `ollama list`; from app01 try `curl http://ai01:11434/api/version`.

## Sample data (optional)
The sample data is generated by the scripts in `tools/seed/`. You only need them to
change the sample data; the result is already in `db_backup.sql`.
```
pip install Pillow bcrypt
python tools/seed/fetch_photos.py     # downloads the CC0 photos listed in photos.json
python tools/seed/generate_seed.py    # writes src/main/resources/db_backup.sql
```
Photo credits are in `tools/seed/CREDITS.md`. Avatars, covers and the terminal
screenshots are drawn by the script.
