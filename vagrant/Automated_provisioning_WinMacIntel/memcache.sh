#!/bin/bash
# mc01 - Memcached 1.6 on CentOS Stream 9
sudo dnf install epel-release -y
sudo dnf install memcached -y

# Listen on all interfaces (default is 127.0.0.1 only)
sudo sed -i 's/127.0.0.1/0.0.0.0/g' /etc/sysconfig/memcached

sudo systemctl start memcached
sudo systemctl enable memcached
sudo systemctl restart memcached
sudo systemctl status memcached --no-pager

sudo dnf install firewalld -y
sudo systemctl start firewalld
sudo systemctl enable firewalld
sudo firewall-cmd --add-port=11211/tcp --permanent
sudo firewall-cmd --reload
