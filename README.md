# Environment Variables

## Required

| Variable              | Default         | Purpose                                                                                    | Example              |
|-----------------------|-----------------|--------------------------------------------------------------------------------------------|----------------------|
| `PROFILE`             | none — required | Active config profile. Server does not start without it. Convention: **dev / test / prod** | `dev`                |
| `SIMULATOR_NAMESPACE` | none — required | Instance identifier. Loki `app` label fallback. Server does not start without it.          | `mtsw-simulator-dev` |

## Loki

| Variable         | Default                                 | Purpose                                                                                                                                     | Example                                              |
|------------------|-----------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------|
| `LOKI_URL`       | unset — shipping disabled               | Loki base URL or full push endpoint; both accepted. `http`/`https` with a host, no embedded `user:pass@`.                                   | `https://logs-prod-012.grafana.net/loki/api/v1/push` |
| `LOKI_USER`      | unset                                   | HTTP Basic username. Grafana Cloud: instance ID.                                                                                            | `1130573`                                            |
| `LOKI_TOKEN`     | unset                                   | HTTP Basic password. Grafana Cloud: access-policy token. Sent only together with `LOKI_USER`.                                               | `glc_eyJvIjoi…`                                      |
| `LOKI_TENANT`    | unset                                   | `X-Scope-OrgID` header. On Grafana Cloud set it to the same value as `LOKI_USER`. Required by a self-hosted Loki with `auth_enabled: true`. | `1130573`                                            |
| `REALM_TYPE`, `REALM_ID` | `SIMULATOR_NAMESPACE`, else `simulator` | The `app` stream label — the only label sent — as `<REALM_TYPE>-<REALM_ID>`. Falls back when either is unset.                          | `YAS-1`                                              |
| `LOKI_MIN_LEVEL` | `INFO`                                  | Lowest level shipped. Gates Loki only; console and `logs/simulator.log` unaffected.                                                         | `INFO`                                               |

## Config

| Variable              | Default | Purpose                | Example                                   |
|-----------------------|---------|------------------------|-------------------------------------------|
| `CONFIG_GIT_URL`      | unset   | Config repository URL. | `https://github.com/c7x/simulator-config` |
| `CONFIG_GIT_BRANCH`   | unset   | Branch.                | `main`                                    |
| `CONFIG_GIT_USERNAME` | unset   | Clone user.            | `ci-bot`                                  |
| `CONFIG_GIT_TOKEN`    | unset   | Clone token.           | `ghp_…`                                   |
| `CONFIG_DIR`          | none — required | The simulator's config directory in the config repository. Every service and plugin reads the repository root plus this directory (see `ConfigDirectory`) and does not start without it. | `beeswarm` |
