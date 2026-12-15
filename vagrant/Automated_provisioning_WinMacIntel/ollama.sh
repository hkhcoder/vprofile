#!/bin/bash
# ai01 - Ollama (runs open AI models locally) on Ubuntu, for the vProfile AI features:
# "Improve with AI", "Suggest a bio" and the @vbot assistant.
OLLAMA_VERSION='0.40.22'
MODEL='gemma3:1b'

sudo apt-get update
sudo apt-get install -y curl zstd

# Official installer: the ollama binary, an "ollama" user and a systemd service
curl -fsSL https://ollama.com/install.sh | sudo OLLAMA_VERSION=$OLLAMA_VERSION sh

# Listen on all interfaces (the default is 127.0.0.1 only) so app01 can reach it,
# and keep the model in memory for 30 minutes after the last request.
sudo mkdir -p /etc/systemd/system/ollama.service.d
cat <<EOT | sudo tee /etc/systemd/system/ollama.service.d/override.conf
[Service]
Environment="OLLAMA_HOST=0.0.0.0:11434"
Environment="OLLAMA_KEEP_ALIVE=30m"
EOT
sudo systemctl daemon-reload
sudo systemctl enable ollama
sudo systemctl restart ollama

# Wait for the API, then download the model (about 800 MB)
for i in $(seq 1 30); do
  curl -sf http://localhost:11434/api/version && break
  sleep 2
done
echo
ollama pull $MODEL
ollama list

# One warm-up question, so the first visitor does not wait for the model to load.
# num_thread must match ollama.threads in application.properties, otherwise the
# first request from the app loads the model a second time.
curl -s http://localhost:11434/api/generate \
  -d "{\"model\":\"$MODEL\",\"prompt\":\"Say hello in five words.\",\"stream\":false,\"options\":{\"num_thread\":2}}" | head -c 300
echo
sudo systemctl status ollama --no-pager
