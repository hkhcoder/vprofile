#!/usr/bin/env python3
"""
Builds src/main/resources/db_backup.sql: the vProfile schema plus sample data.

  python fetch_photos.py        # once: downloads the CC0 photos listed in photos.json
  python generate_seed.py       # writes ../../src/main/resources/db_backup.sql

What it creates:
  * the 10 original users (ids 4-13, same usernames and password hashes) plus 50 new ones
  * an illustrated avatar and a cover picture for everyone (drawn here, no downloads)
  * ~280 posts: text, CC0 photos (photos.json) and "terminal screenshot" cards
  * follows, likes, comments and notifications between them

All times are written as NOW() - INTERVAL n MINUTE, so the data always looks fresh
right after it is imported. Pictures are stored in MySQL (FROM_BASE64), like uploads.
Requires Pillow. The output is the same every run (fixed random seed).
"""
import base64
import io
import json
import math
import os
import random
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.normpath(os.path.join(HERE, "..", "..", "src", "main", "resources", "db_backup.sql"))
PHOTO_CACHE = os.path.join(HERE, ".cache", "photos")
CREDITS = os.path.join(HERE, "CREDITS.md")

# bcrypt (strength 11) of the demo password "vprofile123", used by all 50 new users
DEMO_HASH = "$2a$11$ZMomRrzVaGOakDamjeMREO5ngyQSdhJ9Udu4aVq43i6QnNX6nEzFa"
ADMIN_ID = 7
MINUTES_PER_DAY = 1440

rnd = random.Random(42)

# --------------------------------------------------------------------------------------
# People
# --------------------------------------------------------------------------------------
# The ten users that were already in the v2 database. Usernames, emails and password
# hashes are kept exactly, so existing logins (admin_vp / admin_vp) still work.
ORIGINAL = [
    (4, "Hibo Prince", "hibo.prince@gmail.com", "$2a$11$UgG9TkHcgl02LxlqxRHYhOf7Xv4CxFmFEgS0FpUdk42OeslI.6JAR",
     None, "QA Engineer", "Dubai, UAE", "Selenium, Python, PHP", "m"),
    (5, "Aejaaz Habeeb", "aejaaz.habeeb@gmail.com", "$2a$11$UgG9TkHcgl02LxlqxRHYhOf7Xv4CxFmFEgS0FpUdk42OeslI.6JAR",
     None, "Azure DevOps Engineer", "Abu Dhabi, UAE", "Azure DevOps, Terraform, Bicep, PowerShell", "m"),
    (6, "Jackie", "jackie.chan@gmail.com", "$2a$11$UgG9TkHcgl02LxlqxRHYhOf7Xv4CxFmFEgS0FpUdk42OeslI.6RAR",
     None, "Site Reliability Engineer", "Hong Kong", "Kubernetes, Go, Prometheus", "m"),
    (7, "admin_vp", "admin@hkhinfo.com", "$2a$11$0a7VdTr4rfCQqtsvpng6GuJnzUmQ7gZiHXgzGPgm5hkRa3avXgBLK",
     "vProfile Admin", "DevOps Instructor", "Hyderabad, India",
     "Linux, Vagrant, Jenkins, Docker, Kubernetes, AWS, Terraform", "m"),
    (8, "Abrar Nirban", "abrar.nirban74@gmail.com", "$2a$11$UgG9TkHcgl02LxlqxRHYhOf7Xv4CxFmFEgS0FpUdk42OeslI.6JAW",
     None, "Software Engineer", "Dubai, UAE", "Java, Spring, HTML, CSS", "m"),
    (9, "Amayra Fatima", "amayra@gmail.com", "$2a$11$gwvsvUrFU.YirMM1Yb7NweFudLUM91AzH5BDFnhkNzfzpjG.FplYO",
     None, "Software Engineer", "Dubai, UAE", "Java, React, AWS", "f"),
    (10, "Aron", "aron.DSilva@gmail.com", "$2a$11$6oZEgfGGQAH23EaXLVZ2WOSKxcEJFnBSw2N2aghab0s2kcxSQwjhC",
     "Aron D'Silva", "Backend Developer", "Goa, India", "Java, Kafka, PostgreSQL", "m"),
    (11, "Kiran Kumar", "kiran@gmail.com", "$2a$11$EXwpna1MlFFlKW5ut1iVi.AoeIulkPPmcOHFO8pOoQt1IYU9COU0m",
     None, "Cloud Engineer", "San Francisco, USA", "AWS, Terraform, Python", "m"),
    (12, "Balbir Singh", "balbir@gmail.com", "$2a$11$pzWNzzR.HUkHzz2zhAgqOeCl0WaTgY33NxxJ7n0l.rnEqjB9JO7vy",
     None, "Platform Engineer", "San Francisco, USA", "AWS, EKS, Helm, ArgoCD", "m"),
    (13, "Srinath Goud", "sgoud@gmail.com", "$2a$11$6BSmYPrT8I8b9yHmx.uTRu/QxnQM2vhZYQa8mR33aReWA4WFihyGK",
     None, "DevOps Engineer", "Hyderabad, India", "Jenkins, Ansible, Docker", "m"),
]

