# Local Jenkins controller with Python for the lab pipeline
FROM jenkins/jenkins:lts-jdk17
USER root
RUN apt-get update \
 && apt-get install -y --no-install-recommends python3 python3-venv python3-pip python-is-python3 \
 && rm -rf /var/lib/apt/lists/*
USER jenkins
ENV JAVA_OPTS="-Djenkins.install.runSetupWizard=false"
RUN jenkins-plugin-cli --plugins git workflow-aggregator ssh-agent ws-cleanup junit pipeline-stage-view
COPY init.groovy.d/ /usr/share/jenkins/ref/init.groovy.d/
