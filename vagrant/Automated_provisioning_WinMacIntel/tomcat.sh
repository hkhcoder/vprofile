#!/bin/bash
# app01 - Tomcat 11 + Java 21 on CentOS Stream 9, builds and deploys vprofile
TOMURL="https://archive.apache.org/dist/tomcat/tomcat-11/v11.0.30/bin/apache-tomcat-11.0.30.tar.gz"
MAVENURL="https://archive.apache.org/dist/maven/maven-3/3.9.16/binaries/apache-maven-3.9.16-bin.zip"
REPO_URL='https://github.com/hkhcoder/vprofile-project.git'
REPO_BRANCH='v3-local'

dnf -y install java-21-openjdk java-21-openjdk-devel
dnf install git wget rsync unzip zip -y
cd /tmp/
wget $TOMURL -O tomcatbin.tar.gz
EXTOUT=`tar xzvf tomcatbin.tar.gz`
TOMDIR=`echo $EXTOUT | cut -d '/' -f1`
useradd --shell /sbin/nologin tomcat
rsync -avzh /tmp/$TOMDIR/ /usr/local/tomcat/
chown -R tomcat:tomcat /usr/local/tomcat

rm -rf /etc/systemd/system/tomcat.service

cat <<EOT>> /etc/systemd/system/tomcat.service
[Unit]
Description=Tomcat
After=network.target

[Service]

User=tomcat
Group=tomcat

WorkingDirectory=/usr/local/tomcat

Environment=JAVA_HOME=/usr/lib/jvm/jre-21

Environment=CATALINA_PID=/var/tomcat/%i/run/tomcat.pid
Environment=CATALINA_HOME=/usr/local/tomcat
Environment=CATALINA_BASE=/usr/local/tomcat

ExecStart=/usr/local/tomcat/bin/catalina.sh run
ExecStop=/usr/local/tomcat/bin/shutdown.sh


RestartSec=10
Restart=always

[Install]
WantedBy=multi-user.target

EOT

systemctl daemon-reload
systemctl start tomcat
systemctl enable tomcat

# Build the application with Maven
cd /tmp/
wget $MAVENURL -O maven.zip
unzip -o maven.zip
rm -rf /usr/local/maven3.9
cp -r apache-maven-3.9.16 /usr/local/maven3.9
export MAVEN_OPTS="-Xmx512m"
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk

rm -rf vprofile-project
git clone -b $REPO_BRANCH $REPO_URL
cd vprofile-project
/usr/local/maven3.9/bin/mvn install

# Deploy the artifact as the ROOT application
systemctl stop tomcat
sleep 20
rm -rf /usr/local/tomcat/webapps/ROOT*
cp target/vprofile-v2.war /usr/local/tomcat/webapps/ROOT.war
chown tomcat:tomcat /usr/local/tomcat/webapps/ROOT.war
systemctl start tomcat
sleep 20
systemctl stop firewalld
systemctl disable firewalld
systemctl restart tomcat
