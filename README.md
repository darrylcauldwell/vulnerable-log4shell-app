# vulnerable-log4shell-app

> **Deliberately vulnerable. For lab intrusion detection and prevention tests only.**
>
> This app logs a request header through log4j-core, at the version `app/Dockerfile` pins. Its
> vulnerable build, **2.14.1**, is vulnerable to **CVE-2021-44228 (Log4Shell)**: a `${jndi:...}`
> lookup in a logged value is resolved as the line is written. Its fixed build is 2.17.1, and a
> revert of the fix makes it vulnerable again. Never run it where anything untrusted can reach it, and never give it a route out.
> The repository holds no exploit payload: no LDAP or RMI server, no class to load and no gadget
> chain. It exists so that a network intrusion detection and prevention system has a real,
> known-vulnerable workload to detect an attack on, and then to block it.

It is the subject of the [dda-vcf](https://github.com/darrylcauldwell/dda-vcf) lab's
demonstration of VMware vDefend Distributed IDS/IPS as a virtual patch: the lab's IDS/IPS first
detects, then drops, a request carrying a Log4Shell lookup to this app, until a build carrying the
fixed library (2.17.1) is promoted in its place. The lab's design documents decide how; this
repository holds only the app and what builds, promotes and deploys it.

## What it does

`app/App.java` is a JDK-only HTTP server (`com.sun.net.httpserver`) on port 8080:

| Path | Answer |
|---|---|
| `/health` | `ok` |
| any other | `log4j-core <version>`, after logging the request's method, path and `User-Agent` |

With 2.14.1, a `User-Agent` holding a `${jndi:ldap://...}` lookup makes the app attempt that
lookup, which its log records; with 2.17.1 the header is logged as it arrived. The JDK in the image
refuses remote class loading by default (`com.sun.jndi.ldap.object.trustURLCodebase` is false),
and nothing here turns it on.

## How it is contained

- **No way in from outside the cluster.** Its Service is `ClusterIP`: no Ingress, no
  LoadBalancer, no NodePort. The one client is the pod `probe` in the same namespace.
- **No way out.** The NetworkPolicy `app-no-egress` takes every egress flow from the app, DNS
  included, and the namespace's baseline default deny drops whatever no rule allows. A lookup the
  app attempts goes nowhere.
- **Least privilege.** The namespace enforces the `restricted` Pod Security level; the app runs
  as a non-root user on a read-only root filesystem, with every capability dropped and no service
  account token.

## Layout

| Directory | What it holds |
|---|---|
| `app/` | The source, its Log4j configuration and the `Dockerfile`. The build fetches the two Log4j jars with the JDK itself (`Fetch.java`), each checked against a pinned SHA-256, from Maven Central or the mirror the build argument `MAVEN_REPOSITORY_URL` names |
| `builds/` | The lab's Tekton build: a CronJob that polls the branch `vcf` every minute, and the Pipeline it starts, which builds the image with BuildKit and pushes it to the lab's Harbor, tagged with the commit's first 12 characters and with `vcf`, and with the commit as the manifest's annotation `org.opencontainers.image.revision` |
| `promotion/` | The lab's Kargo Project `log4shell`: a Warehouse that follows the tag `vcf` and makes each build Freight, and the Stage `lab`, whose promotion pins the build's digest in `deploy/kustomization.yaml` and opens a pull request |
| `deploy/` | The namespace `log4shell`, the app and its Service, the probe, and the network policy |

Merging a promotion's pull request is the deploy: the lab's Argo CD applies `deploy/` at the
digest it pins.

## The fixed build

The vulnerability is three build arguments in `app/Dockerfile`: `LOG4J_VERSION` and the two jars'
SHA-256 checksums. The fixed build changes them to 2.17.1, whose checksums the Dockerfile lists
beside them. The lab builds that commit as it builds any other, and promoting its Freight replaces
the vulnerable build.

## Building it outside the lab

```bash
docker build -t log4shell-app app
docker run --rm --network none log4shell-app
```

`--network none` keeps the container off every network: it starts and logs that it listens, and
nothing can reach it. Outside the lab there is no reason to run it any other way. The checksums
make the build fail rather than use a jar that is not the one pinned.
