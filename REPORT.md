# Lab 10 – Jenkins CI/CD Pipeline for Python

**Student:** Muhammad Al Natour
**Repository:** https://github.com/MhmdNat/eece-435l-lab10

## Part 1 – Setting up Jenkins

Jenkins (LTS 2.541.3, JDK 17) runs locally in Docker, defined in [`jenkins/`](jenkins/):

* `Dockerfile` – official `jenkins/jenkins:lts-jdk17` image plus Python 3, `venv` and `pip`
  (so the `sh` steps can run Python), with the required plugins pre-installed:
  **Git**, **Pipeline** (`workflow-aggregator`), **SSH Agent**, plus **Workspace Cleanup**
  (needed for `cleanWs()`), JUnit and Pipeline Stage View.
* `init.groovy.d/01-setup.groovy` – creates the admin user and the two pipeline jobs.
* `docker-compose.yml` – exposes Jenkins on <http://localhost:8081> (port 8080 was already in use on this machine).

```
cd jenkins
docker compose up -d --build
```

Screenshots: `01_jenkins_dashboard.png`, `02_plugin_git.png`, `03_plugin_pipeline.png`, `04_plugin_ssh_agent.png`.

## Part 2 – Python project

| File | Purpose |
|------|---------|
| `app.py` | `greet(name)` returns `"Hello, {name} from Muhammad Al Natour!"` |
| `tests/test_app.py` | unittest asserting `greet("World") == "Hello, World from Muhammad Al Natour!"` |
| `requirements.txt` | `flake8`, `pytest`, `coverage`, `bandit` |

`app.py` is formatted with the two blank lines PEP 8 requires so that the Lint stage passes,
and `tests/__init__.py` makes `from app import greet` resolve when pytest runs from the repo root.

## Part 3 – Jenkins pipeline (`Jenkinsfile_Muhammad_Al_Natour`)

Pipeline job **Python-CI-CD** → *Pipeline script from SCM* → Git →
`https://github.com/MhmdNat/eece-435l-lab10.git`, branch `*/main`, script path
`Jenkinsfile_Muhammad_Al_Natour` (screenshots `05a_…` and `05_…`).

Stages: **Setup → Lint → Test → Deploy**, `cleanWs()` in `post { always }`.

One change from the handout: `source venv/bin/activate` was replaced by
`. venv/bin/activate`. Jenkins' `sh` step runs `/bin/sh` (dash on Debian), which has no
`source` builtin; `.` is the POSIX equivalent and behaves the same.

**Result: build #1 – SUCCESS** (screenshots `06_…stage_view`, `07_…build_success`,
`08_…console_output`; full log in `reports/Python-CI-CD_console_output.txt`).

## Part 4 – Modified pipeline (`Jenkinsfile_Muhammad_Al_Natour_modified`)

Pipeline job **Python-CI-CD-Extended** uses the modified Jenkinsfile.
Stages: **Setup → Lint → Test → Coverage → Security Scan → Deploy**.

### Changes made

1. **Test** – pytest now writes JUnit XML (`--junitxml=test-results.xml`), which the
   `junit` step publishes, so Jenkins shows a test-result trend and report.
2. **Coverage (new stage)** – runs the tests under `coverage.py`:
   `coverage run --source=. --omit='venv/*' -m pytest`, then
   `coverage report -m --fail-under=80` (the build fails if coverage drops below 80 %),
   and produces `coverage.xml` and an HTML report (`htmlcov/`), both archived as build artifacts.
3. **Security Scan (new stage)** – runs **bandit** over the source (excluding `venv` and `tests`).
   Writes `bandit-report.json` and `bandit-report.txt` (archived), prints the text report,
   and then runs `bandit -ll`, which fails the build if any medium- or high-severity issue is found.
4. **Deploy** – replaced the `echo` placeholder with a real local deployment script, `deploy.sh`:
   * copies the app into a versioned release folder
     `$JENKINS_HOME/deployments/python-app/releases/<BUILD_NUMBER>`,
   * points a `current` symlink at the new release (an atomic switch, easy rollback),
   * runs a smoke test on the deployed copy (`python current/app.py` must print the expected greeting),
   * keeps only the 5 most recent releases.
5. **post** – adds `success`/`failure` messages alongside `cleanWs()`.

### Pipeline output (build #1 – SUCCESS)

| Stage | Result |
|-------|--------|
| Setup | venv created; flake8, pytest, coverage, bandit installed |
| Lint | `flake8 app.py` – no warnings |
| Test | `tests/test_app.py::TestApp::test_greet PASSED` – 1 passed |
| Coverage | `app.py` 75 % (only the `__main__` line is untested), **TOTAL 82 %** ≥ 80 % threshold |
| Security Scan | bandit: **No issues identified** (4 lines of code scanned) |
| Deploy | `Deploying release 1 to /var/jenkins_home/deployments/python-app/releases/1` → smoke test output `Hello, World from Muhammad Al Natour!` → `Deployment successful.` |
| Overall | `Finished: SUCCESS` |

Screenshots: `09_…config_scm`, `10_Extended_stage_view` (all six stages green),
`11_…build_success_artifacts` (archived coverage and bandit reports), `12_Extended_test_results`,
`13_Extended_console_output`.
Full log and reports: `reports/Python-CI-CD-Extended_console_output.txt`, `reports/bandit-report.txt`,
`reports/coverage.xml`.