# 50 new members: (display name, username, job, location, skills, look)
NEW_PEOPLE = [
    ("Priya Sharma", "priya_sharma", "DevOps Engineer", "Bengaluru, India", "Kubernetes, Jenkins, AWS, Python", "f"),
    ("Marcus Lee", "marcus_lee", "Site Reliability Engineer", "Singapore", "Go, Prometheus, Grafana, GCP", "m"),
    ("Aisha Khan", "aisha_khan", "Cloud Architect", "London, UK", "AWS, Azure, Terraform", "f"),
    ("Diego Ramírez", "diego_ramirez", "Platform Engineer", "Mexico City, Mexico", "Kubernetes, ArgoCD, Helm", "m"),
    ("Sofia Rossi", "sofia_rossi", "Frontend Developer", "Milan, Italy", "React, TypeScript, CSS", "f"),
    ("Liam O'Connor", "liam_oconnor", "Kubernetes Administrator", "Dublin, Ireland", "Kubernetes, Linux, Bash", "m"),
    ("Mei Chen", "mei_chen", "Data Engineer", "Taipei, Taiwan", "Python, Spark, Airflow", "f"),
    ("Arjun Mehta", "arjun_mehta", "Build & Release Engineer", "Pune, India", "Jenkins, Maven, Nexus, Groovy", "m"),
    ("Fatima Zahra", "fatima_zahra", "Security Engineer", "Casablanca, Morocco", "DevSecOps, Trivy, Vault", "f"),
    ("Noah Williams", "noah_williams", "Backend Developer", "Austin, USA", "Java, Spring Boot, PostgreSQL", "m"),
    ("Yuki Tanaka", "yuki_tanaka", "Site Reliability Engineer", "Tokyo, Japan", "Rust, Kubernetes, eBPF", "n"),
    ("Olivia Brown", "olivia_brown", "Engineering Manager", "Toronto, Canada", "Leadership, Agile, AWS", "f"),
    ("Ravi Teja", "ravi_teja", "DevOps Trainee", "Hyderabad, India", "Linux, Git, Docker", "m"),
    ("Emma Schmidt", "emma_schmidt", "Cloud Consultant", "Berlin, Germany", "Azure, Terraform, Ansible", "f"),
    ("Kwame Mensah", "kwame_mensah", "Systems Administrator", "Accra, Ghana", "Linux, Nginx, MySQL", "m"),
    ("Ananya Iyer", "ananya_iyer", "QA Automation Engineer", "Chennai, India", "Selenium, Cypress, Java", "f"),
    ("Lucas Silva", "lucas_silva", "Full-stack Developer", "São Paulo, Brazil", "Node.js, React, Docker", "m"),
    ("Zara Ahmed", "zara_ahmed", "Product Designer", "Dubai, UAE", "Figma, UX Research", "f"),
    ("Ethan Nguyen", "ethan_nguyen", "Database Administrator", "Ho Chi Minh City, Vietnam", "MySQL, PostgreSQL, Redis", "m"),
    ("Chloé Martin", "chloe_martin", "Developer Advocate", "Paris, France", "Public speaking, Docker, Go", "f"),
    ("Omar Haddad", "omar_haddad", "Network Engineer", "Amman, Jordan", "Networking, AWS VPC, Cisco", "m"),
    ("Isabella García", "isabella_garcia", "Scrum Master", "Madrid, Spain", "Agile, Jira, Coaching", "f"),
    ("Vikram Rao", "vikram_rao", "AWS Solutions Architect", "Mumbai, India", "AWS, CloudFormation, Python", "m"),
    ("Hannah Kim", "hannah_kim", "Mobile Developer", "Seoul, South Korea", "Kotlin, Swift, Firebase", "f"),
    ("Samuel Okafor", "samuel_okafor", "Cloud Native Engineer", "Lagos, Nigeria", "Kubernetes, Istio, Go", "m"),
    ("Leila Karimi", "leila_karimi", "ML Engineer", "Vancouver, Canada", "Python, PyTorch, MLOps", "f"),
    ("Jonas Berg", "jonas_berg", "Linux Systems Engineer", "Stockholm, Sweden", "Linux, C, Bash, systemd", "m"),
    ("Nisha Patel", "nisha_patel", "Release Engineer", "Ahmedabad, India", "GitLab CI, Docker, Bash", "f"),
    ("Tom Barker", "tom_barker", "Infrastructure Engineer", "Manchester, UK", "Terraform, AWS, Packer", "m"),
    ("Grace Wanjiru", "grace_wanjiru", "Software Engineer", "Nairobi, Kenya", "Python, Django, Docker", "f"),
    ("Alex Morgan", "alex_morgan", "Observability Engineer", "Seattle, USA", "OpenTelemetry, Grafana, Loki", "n"),
    ("Rahul Verma", "rahul_verma", "Student, learning DevOps", "Delhi, India", "Linux, Git, AWS basics", "m"),
    ("Elena Popescu", "elena_popescu", "Java Developer", "Bucharest, Romania", "Java, Spring, Hibernate", "f"),
    ("Hiro Sato", "hiro_sato", "Game Server Engineer", "Osaka, Japan", "C++, Kubernetes, Agones", "m"),
    ("Sana Mirza", "sana_mirza", "Cloud Security Analyst", "Karachi, Pakistan", "AWS IAM, GuardDuty, SIEM", "f"),
    ("Daniel Cohen", "daniel_cohen", "CTO at a tiny startup", "Tel Aviv, Israel", "Everything, badly", "m"),
    ("Maya Singh", "maya_singh", "Technical Writer", "Toronto, Canada", "Docs as code, Markdown", "f"),
    ("Ivan Petrov", "ivan_petrov", "Platform Engineer", "Sofia, Bulgaria", "Kubernetes, Crossplane, Go", "m"),
    ("Amelia Jones", "amelia_jones", "DevOps Engineer", "Sydney, Australia", "GitHub Actions, AWS, Terraform", "f"),
    ("Karthik Raj", "karthik_raj", "Kubernetes Engineer", "Bengaluru, India", "Kubernetes, Helm, Kustomize", "m"),
    ("Nora Hansen", "nora_hansen", "Infrastructure Engineer", "Oslo, Norway", "Ansible, Proxmox, Linux", "f"),
    ("Pedro Alves", "pedro_alves", "Backend Engineer", "Lisbon, Portugal", "Go, gRPC, RabbitMQ", "m"),
    ("Lina Haddad", "lina_haddad", "Data Analyst", "Beirut, Lebanon", "SQL, Python, Tableau", "f"),
    ("Ben Carter", "ben_carter", "Support Engineer", "Denver, USA", "Linux, Troubleshooting, Coffee", "m"),
    ("Deepa Nair", "deepa_nair", "Engineering Lead", "Kochi, India", "Java, Microservices, AWS", "f"),
    ("Felix Wagner", "felix_wagner", "Platform Engineer", "Munich, Germany", "GitOps, Flux, Kubernetes", "m"),
    ("Jasmine Tan", "jasmine_tan", "Cloud Engineer", "Kuala Lumpur, Malaysia", "GCP, Terraform, Python", "f"),
    ("Mohammed Al-Farsi", "mohammed_alfarsi", "DevSecOps Engineer", "Muscat, Oman", "SonarQube, OWASP, Jenkins", "m"),
    ("Sara Lindqvist", "sara_lindqvist", "UX Engineer", "Gothenburg, Sweden", "Accessibility, CSS, Vue", "f"),
    ("Tyler Brooks", "tyler_brooks", "Junior DevOps Engineer", "Chicago, USA", "Docker, Jenkins, Bash", "m"),
]
assert len(NEW_PEOPLE) == 50

COMPANIES = ["a fintech startup", "a travel platform", "an e-commerce company", "a bank", "a gaming studio",
             "a health-tech company", "a SaaS company", "a logistics firm", "a media streaming service",
             "an edtech startup", "a telecom operator", "a consulting firm", "an insurance company"]
BIO_LINES = [
    "Automating everything I have to do twice.", "Coffee in, pipelines out. ☕",
    "Learning in public. Ask me about my homelab.", "Breaking prod so you don't have to.",
    "On-call survivor. Pager is my alarm clock.", "Turning YAML into happiness, slowly.",
    "Mentor, speaker, occasional runner.", "Believer in boring technology that works.",
    "Writing about cloud costs nobody reads.", "Linux since the floppy-disk days.",
    "Ex-developer, now keeping the lights on.", "Containers by day, guitar by night. 🎸",
    "Hiking when the cluster is green. 🏔️", "Infrastructure as code or it didn't happen.",
    "Making the build faster, one cache at a time.", "Cat parent. Kubernetes enthusiast. 🐈",
    "Currently studying for my next certification.", "Documentation is a love language.",
]

