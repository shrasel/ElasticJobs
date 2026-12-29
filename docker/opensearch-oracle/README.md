# OpenSearch on Oracle Cloud Always Free

This deployment runs OpenSearch 2.19.3 on an Oracle Linux or Ubuntu VM, with Caddy providing HTTPS and HTTP Basic authentication. OpenSearch is only reachable on the private Docker network; Caddy is the only service with published ports. Keep all other containers on the host trusted: the OpenSearch security plugin is disabled inside that network. The Caddy credentials grant full access to the search database; use a long unique password and never commit or share it.

## Prerequisites

- An eligible Always Free VM with at least 1 OCPU and 6 GB RAM, persistent boot storage, Docker Engine and the Docker Compose plugin. Check the actual free quotas and availability in your Oracle account; Oracle may reclaim idle resources. This is a single node without high availability or automatic backups.
- A DNS A record for a domain or subdomain pointing to the VM's public IPv4 address. As a free alternative, a hostname like `elasticjobs-203-0-113-7.sslip.io` resolves to `203.0.113.7` (substitute the actual public IP); certificate issuance depends on the DNS provider and certificate-authority rate limits. Caddy obtains and renews a public TLS certificate. Ports 80 and 443 must be reachable for certificate issuance and renewal.
- Allow incoming TCP 80 and 443 in both the OCI VCN security list/network security group and the VM firewall. Allow SSH only from your trusted IP. Do **not** open ports 9200, 9300, or 9600 publicly.

## Setup

1. Copy the repository to the VM, then `cd docker/opensearch-oracle`.
2. Configure the required OpenSearch memory map limit on the VM:

   ```sh
   echo 'vm.max_map_count=262144' | sudo tee /etc/sysctl.d/99-opensearch.conf
   sudo sysctl --system
   ```

3. Generate a unique password and keep it in a password manager. Generate its hash interactively without putting the password in shell history:

   ```sh
   docker run --rm -it caddy:2 caddy hash-password
   ```

4. Copy `.env.example` to `.env`, set `SEARCH_DOMAIN` and `SEARCH_USERNAME`, and paste the generated hash into `SEARCH_PASSWORD_HASH`. **Double every `$` in the hash** in this `.env` file (`$` becomes `$$`), because Docker Compose otherwise interpolates it. Restrict the file permissions with `chmod 600 .env`. Do not commit it.
5. Start the stack:

   ```sh
   docker compose up -d
   docker compose ps
   ```

   Check Caddy logs with `docker compose logs proxy` if certificate issuance fails. Verify HTTPS authentication without including the password in shell history:

   ```sh
   curl --user elasticjobs https://search.example.com/
   ```

   Replace the username and domain; curl prompts for the password. An unauthenticated request should return 401, and an authenticated request should show OpenSearch version information.

6. In the Vercel project, set the following sensitive Production variables, using the same username and **original password** (not its hash):

   ```text
   SEARCH_PROVIDER=opensearch
   OPENSEARCH_URI=https://search.example.com
   OPENSEARCH_USERNAME=elasticjobs
   OPENSEARCH_PASSWORD=<password>
   ```

   Deploy the updated application and verify the application and search API. Environment variable updates apply to new deployments; existing Elasticsearch variables can stay for switching back. Never paste credentials into chat or commit them.

## Data and operations

The backend creates the OpenSearch mapping and RRF pipeline on startup. The two providers use **separate indexes and data**: changing the flag does not migrate existing job records. Export and reindex any non-sample data while the original cluster is still accessible. The application currently seeds sample records on every startup, and its `/api/v1/jobs/seed` endpoint deletes and recreates the active index. Restrict access to administrative endpoints before using real data.

Keep backups outside the VM. Do not delete the `search-data` Docker volume: it holds the index. The existing Elasticsearch provider remains the default if `SEARCH_PROVIDER` is unset; changing providers requires a new backend deployment. Elasticsearch's free Basic license in version 8.15 does not include native RRF, so hybrid mode requires an appropriate Elasticsearch license.
