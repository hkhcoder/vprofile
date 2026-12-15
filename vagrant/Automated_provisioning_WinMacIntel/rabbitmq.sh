#!/bin/bash
# rmq01 - RabbitMQ 4.x on CentOS Stream 9 (CentOS Messaging SIG repo)
sudo dnf install epel-release -y
sudo dnf update -y
sudo dnf install wget -y

sudo dnf install centos-release-rabbitmq-4 -y
sudo dnf install rabbitmq-server -y
sudo systemctl enable rabbitmq-server
# start (retry once: first boot can race with epmd) and wait until the broker is ready
sudo systemctl start rabbitmq-server || (sleep 10 && sudo systemctl restart rabbitmq-server)
sudo rabbitmqctl await_startup --timeout 120

# Application user used by vprofile (see application.properties)
sudo rabbitmqctl add_user test test
sudo rabbitmqctl set_user_tags test administrator
sudo rabbitmqctl set_permissions -p / test ".*" ".*" ".*"
sudo systemctl restart rabbitmq-server
sudo systemctl status rabbitmq-server --no-pager

sudo dnf install firewalld -y
sudo systemctl start firewalld
sudo systemctl enable firewalld
sudo firewall-cmd --add-port=5672/tcp --permanent
sudo firewall-cmd --reload