# --------------------------------------------------------------------------------------
# Posts and comments
# --------------------------------------------------------------------------------------
TEXT_POSTS = [
    "Finally got our Jenkins pipeline under 5 minutes. Parallel test stages + Maven cache did the trick 🚀",
    "Hot take: most outages are DNS, certificates, or someone's cron job. Change my mind.",
    "Spent the morning reading Terraform plan output like it's a thriller novel. 12 to add, 0 to destroy. Phew.",
    "Today I learned `kubectl explain` exists. Where has this been all my life?",
    "Reminder: your backups are only as good as your last restore test. Go test one today.",
    "First week as a DevOps trainee done ✅ Learned Linux permissions, Git branching and how to not panic.",
    "Moved our app from 3 VMs to containers. Same app, same bugs, but now they start faster 😅",
    "Who else writes `ls` immediately after every `cd`? Asking for a friend.",
    "Our on-call rotation finally has proper runbooks. Night shifts are 10x calmer now.",
    "Memcached in front of MySQL cut our profile page response time from 180ms to 9ms. Caching is magic.",
    "Pair-debugged a RabbitMQ consumer for 2 hours. The queue name had a trailing space. 🙃",
    "Wrote my first Ansible role today. Idempotency is such a satisfying word.",
    "The best monitoring dashboard is the one people actually look at. Delete the other 40.",
    "PSA: `set -euo pipefail` at the top of your bash scripts. Thank me later.",
    "Passed my AWS Solutions Architect Associate exam today! 🎉 Months of practice labs paid off.",
    "Code review tip: comment on the code, not the coder. Small thing, big difference.",
    "Our team now deploys 20 times a day. Two years ago it was once a month with a 4-hour freeze. Culture > tools.",
    "Spent Saturday building a homelab with three old laptops and k3s. Best weekend in a while.",
    "If your Dockerfile starts with `FROM ubuntu:latest` we need to talk. Pin your versions!",
    "Blameless postmortem done for last week's incident. Root cause: a config nobody knew existed.",
    "Learning Kubernetes is like learning a new language: first you translate, then one day you just think in it.",
    "Grafana dashboards at 2am hit different. Everything's green. Going back to sleep 😴",
    "Just discovered `git commit --fixup` + `rebase --autosquash`. My commit history has never been cleaner.",
    "Vagrant + VirtualBox is still the best way to learn multi-tier setups locally. Five VMs, one command.",
    "Spring cleaning our S3 buckets saved us $400/month. Lifecycle rules are underrated.",
    "Nginx as a reverse proxy in front of Tomcat. Simple, fast, and the logs actually make sense.",
    "Who decided YAML should care about indentation this much? Lost 30 minutes to a tab character.",
    "Mentoring two juniors this quarter. Teaching makes you realize how much you take for granted.",
    "Hit 100 days of my #100DaysOfDevOps challenge today! Containers, CI, IaC, monitoring. What a ride.",
    "Unpopular opinion: a well-written Makefile beats most fancy build tools for small projects.",
    "Zero-downtime deployment worked on the first try. Suspicious. Checking logs again.",
    "Today's win: replaced a 600-line bash script with a 40-line Ansible playbook.",
    "Containers don't fix bad architecture, they just package it nicely 📦",
    "Our SonarQube quality gate caught a null pointer before prod. Static analysis for the win.",
    "Started a book club at work: 'The Phoenix Project'. Half the team says it's a documentary 😂",
    "Friday deploy? Only with feature flags and a rollback plan. And snacks.",
    "Set up alerting on queue depth in RabbitMQ. Now we hear about backlogs before customers do.",
    "Tried GitHub Actions self-hosted runners on spot instances. 70% cheaper, 100% more fun.",
    "Remember: `chmod 777` is not a fix, it's a confession.",
    "Learning Go this month. The error handling grows on you, I promise.",
    "Wrote docs for our deployment process. Three people said 'oh, so THAT's how it works'. Documentation matters.",
    "Our MySQL slow query log found a missing index. Page load went from 3s to 80ms. Always check the basics.",
    "Hello vProfile! 👋 Excited to connect with other DevOps folks here.",
    "Kubernetes tip: set resource requests AND limits. Your noisy neighbour will thank you.",
    "Just finished migrating from Jenkins freestyle jobs to declarative pipelines. Pipeline-as-code feels so right.",
    "Week 3 of learning Docker. Today: multi-stage builds. Image went from 900MB to 85MB 🤯",
    "There's no cloud, it's just someone else's computer, and their computer also needs patching.",
    "Wrote a Prometheus exporter in 50 lines of Python. Metrics for everything!",
    "Remember to rotate your access keys. Calendar reminder set for every 90 days.",
    "Rebuilt our staging environment from scratch with Terraform in 12 minutes. That used to take two days.",
    "Coffee count today: 4. Incidents resolved: 2. Seems like a fair trade ☕",
    "Learning in public: today I broke my cluster by deleting the wrong namespace. Restored from backup in 10 min. Lessons learned.",
    "The `tee` command is my unsung hero. Logs to file AND screen? Yes please.",
    "Our team adopted trunk-based development. Merge conflicts dropped dramatically.",
    "My favorite interview question: 'What happens when you type a URL into the browser?' You can go so deep.",
    "Canary releases saved us today: 5% of users saw the bug, rolled back in 2 minutes.",
    "Cert-manager + Let's Encrypt = never manually renewing a TLS certificate again 🔒",
    "Took a full week off without checking Slack. The systems survived. So did I. 🌴",
    "Cleaned up 2,300 stale Docker images on the build server. Disk space is a renewable resource after all.",
    "Started using `tmux` seriously. I don't know how I lived with 14 terminal tabs before.",
    "Elasticity is great until you get the bill. Set budgets and alerts, folks.",
    "The best DevOps tool is a good conversation between dev and ops.",
    "Our load test peaked at 12k requests/sec. The bottleneck? A single log statement in a hot loop 😅",
    "Wrote my first Helm chart today. Templating YAML with YAML… what a time to be alive.",
    "Is it just me or does `terraform fmt` give you the same joy as a clean desk?",
    "Rolled out read replicas for MySQL. Reports no longer slow down the main app.",
    "If you only learn one thing this week, make it `journalctl -u <service> -f`.",
    "Big thanks to everyone who answered my question about RabbitMQ prefetch yesterday. This community rocks 💜",
    "Shipped a feature, wrote the tests, updated the docs, and the pipeline was green on first try. Framing this moment.",
    "Monday plan: patch servers, rotate secrets, fix flaky test, drink coffee. Not necessarily in that order.",
    "Our postmortem template has a 'what went well' section. Morale booster, highly recommend.",
    "Just realised I've been typing `sudo !!` for ten years. Muscle memory is wild.",
    "SRE book club chapter 4: error budgets. Suddenly reliability is a product decision, not a fight.",
    "Today in pairing: we deleted more code than we wrote. Best kind of day.",
    "Migrated our cron jobs to Kubernetes CronJobs. Now they're observable instead of mysterious.",
    "Built a small dashboard showing build times per branch. Data ends debates fast.",
    "Got my homelab Raspberry Pi cluster running Prometheus. It's monitoring… itself. Recursion! 🥧",
    "I love when a junior asks 'why do we do it this way?' and the honest answer is 'good question, let's fix it'.",
    "Infra cost review done: 30% of our spend was dev environments running over the weekend. Auto-shutdown added.",
    "Reading logs is a skill. Reading other people's logs is a superpower.",
]

PHOTO_CAPTIONS = {
    "mountains": ["Weekend reset in the mountains 🏔️ No signal, no pager.", "Higher uptime up here.",
                  "Took the long way home. Worth every step.", "Mountains don't need monitoring. Bliss."],
    "beach": ["Out of office. Auto-reply is on 🌊", "Sunset debugging session. Nothing to debug.",
              "Sand, waves, and zero open incidents.", "Remote work, beach edition."],
    "city": ["City lights after a long release night 🌃", "Walking home after the deploy went green.",
             "Conference trip! The city never sleeps, neither do our servers.", "Night walk to clear my head."],
    "workspace": ["Today's office. Pipeline is green ✅", "Home setup finally done. Second monitor is a game changer.",
                  "Deep work mode: on.", "Laptop, notes, and a very long backlog."],
    "coffee": ["Fuel for today's sprint ☕", "First coffee, then kubectl."],
    "datacenter": ["Visited a real data center today. The cable management made me emotional."],
    "forest": ["Forest walk between meetings. Highly recommend 🌲", "Logging off. The other kind of logs.",
               "Green everywhere. Like a good dashboard."],
    "lake": ["Still water, calm mind.", "Reflections on our last retro, literally.", "Lakeside lunch break.",
             "Perfect mirror. Unlike our staging environment."],
    "dog": ["My on-call buddy 🐶", "He approves of the new deployment process."],
    "cat": ["Meet my code reviewer 🐈", "She sat on the keyboard and fixed the bug. Promoted to senior.",
            "Cat-driven development.", "Production support team, feline division."],
    "food": ["Team lunch after a successful migration 🍜", "Celebrating the release properly.",
             "Food > YAML. Every time."],
    "train": ["Commute view. Reading about Kubernetes operators on the way.", "Trains run on schedules. So should cron jobs 🚆",
              "Travelling to the meetup!"],
    "travel": ["Window seat, offline mode ✈️", "Off to a conference. Slides are 80% done (lie).",
               "Above the clouds. The only cloud I'm not paying for."],
    "snow": ["Snow day! Remote work was invented for this ❄️", "Cold outside, warm servers inside."],
    "autumn": ["Autumn colours. Rolling update, nature edition 🍂", "Leaves change, like our dependencies.",
               "Best season for long walks."],
    "books": ["Found a great bookstore. Came out with three tech books and a novel 📚",
              "Library day. Studying for the CKA exam."],
    "bike": ["Bike to work week 🚲", "Cycling is my favourite way to think through a design problem.",
             "Two wheels, zero downtime."],
    "flowers": ["Spring is here 🌸", "Garden finally blooming. Patience pays off, like long builds."],
    "waterfall": ["Waterfall: great for nature, terrible for project management 😄", "Found this on today's hike."],
    "sunset": ["End of sprint sunset 🌅", "Golden hour. Logging off.", "What a way to end the week."],
    "camping": ["Camping weekend. Only uptime that matters is the campfire 🏕️"],
    "ocean": ["Ocean therapy 🌊", "Waves are just nature's load balancer."],
    "desert": ["Desert trip. Surprisingly good 4G.", "Silence. Total silence. Loved it."],
    "street": ["Late walk after a long day.", "Neon and noodles tonight."],
}

COMMENTS = [
    "Love this! 🙌", "Great tip, thanks for sharing.", "This is so true 😂", "Congrats! Well deserved 🎉",
    "Bookmarking this.", "Which tool did you use for that?", "Same here, learned it the hard way.",
    "Beautiful shot!", "Nice work!", "Totally agree.", "Haha, been there.", "This made my day.",
    "Can you share more details?", "Saving this for my team.", "Great insight 💡", "Wow, impressive!",
    "We had the exact same issue last month.", "Thanks, this helped me a lot.", "Looks amazing!",
    "Respect 👏", "Adding this to my notes.", "Love the energy!", "Enjoy! You earned it.",
    "So relatable.", "Teach me your ways 🙏", "Huge improvement!", "Brilliant.",
    "This is the way.", "Nice! What's next?", "The struggle is real.", "Cool setup!", "Amazing view 😍",
    "Ha! Classic.", "Way to go!", "Inspiring stuff.", "Good reminder.", "Did you write about it anywhere?",
    "Please do a blog post on this!", "Agree 100%.", "Our team needs to hear this.",
]

