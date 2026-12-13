#!/bin/bash
# db01 - MySQL 8.4 LTS on CentOS Stream 9
DATABASE_PASS='admin123'
REPO_URL='https://github.com/hkhcoder/vprofile-project.git'
REPO_BRANCH='v3-local'

sudo dnf update -y
sudo dnf install epel-release -y
sudo dnf install git zip unzip -y

# MySQL 8.4 (LTS) from the AppStream module
sudo dnf module reset mysql -y
sudo dnf module enable mysql:8.4 -y
sudo dnf install mysql-server -y

# Listen on all interfaces so app01 can connect
echo -e "[mysqld]\nbind-address=0.0.0.0" | sudo tee /etc/my.cnf.d/vprofile.cnf

# starting & enabling mysqld
sudo systemctl start mysqld
sudo systemctl enable mysqld

cd /tmp/
rm -rf vprofile-project
git clone -b $REPO_BRANCH $REPO_URL

# Root initially has no password on the AppStream build; set one and create the app user
sudo mysql -u root -e "ALTER USER 'root'@'localhost' IDENTIFIED BY '$DATABASE_PASS'"
sudo mysql -u root -p"$DATABASE_PASS" -e "DELETE FROM mysql.user WHERE User=''"
sudo mysql -u root -p"$DATABASE_PASS" -e "DROP DATABASE IF EXISTS test"
sudo mysql -u root -p"$DATABASE_PASS" -e "CREATE DATABASE IF NOT EXISTS accounts"
sudo mysql -u root -p"$DATABASE_PASS" -e "CREATE USER IF NOT EXISTS 'admin'@'localhost' IDENTIFIED BY '$DATABASE_PASS'"
sudo mysql -u root -p"$DATABASE_PASS" -e "CREATE USER IF NOT EXISTS 'admin'@'%' IDENTIFIED BY '$DATABASE_PASS'"
sudo mysql -u root -p"$DATABASE_PASS" -e "GRANT ALL PRIVILEGES ON accounts.* TO 'admin'@'localhost'"
sudo mysql -u root -p"$DATABASE_PASS" -e "GRANT ALL PRIVILEGES ON accounts.* TO 'admin'@'%'"
sudo mysql -u root -p"$DATABASE_PASS" accounts < /tmp/vprofile-project/src/main/resources/db_backup.sql
sudo mysql -u root -p"$DATABASE_PASS" -e "FLUSH PRIVILEGES"

# Restart mysqld
sudo systemctl restart mysqld

# starting the firewall and allowing MySQL access on port 3306
sudo dnf install firewalld -y
sudo systemctl start firewalld
sudo systemctl enable firewalld
sudo firewall-cmd --get-active-zones
sudo firewall-cmd --zone=public --add-port=3306/tcp --permanent
sudo firewall-cmd --reload
