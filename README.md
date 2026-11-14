# Environment Variables

## Required

| Variable              | Default         | Purpose                                                                                    | Example              |
|-----------------------|-----------------|--------------------------------------------------------------------------------------------|----------------------|
| `PROFILE`             | none — required | Active config profile. Server does not start without it. Convention: **dev / test / prod** | `dev`                |
| `SIMULATOR_NAMESPACE` | none — required | Instance identifier. Also the default `LOKI_APP`. Server does not start without it.        | `mtsw-simulator-dev` |

## Loki

| Variable         | Default                                 | Purpose                                                                                                                                     | Example                                              |
|------------------|-----------------------------------------|---------------------------------------------------------------------------------------------------------------------------------------------|------------------------------------------------------|
| `LOKI_URL`       | unset — shipping disabled               | Loki base URL or full push endpoint; both accepted. `http`/`https` with a host, no embedded `user:pass@`.                                   | `https://logs-prod-012.grafana.net/loki/api/v1/push` |
| `LOKI_USER`      | unset                                   | HTTP Basic username. Grafana Cloud: instance ID.                                                                                            | `1130573`                                            |
| `LOKI_TOKEN`     | unset                                   | HTTP Basic password. Grafana Cloud: access-policy token. Sent only together with `LOKI_USER`.                                               | `glc_eyJvIjoi…`                                      |
| `LOKI_TENANT`    | unset                                   | `X-Scope-OrgID` header. On Grafana Cloud set it to the same value as `LOKI_USER`. Required by a self-hosted Loki with `auth_enabled: true`. | `1130573`                                            |
| `LOKI_APP`       | `SIMULATOR_NAMESPACE`, else `simulator` | The `app` stream label — the only label sent.                                                                                               | `alien-simulator-dev`                                |
| `LOKI_MIN_LEVEL` | `INFO`                                  | Lowest level shipped. Gates Loki only; console and `logs/simulator.log` unaffected.                                                         | `INFO`                                               |

## Config

| Variable              | Default | Purpose                | Example                                   |
|-----------------------|---------|------------------------|-------------------------------------------|
| `CONFIG_GIT_URL`      | unset   | Config repository URL. | `https://github.com/c7x/simulator-config` |
| `CONFIG_GIT_BRANCH`   | unset   | Branch.                | `main`                                    |
| `CONFIG_GIT_USERNAME` | unset   | Clone user.            | `ci-bot`                                  |
| `CONFIG_GIT_TOKEN`    | unset   | Clone token.           | `ghp_…`                                   |
| `CONFIG_DIR`          | none — required by the event service | The simulator's config directory in the config repository, e.g. `beeswarm`. The event service reads the event schedule from `<CONFIG_DIR>/event.yml` and does not start without it. | `beeswarm` |