# --------------------------------------------------------------------------------------
# Terminal cards: (caption, title, [(colour, text), ...])
# --------------------------------------------------------------------------------------
G, Y, C, W, R, M, D = "#4ade80", "#facc15", "#67e8f9", "#e5e7eb", "#f87171", "#c084fc", "#94a3b8"
CARDS = [
    ("All pods green on prod. Friday deploy survived 💚", "kubectl", [
        (Y, "$ kubectl get pods -n prod"),
        (D, "NAME                         READY   STATUS    RESTARTS   AGE"),
        (W, "vprofile-app-7d9f8b6c4-2xk9p   1/1     " + "Running   0          3h12m"),
        (W, "vprofile-app-7d9f8b6c4-9qwrt   1/1     Running   0          3h12m"),
        (W, "vprofile-db-0                  1/1     Running   0          21d"),
        (W, "vprofile-mc-5c8d9f7b6-xz2lp    1/1     Running   0          21d"),
        (W, "vprofile-rmq-0                 1/1     Running   0          21d"),
        (G, "OK: 5/5 pods running")]),
    ("Pipeline went from 14 minutes to 4. Parallel stages FTW 🚀", "Jenkins: vprofile-ci #482", [
        (C, "[Pipeline] stage: Fetch code ............  OK 3s"),
        (C, "[Pipeline] stage: Build .................  OK 41s"),
        (C, "[Pipeline] stage: Unit tests ............  OK 38s"),
        (C, "[Pipeline] stage: Checkstyle ............  OK 12s"),
        (C, "[Pipeline] stage: SonarQube analysis ....  OK 55s"),
        (C, "[Pipeline] stage: Quality gate ..........  OK 6s"),
        (C, "[Pipeline] stage: Docker build & push ...  OK 49s"),
        (G, "Finished: SUCCESS  (4 min 12 s)")]),
    ("Infrastructure as code: whole environment in one command.", "terraform", [
        (Y, "$ terraform apply -auto-approve"),
        (W, "aws_vpc.main: Creating..."),
        (W, "aws_subnet.private[0]: Creation complete after 2s"),
        (W, "aws_db_instance.vprofile: Still creating... [4m10s elapsed]"),
        (W, "aws_db_instance.vprofile: Creation complete after 4m31s"),
        (W, "aws_lb.app: Creation complete after 2m02s"),
        (G, "Apply complete! Resources: 23 added, 0 changed, 0 destroyed.")]),
    ("Ansible run with zero failures is my love language.", "ansible", [
        (Y, "$ ansible-playbook -i inventory site.yml"),
        (W, "PLAY [Setup tomcat] **************************************"),
        (W, "TASK [Install JDK 21] ************************* changed: [app01]"),
        (W, "TASK [Deploy ROOT.war] ************************ changed: [app01]"),
        (W, "PLAY RECAP ***********************************************"),
        (G, "app01  : ok=42  changed=7  unreachable=0  failed=0  skipped=3"),
        (G, "db01   : ok=18  changed=2  unreachable=0  failed=0  skipped=1")]),
    ("The classic five-VM stack, up and running locally.", "vagrant", [
        (Y, "$ vagrant status"),
        (W, "Current machine states:"),
        (W, ""),
        (G, "db01     running (virtualbox)"),
        (G, "mc01     running (virtualbox)"),
        (G, "rmq01    running (virtualbox)"),
        (G, "app01    running (virtualbox)"),
        (G, "web01    running (virtualbox)")]),
    ("Multi-stage builds took our image from 900MB to 85MB 🤯", "docker", [
        (Y, "$ docker images vprofile-app"),
        (D, "REPOSITORY     TAG     IMAGE ID       SIZE"),
        (W, "vprofile-app   v1      3f2a9c1d8e7b   912MB"),
        (G, "vprofile-app   v2      a81c4e7f0b22   85.4MB"),
        (W, ""),
        (C, "# FROM maven AS build ... FROM tomcat:11-jdk21")]),
    ("Our deploy went from 'please don't touch it' to 'helm upgrade'.", "helm", [
        (Y, "$ helm upgrade --install vprofile ./chart -n prod"),
        (W, "Release \"vprofile\" has been upgraded. Happy Helming!"),
        (W, "NAME: vprofile"),
        (W, "NAMESPACE: prod"),
        (G, "STATUS: deployed"),
        (W, "REVISION: 14")]),
    ("Tests green, build green, mood green 💚", "maven", [
        (Y, "$ mvn clean install"),
        (W, "[INFO] Tests run: 42, Failures: 0, Errors: 0, Skipped: 0"),
        (W, "[INFO] --- maven-war-plugin:3.5.1:war ---"),
        (W, "[INFO] Building war: target/vprofile-v2.war"),
        (G, "[INFO] BUILD SUCCESS"),
        (W, "[INFO] Total time:  38.214 s")]),
    ("When the disk alert fires at 2am… found 40GB of old logs 😅", "app01", [
        (Y, "$ df -h /"),
        (D, "Filesystem      Size  Used Avail Use% Mounted on"),
        (R, "/dev/sda1        50G   47G  3.0G  94% /"),
        (Y, "$ sudo du -sh /var/log/tomcat/* | sort -h | tail -1"),
        (R, "41G   /var/log/tomcat/catalina.out"),
        (C, "# note to self: logrotate. today.")]),
    ("RabbitMQ queues all drained. Consumers keeping up nicely.", "rmq01", [
        (Y, "$ sudo rabbitmqctl list_queues name messages consumers"),
        (D, "name                     messages  consumers"),
        (G, "vprofile.notifications   0         3"),
        (W, "orders.created           0         2"),
        (W, "emails.outbound          0         1")]),
    ("Memcached hit rate 97%. The database is taking a nap 😴", "mc01", [
        (Y, "$ echo stats | nc mc01 11211 | grep -E 'get_(hits|misses)'"),
        (G, "STAT get_hits 1284577"),
        (W, "STAT get_misses 39210"),
        (C, "# hit rate: 97.0%")]),
    ("Nginx config check before every reload. Every. Single. Time.", "web01", [
        (Y, "$ sudo nginx -t"),
        (W, "nginx: the configuration file /etc/nginx/nginx.conf syntax is ok"),
        (G, "nginx: configuration file /etc/nginx/nginx.conf test is successful"),
        (Y, "$ sudo systemctl reload nginx"),
        (G, "reloaded OK")]),
    ("Tomcat 11 + Java 21 upgrade done. Smooth as butter.", "app01", [
        (Y, "$ systemctl status tomcat"),
        (G, "* tomcat.service - Tomcat"),
        (W, "     Loaded: loaded (/etc/systemd/system/tomcat.service; enabled)"),
        (G, "     Active: active (running) since Mon 09:14:02 UTC; 3 days ago"),
        (W, "   Main PID: 1182 (java)"),
        (W, "     Memory: 412.6M")]),
    ("Git history so clean you could eat off it.", "git", [
        (Y, "$ git log --oneline -6"),
        (M, "a3f9c21 feat: notifications through RabbitMQ"),
        (M, "8d2e7b0 feat: cache profiles in Memcached"),
        (M, "71c4a9e fix: CSRF token on upload forms"),
        (M, "5be0f13 chore: bump Spring to 7.1"),
        (M, "29a8d6c test: follow/unfollow service"),
        (M, "0c1e5f7 docs: how to run locally")]),
    ("GitHub Actions workflow for our side project. Simple is good.", "ci.yml", [
        (C, "name: build"),
        (C, "on: [push, pull_request]"),
        (C, "jobs:"),
        (C, "  test:"),
        (C, "    runs-on: ubuntu-latest"),
        (C, "    steps:"),
        (W, "      - uses: actions/checkout@v4"),
        (W, "      - uses: actions/setup-java@v4"),
        (W, "        with: { distribution: temurin, java-version: '21' }"),
        (G, "      - run: mvn -B verify")]),
    ("The Dockerfile we use in class. Small, readable, pinned.", "Dockerfile", [
        (C, "FROM maven:3.9-eclipse-temurin-21 AS build"),
        (W, "WORKDIR /src"),
        (W, "COPY . ."),
        (W, "RUN mvn -B -DskipTests package"),
        (W, ""),
        (C, "FROM tomcat:11-jdk21"),
        (W, "RUN rm -rf /usr/local/tomcat/webapps/*"),
        (W, "COPY --from=build /src/target/*.war /usr/local/tomcat/webapps/ROOT.war"),
        (G, "EXPOSE 8080")]),
    ("Alert fired, auto-scaling kicked in, alert resolved. Slept through it all.", "alertmanager", [
        (R, "[FIRING:1] HighCPU  app01  cpu=91%"),
        (W, "  started: 03:12:44 UTC"),
        (C, "autoscaler: scaling vprofile-app 2 -> 4 replicas"),
        (G, "[RESOLVED] HighCPU  app01  cpu=38%"),
        (W, "  resolved: 03:16:02 UTC  (3m18s)")]),
    ("New cluster, who dis?", "kubectl", [
        (Y, "$ kubectl get nodes"),
        (D, "NAME            STATUS   ROLES           AGE   VERSION"),
        (G, "control-plane   Ready    control-plane   12m   v1.35.1"),
        (G, "worker-1        Ready    <none>          10m   v1.35.1"),
        (G, "worker-2        Ready    <none>          10m   v1.35.1"),
        (G, "worker-3        Ready    <none>          10m   v1.35.1")]),
    ("Health checks passing across the board ✅", "curl", [
        (Y, "$ curl -sI https://vprofile.example.com/login | head -3"),
        (G, "HTTP/2 200"),
        (W, "server: nginx"),
        (W, "content-type: text/html;charset=UTF-8"),
        (Y, "$ curl -s https://vprofile.example.com/health"),
        (G, "{\"status\":\"UP\"}")]),
    ("Learning Linux one command at a time. Today: process management.", "linux", [
        (Y, "$ ps aux --sort=-%mem | head -4"),
        (D, "USER   PID %CPU %MEM COMMAND"),
        (W, "tomcat 1182  4.1 52.3 java -Xmx512m ..."),
        (W, "mysql   904  1.2 18.7 /usr/sbin/mysqld"),
        (W, "root      1  0.0  0.3 /usr/lib/systemd/systemd"),
        (C, "# java eats memory, film at 11")]),
    ("SonarQube quality gate passed with zero new bugs 🧹", "sonarqube", [
        (W, "Project: vprofile"),
        (G, "Quality Gate: PASSED"),
        (W, "New bugs ............. 0"),
        (W, "New vulnerabilities .. 0"),
        (W, "New code smells ...... 3"),
        (W, "Coverage on new code . 84.2%"),
        (W, "Duplications ......... 0.0%")]),
    ("Database migration ran clean on the first try. Suspiciously clean.", "db01", [
        (Y, "$ mysql -u admin -p accounts -e 'SHOW TABLES;'"),
        (D, "+--------------------+"),
        (W, "| image              |"),
        (W, "| notification       |"),
        (W, "| post               |"),
        (W, "| post_comment       |"),
        (W, "| post_like          |"),
        (W, "| user               |"),
        (W, "| user_follow        |"),
        (D, "+--------------------+")]),
]

