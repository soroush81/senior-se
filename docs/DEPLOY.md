# Deploy on a free server (step by step, works from a phone)

Cost: $0 (Oracle Cloud "Always Free"). Time: about 1 hour, most of it waiting.
Status: the script and compose file were checked locally; **this guide has not been run on a real Oracle server yet**.
If a step looks different on screen, send a screenshot.

## 1. Create the free account (~20 min)
1. Go to oracle.com/cloud/free and sign up. They ask for a card to verify identity; Always Free resources are not charged.
2. Home region: pick **Netherlands Northwest (Amsterdam)** if offered. It can't be changed later.

## 2. Create the server (~10 min)
1. Menu → Compute → Instances → **Create instance**.
2. Image: **Ubuntu 24.04**. Shape: **Ampere (VM.Standard.A1.Flex)**, 2 OCPU, 12 GB RAM (inside the free limit).
   If it says "out of capacity", try again later or pick 1 OCPU / 6 GB.
3. SSH keys: choose "Generate a key pair" and download the private key (you'll use Cloud Shell, so you may not need it).
4. Create. Write down the **public IP address**.

## 3. Open ports 80 and 443 in the cloud firewall
Instance → Virtual cloud network → Security Lists → Default → **Add Ingress Rules**:
- Source CIDR `0.0.0.0/0`, TCP, destination port `80`
- Source CIDR `0.0.0.0/0`, TCP, destination port `443`

## 4. Install (~20 min, mostly waiting)
Connect to the server. On a phone the easiest way is **Cloud Shell** (the `>_` icon at the top of the Oracle console),
then `ssh ubuntu@<public-ip>` (Cloud Shell needs the private key from step 2: upload it with the Cloud Shell menu, then
`chmod 600 <key-file>` and `ssh -i <key-file> ubuntu@<public-ip>`).

On the server:
```bash
git clone -b claude/determined-brown-rzqojw https://github.com/soroush81/senior-se.git
```
```bash
cd senior-se && bash deploy/install.sh you@example.com
```
Use your real email. The script prints your **first-login password once**: copy it.

It also prints your address, e.g. `https://203-0-113-7.sslip.io` (a free name that points at your IP; HTTPS works
with a real certificate). No domain to buy.

## 5. First login
1. Open the address on your phone, log in with the email and printed password.
2. Choose a new password (12+ characters).
3. Settings → start date **2026-12-05**, timezone Europe/Amsterdam.
4. On the server: `nano ~/senior-se/deploy/.env`, delete the `EGA_ADMIN_INITIAL_PASSWORD` line, save.

## Update to a new version later
```bash
cd ~/senior-se && git pull && bash deploy/install.sh
```
New lessons are imported automatically at start.

## If something fails
- Show the app log: `sudo docker compose -f deploy/docker-compose.yml --env-file deploy/.env logs --tail 50 app`
- Page doesn't open: check step 3 (ports), then `sudo docker compose -f deploy/docker-compose.yml --env-file deploy/.env --profile https ps`.