# --------------------------------------------------------------------------------------
# Drawing
# --------------------------------------------------------------------------------------
PASTELS = [("#c7d2fe", "#e9d5ff"), ("#fecdd3", "#fde68a"), ("#bbf7d0", "#a5f3fc"), ("#bfdbfe", "#c7d2fe"),
           ("#fed7aa", "#fecaca"), ("#d9f99d", "#a7f3d0"), ("#f5d0fe", "#fbcfe8"), ("#bae6fd", "#bbf7d0")]
SKIN = ["#f8d5b8", "#eebb99", "#d9a07b", "#b97a56", "#8d5a3b", "#6b4329", "#f1c7a0"]
HAIR = ["#2b1d14", "#4a2f1d", "#6b4423", "#a0522d", "#d4a373", "#1f1f1f", "#7c7c7c", "#b8860b", "#3b2f63"]
SHIRT = ["#6d5efc", "#ec4899", "#10b981", "#0ea5e9", "#f59e0b", "#ef4444", "#14b8a6", "#8b5cf6", "#334155"]
COVERS = [("#6d5efc", "#ec4899"), ("#0ea5e9", "#22c55e"), ("#f97316", "#ec4899"), ("#1e3a8a", "#7c3aed"),
          ("#0f766e", "#84cc16"), ("#be185d", "#f59e0b"), ("#312e81", "#0ea5e9"), ("#7c2d12", "#f43f5e"),
          ("#065f46", "#0891b2"), ("#4c1d95", "#db2777")]


def hexrgb(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def gradient(size, c1, c2):
    """Diagonal gradient from c1 (top left) to c2 (bottom right)."""
    n = 64
    small = Image.new("L", (n, n))
    small.putdata([int(255 * (x + y) / (2 * (n - 1))) for y in range(n) for x in range(n)])
    mask = small.resize(size, Image.BILINEAR)
    return Image.composite(Image.new("RGB", size, hexrgb(c2)), Image.new("RGB", size, hexrgb(c1)), mask)


def jpeg(img, quality):
    buf = io.BytesIO()
    img.save(buf, "JPEG", quality=quality, optimize=True, progressive=True)
    return buf.getvalue()


def draw_avatar(r, look):
    """A friendly illustrated face. Drawn at 2x and scaled down for smooth edges."""
    S = 512
    bg = r.choice(PASTELS)
    img = gradient((S, S), *bg)
    d = ImageDraw.Draw(img)
    skin, hair, shirt = r.choice(SKIN), r.choice(HAIR), r.choice(SHIRT)
    cx, cy, hr = S // 2, int(S * 0.43), int(S * 0.20)
    if look == "f":
        style = r.choice(["long", "long", "bun", "curly", "bob"])
    elif look == "m":
        style = r.choice(["short", "short", "spiky", "curly", "bald", "side"])
    else:
        style = r.choice(["bob", "short", "curly", "spiky"])

    # hair behind the head
    if style == "long":
        d.rounded_rectangle((cx - hr * 1.15, cy - hr * 0.9, cx + hr * 1.15, cy + hr * 1.9), radius=hr, fill=hair)
    if style == "bob":
        d.rounded_rectangle((cx - hr * 1.18, cy - hr * 1.0, cx + hr * 1.18, cy + hr * 1.05), radius=hr * 0.8, fill=hair)
    # body and neck
    d.ellipse((S * 0.14, S * 0.74, S * 0.86, S * 1.40), fill=shirt)
    d.rectangle((cx - hr * 0.33, cy + hr * 0.6, cx + hr * 0.33, S * 0.80), fill=skin)
    d.chord((cx - hr * 0.55, S * 0.70, cx + hr * 0.55, S * 0.86), 0, 180, fill=skin)
    # ears and head
    d.ellipse((cx - hr * 1.12, cy - hr * 0.05, cx - hr * 0.78, cy + hr * 0.38), fill=skin)
    d.ellipse((cx + hr * 0.78, cy - hr * 0.05, cx + hr * 1.12, cy + hr * 0.38), fill=skin)
    d.ellipse((cx - hr, cy - hr * 1.05, cx + hr, cy + hr * 1.05), fill=skin)
    # hair on top
    top = (cx - hr * 1.07, cy - hr * 1.18, cx + hr * 1.07, cy + hr * 0.75)
    if style in ("short", "long", "bob", "side"):
        d.chord(top, 180, 360, fill=hair)
        if style == "side":
            d.polygon([(cx - hr * 1.02, cy - hr * 0.2), (cx + hr * 0.2, cy - hr * 0.95), (cx - hr * 0.4, cy - hr * 0.1)], fill=hair)
        else:
            d.chord((cx - hr * 0.95, cy - hr * 0.95, cx + hr * 0.6, cy - hr * 0.05), 180, 360, fill=hair)
    elif style == "bun":
        d.chord(top, 180, 360, fill=hair)
        d.ellipse((cx - hr * 0.42, cy - hr * 1.75, cx + hr * 0.42, cy - hr * 0.95), fill=hair)
    elif style == "curly":
        for i in range(11):
            a = math.pi + i * math.pi / 10
            x, y = cx + math.cos(a) * hr * 0.95, cy - hr * 0.1 + math.sin(a) * hr * 1.0
            d.ellipse((x - hr * 0.33, y - hr * 0.33, x + hr * 0.33, y + hr * 0.33), fill=hair)
    elif style == "spiky":
        pts = []
        for i in range(9):
            a = math.pi + i * math.pi / 8
            rr = hr * (1.28 if i % 2 else 1.02)
            pts.append((cx + math.cos(a) * rr, cy - hr * 0.15 + math.sin(a) * rr))
        d.polygon(pts, fill=hair)
    # face
    ey, ex, er = cy + hr * 0.08, hr * 0.36, hr * 0.085
    for sx in (-1, 1):
        d.ellipse((cx + sx * ex - er, ey - er, cx + sx * ex + er, ey + er), fill="#1f2330")
        d.line((cx + sx * ex - er * 1.6, ey - er * 2.6, cx + sx * ex + er * 1.6, ey - er * 2.9 if sx < 0 else ey - er * 2.6),
               fill=hair, width=max(3, int(er * 0.7)))
    cheek = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    cd = ImageDraw.Draw(cheek)
    for sx in (-1, 1):
        cd.ellipse((cx + sx * hr * 0.58 - hr * 0.15, cy + hr * 0.35, cx + sx * hr * 0.58 + hr * 0.15, cy + hr * 0.55),
                   fill=(244, 114, 182, 70))
    img.paste(cheek, (0, 0), cheek)
    d = ImageDraw.Draw(img)
    if look == "m" and r.random() < 0.35:
        d.chord((cx - hr * 0.95, cy - hr * 0.6, cx + hr * 0.95, cy + hr * 1.12), 10, 170, fill=hair)
        d.arc((cx - hr * 0.3, cy + hr * 0.30, cx + hr * 0.3, cy + hr * 0.62), 20, 160, fill="#fbe4d5", width=int(hr * 0.07))
    else:
        d.arc((cx - hr * 0.33, cy + hr * 0.22, cx + hr * 0.33, cy + hr * 0.62), 20, 160, fill="#7f1d1d", width=int(hr * 0.07))
    if r.random() < 0.3:  # glasses
        gw = int(hr * 0.06)
        for sx in (-1, 1):
            d.ellipse((cx + sx * ex - hr * 0.24, ey - hr * 0.2, cx + sx * ex + hr * 0.24, ey + hr * 0.2), outline="#1f2330", width=gw)
        d.line((cx - ex + hr * 0.24, ey, cx + ex - hr * 0.24, ey), fill="#1f2330", width=gw)
    return img.resize((256, 256), Image.LANCZOS)


def draw_cover(r):
    W, H = 1200, 400
    c1, c2 = r.choice(COVERS)
    img = gradient((W, H), c1, c2)
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for _ in range(r.randint(5, 9)):
        rad = r.randint(60, 260)
        x, y = r.randint(-100, W + 100), r.randint(-100, H + 100)
        d.ellipse((x - rad, y - rad, x + rad, y + rad), fill=(255, 255, 255, r.randint(18, 55)))
    layer = layer.filter(ImageFilter.GaussianBlur(18))
    img.paste(layer, (0, 0), layer)
    d = ImageDraw.Draw(img, "RGBA")
    phase = r.random() * 6
    for k in range(4):
        pts = [(x, H * (0.55 + 0.08 * k) + math.sin(x / (120 + 30 * k) + phase + k) * (18 + 6 * k)) for x in range(0, W + 20, 20)]
        d.line(pts, fill=(255, 255, 255, 60 - k * 10), width=3)
    return img


def draw_robot():
    """vBot's avatar: a friendly robot head on a violet-pink gradient."""
    S = 512
    img = gradient((S, S), "#6d5efc", "#ec4899")
    d = ImageDraw.Draw(img)
    cx, cy = S // 2, int(S * 0.50)
    white, dark, glow = "#f8fafc", "#1f2330", "#67e8f9"
    d.line((cx, cy - 150, cx, cy - 110), fill=white, width=14)          # antenna
    d.ellipse((cx - 24, cy - 182, cx + 24, cy - 134), fill=glow)
    d.rounded_rectangle((cx - 190, cy - 40, cx - 150, cy + 50), radius=18, fill=white)   # ears
    d.rounded_rectangle((cx + 150, cy - 40, cx + 190, cy + 50), radius=18, fill=white)
    d.rounded_rectangle((cx - 160, cy - 115, cx + 160, cy + 130), radius=70, fill=white)  # head
    d.rounded_rectangle((cx - 125, cy - 75, cx + 125, cy + 60), radius=55, fill=dark)    # visor
    for sx in (-1, 1):                                                    # eyes
        d.ellipse((cx + sx * 55 - 26, cy - 35, cx + sx * 55 + 26, cy + 17), fill=glow)
    d.arc((cx - 45, cy - 5, cx + 45, cy + 45), 20, 160, fill=glow, width=10)  # smile
    return img.resize((256, 256), Image.LANCZOS)


VBOT_ID = 64
VBOT_INTRO = ("Hi, I'm vBot 🤖 Mention @vbot in a post or comment and I'll reply in a minute or so. "
              "I'm a small AI model running on Ollama on the ai01 server. Your question travels to me "
              "through RabbitMQ, so the site stays fast while I think.")
VBOT_QUESTION = "@vbot what's the difference between a Docker image and a container?"
VBOT_ANSWER = ("An image is the read-only template: your app plus everything it needs, built from a Dockerfile. "
               "A container is a running instance of that image, with its own writable layer. "
               "One image, many containers! 🐳")


def find_font(names, size):
    dirs = ["C:/Windows/Fonts", "/usr/share/fonts/truetype/dejavu", "/usr/share/fonts/dejavu",
            "/System/Library/Fonts", "/Library/Fonts", "/usr/share/fonts/TTF"]
    for name in names:
        for d in dirs:
            p = os.path.join(d, name)
            if os.path.exists(p):
                return ImageFont.truetype(p, size)
    return ImageFont.load_default(size)


MONO = None
SANS = None


def draw_card(title, lines):
    global MONO, SANS
    if MONO is None:
        MONO = find_font(["consola.ttf", "DejaVuSansMono.ttf", "Menlo.ttc", "Courier New.ttf"], 26)
        SANS = find_font(["segoeuib.ttf", "DejaVuSans-Bold.ttf", "Arial Bold.ttf"], 22)
    W, H = 1200, 675
    img = gradient((W, H), "#6d5efc", "#ec4899")
    d = ImageDraw.Draw(img)
    d.rounded_rectangle((60, 50, W - 60, H - 50), radius=22, fill="#0f172a")
    d.rounded_rectangle((60, 50, W - 60, 110), radius=22, fill="#1e293b")
    d.rectangle((60, 90, W - 60, 110), fill="#1e293b")
    for i, col in enumerate(("#f87171", "#facc15", "#4ade80")):
        d.ellipse((92 + i * 34, 70, 112 + i * 34, 90), fill=col)
    d.text((W // 2, 80), title, font=SANS, fill="#cbd5e1", anchor="mm")
    y = 140
    for col, text in lines:
        d.text((100, y), text, font=MONO, fill=col)
        y += 42
    return img


# --------------------------------------------------------------------------------------
# SQL helpers
# --------------------------------------------------------------------------------------
def q(v):
    if v is None:
        return "NULL"
    if isinstance(v, bool):
        return "1" if v else "0"
    if isinstance(v, (int, float)):
        return str(v)
    return "'" + str(v).replace("\\", "\\\\").replace("'", "''") + "'"


def ago(minutes):
    return f"NOW() - INTERVAL {int(minutes)} MINUTE"


SCHEMA = """
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS `notification`;
DROP TABLE IF EXISTS `post_like`;
DROP TABLE IF EXISTS `post_comment`;
DROP TABLE IF EXISTS `post`;
DROP TABLE IF EXISTS `user_follow`;
DROP TABLE IF EXISTS `user_role`;
DROP TABLE IF EXISTS `user`;
DROP TABLE IF EXISTS `role`;
DROP TABLE IF EXISTS `image`;

CREATE TABLE `role` (
  `id` int NOT NULL AUTO_INCREMENT,
  `name` varchar(45) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Pictures (avatars, covers, post photos) are stored here, so every app server sees them
CREATE TABLE `image` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `owner_id` bigint DEFAULT NULL,
  `content_type` varchar(40) NOT NULL,
  `data` mediumblob NOT NULL,
  `size_bytes` int NOT NULL DEFAULT 0,
  `width` int DEFAULT NULL,
  `height` int DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `user` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(255) NOT NULL,
  `userEmail` varchar(255) DEFAULT NULL,
  `password` varchar(255) DEFAULT NULL,
  `display_name` varchar(100) DEFAULT NULL,
  `bio` varchar(500) DEFAULT NULL,
  `location` varchar(100) DEFAULT NULL,
  `job_title` varchar(100) DEFAULT NULL,
  `skills` varchar(255) DEFAULT NULL,
  `avatar_image_id` bigint DEFAULT NULL,
  `cover_image_id` bigint DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_username` (`username`),
  CONSTRAINT `fk_user_avatar` FOREIGN KEY (`avatar_image_id`) REFERENCES `image` (`id`) ON DELETE SET NULL,
  CONSTRAINT `fk_user_cover` FOREIGN KEY (`cover_image_id`) REFERENCES `image` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `user_role` (
  `user_id` bigint NOT NULL,
  `role_id` int NOT NULL,
  PRIMARY KEY (`user_id`,`role_id`),
  KEY `fk_user_role_roleid_idx` (`role_id`),
  CONSTRAINT `fk_user_role_roleid` FOREIGN KEY (`role_id`) REFERENCES `role` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
  CONSTRAINT `fk_user_role_userid` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- follower_id follows followee_id
CREATE TABLE `user_follow` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `follower_id` bigint NOT NULL,
  `followee_id` bigint NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_follow` (`follower_id`,`followee_id`),
  KEY `idx_follow_followee` (`followee_id`),
  CONSTRAINT `fk_follow_follower` FOREIGN KEY (`follower_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_follow_followee` FOREIGN KEY (`followee_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `post` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `body` text,
  `image_id` bigint DEFAULT NULL,
  `like_count` int NOT NULL DEFAULT 0,
  `comment_count` int NOT NULL DEFAULT 0,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_post_user` (`user_id`,`id`),
  CONSTRAINT `fk_post_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_post_image` FOREIGN KEY (`image_id`) REFERENCES `image` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `post_comment` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `post_id` bigint NOT NULL,
  `user_id` bigint NOT NULL,
  `body` varchar(500) NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_comment_post` (`post_id`,`id`),
  CONSTRAINT `fk_comment_post` FOREIGN KEY (`post_id`) REFERENCES `post` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_comment_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE `post_like` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `post_id` bigint NOT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_like` (`user_id`,`post_id`),
  KEY `idx_like_post` (`post_id`),
  CONSTRAINT `fk_like_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_like_post` FOREIGN KEY (`post_id`) REFERENCES `post` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Written by the app's RabbitMQ listener: "actor liked/commented on your post" or "followed you"
CREATE TABLE `notification` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `recipient_id` bigint NOT NULL,
  `actor_id` bigint NOT NULL,
  `type` varchar(16) NOT NULL,
  `post_id` bigint DEFAULT NULL,
  `is_read` tinyint(1) NOT NULL DEFAULT 0,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_notification_recipient` (`recipient_id`,`is_read`,`id`),
  CONSTRAINT `fk_notification_recipient` FOREIGN KEY (`recipient_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_notification_actor` FOREIGN KEY (`actor_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_notification_post` FOREIGN KEY (`post_id`) REFERENCES `post` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
"""


# --------------------------------------------------------------------------------------
# Build the data
# --------------------------------------------------------------------------------------
def main():
    photos = json.load(open(os.path.join(HERE, "photos.json"), encoding="utf-8"))
    missing = [p["id"] for p in photos if not os.path.exists(os.path.join(PHOTO_CACHE, p["id"] + ".jpg"))]
    if missing:
        sys.exit(f"{len(missing)} photos are not downloaded yet. Run: python fetch_photos.py")

    images = []  # (id, owner, content_type, bytes, w, h, minutes_ago)

    def add_image(img_bytes, w, h, owner, minutes):
        images.append((len(images) + 1, owner, "image/jpeg", img_bytes, w, h, minutes))
        return len(images)

    # ---- users
    users = []  # dicts
    for uid, username, email, pw, display, job, loc, skills, look in ORIGINAL:
        users.append(dict(id=uid, username=username, email=email, password=pw, display=display or username,
                          job=job, location=loc, skills=skills, look=look,
                          joined=rnd.randint(500, 900) * MINUTES_PER_DAY))
    for i, (display, username, job, loc, skills, look) in enumerate(NEW_PEOPLE):
        users.append(dict(id=14 + i, username=username, email=username + "@example.com", password=DEMO_HASH,
                          display=display, job=job, location=loc, skills=skills, look=look,
                          joined=rnd.randint(35, 480) * MINUTES_PER_DAY))
    by_id = {u["id"]: u for u in users}
    ids = [u["id"] for u in users]
    for u in users:
        u["bio"] = f"{u['job']} at {rnd.choice(COMPANIES)}. {rnd.choice(BIO_LINES)}"
        if u["id"] == ADMIN_ID:
            u["bio"] = ("Teaching DevOps with the vProfile project: Nginx, Tomcat, MySQL, Memcached and RabbitMQ, "
                        "from Vagrant VMs to Kubernetes. 🚀")
            u["display"] = "vProfile Admin"
        a = draw_avatar(rnd, u["look"])
        u["avatar"] = add_image(jpeg(a, 86), 256, 256, u["id"], u["joined"])
        c = draw_cover(rnd)
        u["cover"] = add_image(jpeg(c, 78), c.width, c.height, u["id"], u["joined"])

    # ---- follows: popularity-weighted, everybody follows 6-30 people
    popularity = {uid: rnd.paretovariate(1.6) for uid in ids}
    popularity[ADMIN_ID] = max(popularity.values()) * 1.3
    follows = set()
    for uid in ids:
        k = 25 if uid == ADMIN_ID else rnd.randint(6, 30)
        others = [o for o in ids if o != uid]
        weights = [popularity[o] for o in others]
        while sum(1 for f in follows if f[0] == uid) < k:
            follows.add((uid, rnd.choices(others, weights)[0]))
    # most people follow the admin (the course account)
    for uid in ids:
        if uid != ADMIN_ID and rnd.random() < 0.6:
            follows.add((uid, ADMIN_ID))
    follow_rows = []
    for f, t in sorted(follows):
        start = min(by_id[f]["joined"], by_id[t]["joined"])  # both must have joined
        follow_rows.append((f, t, rnd.randint(30, max(31, start - 60))))
    followers_of = {uid: [f for f, t in follows if t == uid] for uid in ids}

    # ---- posts
    post_specs = []  # (author, body, kind, payload)
    for text in TEXT_POSTS:
        post_specs.append(["text", text, None])
    topic_counter = {}
    for p in photos:
        caps = PHOTO_CAPTIONS.get(p["topic"], ["📸"])
        n = topic_counter.get(p["topic"], 0)
        topic_counter[p["topic"]] = n + 1
        cap = caps[n % len(caps)] if rnd.random() < 0.85 else ""
        post_specs.append(["photo", cap, p])
    for caption, title, lines in CARDS:
        post_specs.append(["card", caption, (title, lines)])
    rnd.shuffle(post_specs)

    authors = [u for u in ids]
    weights = [popularity[u] ** 0.5 + 0.6 for u in authors]
    posts = []  # dicts
    # oldest first, so the newest post gets the highest id (the feed is ordered by id)
    times = sorted((rnd.randint(20, 32 * MINUTES_PER_DAY) for _ in post_specs), reverse=True)
    admin_posts = 0
    for spec, minutes in zip(post_specs, times):
        author = rnd.choices(authors, weights)[0]
        if author == ADMIN_ID:
            admin_posts += 1
        minutes = min(minutes, by_id[author]["joined"] - 60)
        image_id = None
        if spec[0] == "photo":
            im = Image.open(os.path.join(PHOTO_CACHE, spec[2]["id"] + ".jpg")).convert("RGB")
            if im.width > 720:
                im = im.resize((720, round(im.height * 720 / im.width)), Image.LANCZOS)
            image_id = add_image(jpeg(im, 70), im.width, im.height, author, minutes)
        elif spec[0] == "card":
            card = draw_card(*spec[2])
            image_id = add_image(jpeg(card, 80), card.width, card.height, author, minutes)
        posts.append(dict(id=len(posts) + 1, author=author, body=spec[1], image=image_id, minutes=minutes,
                          likes=[], comments=[]))
    posts.sort(key=lambda p: -p["minutes"])
    for i, p in enumerate(posts):
        p["id"] = i + 1

    # make sure the admin's feed has a few of their own posts with lots of activity
    admin_own = [p for p in posts if p["author"] == ADMIN_ID]
    for p in rnd.sample(posts[-60:], max(0, 5 - len(admin_own))):
        p["author"] = ADMIN_ID

    # ---- likes and comments
    like_rows, comment_rows = [], []
    for p in posts:
        fans = followers_of[p["author"]]
        pool = list(set(fans + rnd.sample(ids, 6)) - {p["author"]})
        n_likes = min(len(pool), int(len(fans) * rnd.uniform(0.15, 0.75)) + rnd.randint(0, 4))
        if p["author"] == ADMIN_ID:
            n_likes = min(len(pool), n_likes + 8)
        for liker in rnd.sample(pool, n_likes):
            like_rows.append((liker, p["id"], rnd.randint(1, max(2, p["minutes"] - 1))))
            p["likes"].append(liker)
        n_comments = min(len(pool), rnd.choices([0, 0, 1, 1, 2, 3, 4, 6], k=1)[0])
        prev = p["minutes"]
        for commenter in rnd.sample(pool, n_comments):
            prev = rnd.randint(max(1, prev // 3), max(2, prev - 1))
            comment_rows.append((p["id"], commenter, rnd.choice(COMMENTS), prev))
            p["comments"].append(commenter)

    # ---- notifications (newest 40 per person; older than a day are read)
    events = []
    for liker, pid, m in like_rows:
        events.append((posts[pid - 1]["author"], liker, "LIKE", pid, m))
    for pid, commenter, _, m in comment_rows:
        events.append((posts[pid - 1]["author"], commenter, "COMMENT", pid, m))
    for f, t, m in follow_rows:
        events.append((t, f, "FOLLOW", None, m))
    events = [e for e in events if e[0] != e[1]]
    per_user = {}
    for e in sorted(events, key=lambda e: e[4]):
        per_user.setdefault(e[0], [])
        if len(per_user[e[0]]) < 40:
            per_user[e[0]].append(e)
    notif_rows = []
    for rcpt, lst in per_user.items():
        for e in lst:
            notif_rows.append((e[0], e[1], e[2], e[3], e[4] > MINUTES_PER_DAY, e[4]))
    # the admin account always has a few fresh, unread notifications after import
    fresh = [(ADMIN_ID, a, "FOLLOW", None, False, m) for a, m in ((22, 12), (31, 47), (16, 95))]
    notif_rows = [n for n in notif_rows if not (n[0] == ADMIN_ID and n[1] in (22, 31, 16) and n[2] == "FOLLOW")]
    notif_rows += fresh
    for a, m in ((22, 12), (31, 47), (16, 95)):
        if (a, ADMIN_ID) not in follows:
            follows.add((a, ADMIN_ID))
            follow_rows.append((a, ADMIN_ID, m))

    # ---- vBot, the AI assistant (Phase 3). Added after every random draw above, so the rest
    # of the sample data stays exactly the same; it gets the next free ids.
    vr = random.Random(VBOT_ID)
    vbot = dict(id=VBOT_ID, username="vbot", email="vbot@example.com", password=DEMO_HASH, display="vBot",
                job="AI assistant", location="ai01 · Ollama", skills="Linux, Docker, Kubernetes, CI/CD, Answers",
                bio="I answer DevOps questions. Mention @vbot in a post or comment. Powered by a small "
                    "open model on Ollama, so double-check what I say! 🤖",
                joined=2 * MINUTES_PER_DAY)
    vbot["avatar"] = add_image(jpeg(draw_robot(), 86), 256, 256, VBOT_ID, vbot["joined"])
    vc = draw_cover(vr)
    vbot["cover"] = add_image(jpeg(vc, 78), vc.width, vc.height, VBOT_ID, vbot["joined"])
    users.append(vbot)
    ids.append(VBOT_ID)
    # the admin and a few others follow vBot; the asker is someone the admin follows
    asker = min(t for f, t in follows if f == ADMIN_ID)
    for f, m in ((ADMIN_ID, 2000), (asker, 1900), (22, 1500), (31, 1200)):
        follows.add((f, VBOT_ID))
        follow_rows.append((f, VBOT_ID, m))
    intro = dict(id=len(posts) + 1, author=VBOT_ID, body=VBOT_INTRO, image=None, minutes=15, likes=[], comments=[])
    question = dict(id=len(posts) + 2, author=asker, body=VBOT_QUESTION, image=None, minutes=8, likes=[],
                    comments=[VBOT_ID])
    posts += [intro, question]
    for liker, m in ((ADMIN_ID, 14), (22, 12), (31, 10)):
        like_rows.append((liker, intro["id"], m))
        intro["likes"].append(liker)
    comment_rows.append((question["id"], VBOT_ID, VBOT_ANSWER, 7))
    notif_rows += [(asker, VBOT_ID, "COMMENT", question["id"], False, 7),
                   (VBOT_ID, ADMIN_ID, "FOLLOW", None, True, 2000)]
    notif_rows.sort(key=lambda n: -n[5])

    # ---- write SQL
    out = io.StringIO()
    w = out.write
    w("-- vProfile sample database (generated by tools/seed/generate_seed.py, do not edit by hand)\n")
    w("-- Logins: admin_vp / admin_vp, and every new sample user / vprofile123\n")
    w("-- Photos: CC0 public domain via Openverse, see tools/seed/CREDITS.md\n")
    w(SCHEMA)
    w("\nINSERT INTO `role` VALUES (1,'ROLE_USER');\n\n")
    for iid, owner, ctype, data, iw, ih, m in images:
        w("INSERT INTO `image` (id,owner_id,content_type,data,size_bytes,width,height,created_at) VALUES "
          f"({iid},{owner},'{ctype}',FROM_BASE64('{base64.b64encode(data).decode()}'),{len(data)},{iw},{ih},{ago(m)});\n")
    w("\n")
    for u in users:
        w("INSERT INTO `user` (id,username,userEmail,password,display_name,bio,location,job_title,skills,"
          "avatar_image_id,cover_image_id,created_at) VALUES "
          f"({u['id']},{q(u['username'])},{q(u['email'])},{q(u['password'])},{q(u['display'])},{q(u['bio'])},"
          f"{q(u['location'])},{q(u['job'])},{q(u['skills'])},{u['avatar']},{u['cover']},{ago(u['joined'])});\n")
    w("INSERT INTO `user_role` (user_id, role_id) VALUES " + ",".join(f"({uid},1)" for uid in ids) + ";\n\n")

    def bulk(table, cols, rows, fmt):
        for i in range(0, len(rows), 200):
            chunk = rows[i:i + 200]
            w(f"INSERT INTO `{table}` ({cols}) VALUES\n" + ",\n".join(fmt(r) for r in chunk) + ";\n")
        w("\n")

    bulk("user_follow", "follower_id,followee_id,created_at", sorted(follow_rows, key=lambda r: -r[2]),
         lambda r: f"({r[0]},{r[1]},{ago(r[2])})")
    bulk("post", "id,user_id,body,image_id,like_count,comment_count,created_at", posts,
         lambda p: f"({p['id']},{p['author']},{q(p['body'])},{q(p['image'])},{len(p['likes'])},"
                   f"{len(p['comments'])},{ago(p['minutes'])})")
    bulk("post_comment", "post_id,user_id,body,created_at", sorted(comment_rows, key=lambda r: -r[3]),
         lambda r: f"({r[0]},{r[1]},{q(r[2])},{ago(r[3])})")
    bulk("post_like", "user_id,post_id,created_at", sorted(like_rows, key=lambda r: -r[2]),
         lambda r: f"({r[0]},{r[1]},{ago(r[2])})")
    bulk("notification", "recipient_id,actor_id,type,post_id,is_read,created_at", notif_rows,
         lambda n: f"({n[0]},{n[1]},'{n[2]}',{q(n[3])},{q(bool(n[4]))},{ago(n[5])})")
    w("SET FOREIGN_KEY_CHECKS = 1;\n")

    with open(OUT, "w", encoding="utf-8", newline="\n") as f:
        f.write(out.getvalue())

    # ---- credits
    with open(CREDITS, "w", encoding="utf-8", newline="\n") as f:
        f.write("# Sample data credits\n\n")
        f.write("Avatars, cover pictures and terminal cards are drawn by `generate_seed.py`.\n\n")
        f.write("Post photos are public domain (CC0), found through [Openverse](https://openverse.org). "
                "CC0 needs no attribution, but we list the sources anyway:\n\n")
        f.write("| Photo | Creator | Source | License |\n|---|---|---|---|\n")
        for p in photos:
            title = (p["title"] or "untitled").replace("|", "/")[:80]
            f.write(f"| [{title}]({p['landing']}) | {(p['creator'] or 'unknown').replace('|', '/')} | "
                    f"{p['source']} | {p['license'].upper()} |\n")

    total = sum(len(i[3]) for i in images)
    print(f"users {len(users)}, images {len(images)} ({total / 1e6:.1f} MB), posts {len(posts)}, "
          f"follows {len(follow_rows)}, likes {len(like_rows)}, comments {len(comment_rows)}, "
          f"notifications {len(notif_rows)}")
    print(f"wrote {OUT} ({os.path.getsize(OUT) / 1e6:.1f} MB)")


if __name__ == "__main__":
    main()
